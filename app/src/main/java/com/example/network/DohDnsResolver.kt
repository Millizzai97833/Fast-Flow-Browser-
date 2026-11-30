package com.example.network

import com.example.data.model.DnsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.InetAddress
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class DohResolutionResult(
    val host: String,
    val addresses: List<InetAddress>,
    val usedProvider: DnsProvider,
    val switchedFrom: String?,
    val latencyMs: Long
)

data class DohPageResponse(
    val finalUrl: String,
    val mimeType: String,
    val encoding: String,
    val bodyBytes: ByteArray,
    val resolverUsed: String,
    val latencyMs: Long
)

object DohDnsResolver {

    private val cache = ConcurrentHashMap<String, Pair<Long, List<InetAddress>>>()
    private const val CACHE_TTL_MS = 180_000L

    private val rawClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    fun clearCache() {
        cache.clear()
    }

    suspend fun resolveWithFallback(
        host: String,
        preferred: DnsProvider,
        customDohUrl: String,
        autoSwitch: Boolean
    ): DohResolutionResult? = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().lowercase()
        if (cleanHost.isBlank()) return@withContext null

        val cached = cache[cleanHost]
        if (cached != null && System.currentTimeMillis() - cached.first < CACHE_TTL_MS) {
            return@withContext DohResolutionResult(
                host = cleanHost,
                addresses = cached.second,
                usedProvider = preferred,
                switchedFrom = null,
                latencyMs = 1L
            )
        }

        val candidates = buildList {
            if (preferred == DnsProvider.AUTO_SMART) {
                add(DnsProvider.CLOUDFLARE)
                add(DnsProvider.GOOGLE)
                add(DnsProvider.QUAD9)
                add(DnsProvider.ADGUARD)
            } else {
                add(preferred)
                if (autoSwitch) {
                    listOf(DnsProvider.CLOUDFLARE, DnsProvider.GOOGLE, DnsProvider.QUAD9, DnsProvider.ADGUARD)
                        .filter { it != preferred }
                        .forEach { add(it) }
                }
            }
        }

        var firstFailedName: String? = null
        for ((index, provider) in candidates.withIndex()) {
            val endpoint = if (provider == DnsProvider.CUSTOM) {
                customDohUrl.ifBlank { DnsProvider.CLOUDFLARE.dohJsonUrl }
            } else {
                provider.dohJsonUrl
            }
            val start = System.currentTimeMillis()
            val resolved = queryDohJson(cleanHost, endpoint)
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (resolved.isNotEmpty()) {
                cache[cleanHost] = System.currentTimeMillis() to resolved
                return@withContext DohResolutionResult(
                    host = cleanHost,
                    addresses = resolved,
                    usedProvider = provider,
                    switchedFrom = if (index > 0) firstFailedName ?: "System DNS" else null,
                    latencyMs = elapsed
                )
            } else if (firstFailedName == null) {
                firstFailedName = provider.displayName
            }
        }

        // Last resort fallback to system DNS
        val sysStart = System.currentTimeMillis()
        val sysAddresses = runCatching { InetAddress.getAllByName(cleanHost).toList() }.getOrDefault(emptyList())
        if (sysAddresses.isNotEmpty()) {
            cache[cleanHost] = System.currentTimeMillis() to sysAddresses
            return@withContext DohResolutionResult(
                host = cleanHost,
                addresses = sysAddresses,
                usedProvider = preferred,
                switchedFrom = null,
                latencyMs = (System.currentTimeMillis() - sysStart).coerceAtLeast(1L)
            )
        }
        null
    }

    private fun queryDohJson(host: String, endpoint: String): List<InetAddress> {
        val encoded = URLEncoder.encode(host, "UTF-8")
        val separator = if (endpoint.contains("?")) "&" else "?"
        val url = "${endpoint}${separator}name=$encoded&type=A"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/dns-json")
            .get()
            .build()
        return runCatching {
            rawClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val jsonText = resp.body?.string() ?: return emptyList()
                val json = JSONObject(jsonText)
                val answers = json.optJSONArray("Answer") ?: return emptyList()
                val out = mutableListOf<InetAddress>()
                for (i in 0 until answers.length()) {
                    val ans = answers.optJSONObject(i) ?: continue
                    val type = ans.optInt("type", -1)
                    val data = ans.optString("data", "")
                    if ((type == 1 || type == 28) && data.isNotBlank()) {
                        runCatching { InetAddress.getByName(data) }.getOrNull()?.let { out.add(it) }
                    }
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPageViaDoh(
        url: String,
        userAgent: String,
        doNotTrack: Boolean,
        preferred: DnsProvider,
        customDohUrl: String,
        autoSwitch: Boolean
    ): DohPageResponse? = withContext(Dispatchers.IO) {
        val host = runCatching { java.net.URI(url).host }.getOrNull() ?: return@withContext null
        val dnsResult = resolveWithFallback(host, preferred, customDohUrl, autoSwitch) ?: return@withContext null

        val dohDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                if (hostname.equals(host, ignoreCase = true)) {
                    return dnsResult.addresses
                }
                val cached = cache[hostname.lowercase()]?.second
                if (!cached.isNullOrEmpty()) return cached
                val fromDoh = queryDohJson(hostname, dnsResult.usedProvider.dohJsonUrl)
                if (fromDoh.isNotEmpty()) {
                    cache[hostname.lowercase()] = System.currentTimeMillis() to fromDoh
                    return fromDoh
                }
                return Dns.SYSTEM.lookup(hostname)
            }
        }

        val client = rawClient.newBuilder()
            .dns(dohDns)
            .followRedirects(true)
            .build()

        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
        if (doNotTrack) {
            reqBuilder.header("DNT", "1")
        }

        runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val contentType = resp.header("Content-Type") ?: "text/html; charset=utf-8"
                val mime = contentType.substringBefore(";").trim().ifBlank { "text/html" }
                val charset = contentType.substringAfter("charset=", "utf-8").substringBefore(";").trim().ifBlank { "utf-8" }
                val bytes = resp.body?.bytes() ?: ByteArray(0)
                DohPageResponse(
                    finalUrl = resp.request.url.toString(),
                    mimeType = mime,
                    encoding = charset,
                    bodyBytes = bytes,
                    resolverUsed = dnsResult.usedProvider.displayName,
                    latencyMs = dnsResult.latencyMs
                )
            }
        }.getOrNull()
    }

    fun forwardWireDns(
        wireQuery: ByteArray,
        preferred: DnsProvider,
        customDohUrl: String
    ): ByteArray? {
        val wireUrl = when (preferred) {
            DnsProvider.CUSTOM -> customDohUrl.ifBlank { DnsProvider.CLOUDFLARE.dohWireUrl }
            DnsProvider.AUTO_SMART -> DnsProvider.CLOUDFLARE.dohWireUrl
            else -> preferred.dohWireUrl
        }
        val request = Request.Builder()
            .url(wireUrl)
            .header("Accept", "application/dns-message")
            .post(wireQuery.toRequestBody("application/dns-message".toMediaType()))
            .build()
        return runCatching {
            rawClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.bytes() else null
            }
        }.getOrNull()
    }
}
