package com.example.network

import android.content.Context
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import com.example.data.model.StorageBreakdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

object StorageManager {

    suspend fun inspectStorage(context: Context): StorageBreakdown = withContext(Dispatchers.IO) {
        val appCacheBytes = dirSize(context.cacheDir) + dirSize(context.codeCacheDir)
        val webViewDir = File(context.applicationInfo.dataDir, "app_webview")
        val webCacheBytes = dirSize(File(webViewDir, "Default/Cache")) +
            dirSize(File(webViewDir, "Default/Code Cache")) +
            dirSize(File(webViewDir, "Cache"))
        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val downloadsBytes = downloadsDir?.let { dirSize(it) } ?: 0L
        val dbBytes = dirSize(context.getDatabasePath("freeflow_browser.db").parentFile)

        StorageBreakdown(
            webCacheBytes = webCacheBytes,
            appCacheBytes = appCacheBytes,
            downloadsBytes = downloadsBytes,
            databaseBytes = dbBytes
        )
    }

    suspend fun clearCacheOneTap(context: Context, activeWebView: WebView?): Long {
        val before = inspectStorage(context).totalCacheBytes
        withContext(Dispatchers.Main) {
            activeWebView?.clearCache(true)
            activeWebView?.clearFormData()
        }
        withContext(Dispatchers.IO) {
            deleteChildren(context.cacheDir)
            deleteChildren(context.codeCacheDir)
            val webViewDir = File(context.applicationInfo.dataDir, "app_webview")
            deleteChildren(File(webViewDir, "Default/Cache"))
            deleteChildren(File(webViewDir, "Default/Code Cache"))
            deleteChildren(File(webViewDir, "Cache"))
            DohDnsResolver.clearCache()
        }
        val after = inspectStorage(context).totalCacheBytes
        return (before - after).coerceAtLeast(0L)
    }

    suspend fun clearCookiesAndSiteData() = withContext(Dispatchers.Main) {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += if (child.isDirectory) dirSize(child) else child.length()
        }
        return total
    }

    private fun deleteChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                deleteChildren(child)
            }
            runCatching { child.delete() }
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
            else -> "$bytes B"
        }
    }
}
