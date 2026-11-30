package com.example.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import com.example.data.BrowserRepository
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class MultiThreadDownloadManager(
    private val context: Context,
    private val repository: BrowserRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun getDownloadsDirectory(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun enqueueDownload(
        url: String,
        contentDisposition: String? = null,
        mimeType: String? = null,
        requestedThreads: Int = 4
    ) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) return

        val guessedName = URLUtil.guessFileName(cleanUrl, contentDisposition, mimeType)
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val uniqueFile = resolveUniqueFile(getDownloadsDirectory(), guessedName)
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(uniqueFile.extension)
            ?: "application/octet-stream"

        scope.launch {
            val entity = DownloadEntity(
                fileName = uniqueFile.name,
                url = cleanUrl,
                localPath = uniqueFile.absolutePath,
                mimeType = resolvedMime,
                status = DownloadStatus.QUEUED.name,
                threadCount = requestedThreads.coerceIn(1, 8)
            )
            val id = repository.insertDownload(entity)
            startJob(id)
        }
    }

    fun retryDownload(downloadId: Long) {
        if (activeJobs.containsKey(downloadId)) return
        scope.launch { startJob(downloadId) }
    }

    fun cancelOrPauseDownload(downloadId: Long) {
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            val current = repository.getDownloadById(downloadId) ?: return@launch
            if (current.status == DownloadStatus.DOWNLOADING.name || current.status == DownloadStatus.QUEUED.name) {
                repository.updateDownload(
                    current.copy(status = DownloadStatus.CANCELLED.name, speedBytesPerSec = 0L)
                )
            }
        }
    }

    fun deleteDownload(download: DownloadEntity) {
        activeJobs.remove(download.id)?.cancel()
        scope.launch {
            runCatching { File(download.localPath).delete() }
            repository.deleteDownload(download.id)
        }
    }

    fun openDownloadedFile(download: DownloadEntity): Boolean {
        val file = File(download.localPath)
        if (!file.exists()) return false
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, download.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(Intent.createChooser(intent, "Open ${download.fileName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    private fun startJob(downloadId: Long) {
        val job = scope.launch {
            val initial = repository.getDownloadById(downloadId) ?: return@launch
            val targetFile = File(initial.localPath)
            targetFile.parentFile?.mkdirs()

            try {
                // Probe server for Content-Length & Accept-Ranges
                val probeReq = Request.Builder().url(initial.url).head().build()
                var totalBytes = -1L
                var supportsRanges = false
                runCatching {
                    client.newCall(probeReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            totalBytes = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                            val acceptRanges = resp.header("Accept-Ranges")?.lowercase() ?: ""
                            supportsRanges = acceptRanges.contains("bytes") && totalBytes >= 262_144L
                        }
                    }
                }

                val activeThreads = if (supportsRanges) initial.threadCount.coerceIn(2, 8) else 1
                var current = initial.copy(
                    status = DownloadStatus.DOWNLOADING.name,
                    totalBytes = totalBytes,
                    downloadedBytes = 0L,
                    threadCount = activeThreads,
                    speedBytesPerSec = 0L,
                    errorMessage = null
                )
                repository.updateDownload(current)

                val downloadedCounter = AtomicLong(0L)
                val lastReportTime = AtomicLong(System.currentTimeMillis())
                val lastReportedBytes = AtomicLong(0L)

                suspend fun reportProgress(force: Boolean = false) {
                    val now = System.currentTimeMillis()
                    val prevTime = lastReportTime.get()
                    val dt = now - prevTime
                    if (force || dt >= 250L) {
                        if (lastReportTime.compareAndSet(prevTime, now) || force) {
                            val totalDone = downloadedCounter.get()
                            val prevBytes = lastReportedBytes.getAndSet(totalDone)
                            val speed = if (dt > 0) ((totalDone - prevBytes) * 1000L) / dt else 0L
                            current = current.copy(
                                downloadedBytes = totalDone,
                                speedBytesPerSec = speed.coerceAtLeast(0L)
                            )
                            repository.updateDownload(current)
                        }
                    }
                }

                if (supportsRanges && totalBytes > 0L) {
                    RandomAccessFile(targetFile, "rw").use { raf ->
                        raf.setLength(totalBytes)
                    }
                    val chunkSize = totalBytes / activeThreads
                    coroutineScope {
                        val tasks = (0 until activeThreads).map { index ->
                            val start = index * chunkSize
                            val end = if (index == activeThreads - 1) totalBytes - 1 else (start + chunkSize - 1)
                            async(Dispatchers.IO) {
                                downloadRangeChunk(
                                    url = initial.url,
                                    file = targetFile,
                                    start = start,
                                    end = end,
                                    onBytes = { count ->
                                        downloadedCounter.addAndGet(count.toLong())
                                        reportProgress(false)
                                    }
                                )
                            }
                        }
                        tasks.awaitAll()
                    }
                } else {
                    downloadSingleStream(
                        url = initial.url,
                        file = targetFile,
                        onTotalKnown = { knownTotal ->
                            if (knownTotal > 0L && current.totalBytes <= 0L) {
                                current = current.copy(totalBytes = knownTotal)
                            }
                        },
                        onBytes = { count ->
                            downloadedCounter.addAndGet(count.toLong())
                            reportProgress(false)
                        }
                    )
                }

                val finalSize = targetFile.length().coerceAtLeast(downloadedCounter.get())
                repository.updateDownload(
                    current.copy(
                        status = DownloadStatus.COMPLETED.name,
                        totalBytes = finalSize,
                        downloadedBytes = finalSize,
                        speedBytesPerSec = 0L
                    )
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (ex: Exception) {
                val latest = repository.getDownloadById(downloadId) ?: initial
                repository.updateDownload(
                    latest.copy(
                        status = DownloadStatus.FAILED.name,
                        speedBytesPerSec = 0L,
                        errorMessage = ex.localizedMessage ?: "Download error"
                    )
                )
            } finally {
                activeJobs.remove(downloadId)
            }
        }
        activeJobs[downloadId] = job
    }

    private suspend fun downloadRangeChunk(
        url: String,
        file: File,
        start: Long,
        end: Long,
        onBytes: suspend (Int) -> Unit
    ) {
        val request = Request.Builder()
            .url(url)
            .header("Range", "bytes=$start-$end")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty response body")
            RandomAccessFile(file, "rw").use { raf ->
                raf.seek(start)
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    raf.write(buffer, 0, read)
                    onBytes(read)
                }
            }
        }
    }

    private suspend fun downloadSingleStream(
        url: String,
        file: File,
        onTotalKnown: (Long) -> Unit,
        onBytes: suspend (Int) -> Unit
    ) {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("Empty response body")
            onTotalKnown(body.contentLength())
            body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        onBytes(read)
                    }
                }
            }
        }
    }

    private fun resolveUniqueFile(dir: File, desiredName: String): File {
        var candidate = File(dir, desiredName)
        if (!candidate.exists()) return candidate
        val base = desiredName.substringBeforeLast('.')
        val ext = desiredName.substringAfterLast('.', "")
        var idx = 1
        while (candidate.exists()) {
            val nextName = if (ext.isNotEmpty()) "${base}_$idx.$ext" else "${base}_$idx"
            candidate = File(dir, nextName)
            idx++
        }
        return candidate
    }
}
