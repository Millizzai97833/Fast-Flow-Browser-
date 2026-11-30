package com.example.data.model

import java.util.UUID

enum class SearchEngine(
    val displayName: String,
    val host: String,
    val queryUrlPrefix: String,
    val badgeLetter: String,
    val accentHex: Long
) {
    GOOGLE("Google", "google.com", "https://www.google.com/search?q=", "G", 0xFF4285F4),
    DUCKDUCKGO("DuckDuckGo", "duckduckgo.com", "https://duckduckgo.com/?q=", "D", 0xFFDE5833),
    BRAVE("Brave Search", "search.brave.com", "https://search.brave.com/search?q=", "B", 0xFFFB542B),
    BING("Bing", "bing.com", "https://www.bing.com/search?q=", "b", 0xFF008373),
    STARTPAGE("Startpage", "startpage.com", "https://www.startpage.com/sp/search?query=", "S", 0xFF6573FF),
    QWANT("Qwant", "qwant.com", "https://www.qwant.com/?q=", "Q", 0xFF5C97FF),
    ECOSIA("Ecosia", "ecosia.org", "https://www.ecosia.org/search?q=", "E", 0xFF36AC57),
    YAHOO("Yahoo", "search.yahoo.com", "https://search.yahoo.com/search?p=", "Y", 0xFF6001D2),
    WIKIPEDIA("Wikipedia", "en.wikipedia.org", "https://en.wikipedia.org/wiki/Special:Search?search=", "W", 0xFF636466);

    fun buildSearchUrl(query: String): String =
        queryUrlPrefix + java.net.URLEncoder.encode(query.trim(), "UTF-8")
}

enum class DnsProvider(
    val displayName: String,
    val dohJsonUrl: String,
    val dohWireUrl: String,
    val primaryIp: String,
    val summary: String
) {
    AUTO_SMART(
        "Auto Smart Switch",
        "https://cloudflare-dns.com/dns-query",
        "https://cloudflare-dns.com/dns-query",
        "1.1.1.1",
        "Switches DoH automatically if ISP DNS blocks a site"
    ),
    CLOUDFLARE(
        "Cloudflare 1.1.1.1",
        "https://cloudflare-dns.com/dns-query",
        "https://cloudflare-dns.com/dns-query",
        "1.1.1.1",
        "Ultra-fast privacy-first DoH resolver"
    ),
    GOOGLE(
        "Google Public DNS",
        "https://dns.google/resolve",
        "https://dns.google/dns-query",
        "8.8.8.8",
        "Global anycast DoH with DNSSEC validation"
    ),
    QUAD9(
        "Quad9 Security",
        "https://dns.quad9.net:5053/dns-query",
        "https://dns.quad9.net/dns-query",
        "9.9.9.9",
        "Blocks malicious & phishing domains automatically"
    ),
    ADGUARD(
        "AdGuard DNS",
        "https://dns.adguard-dns.com/resolve",
        "https://dns.adguard-dns.com/dns-query",
        "94.140.14.14",
        "Built-in DNS-level ad & tracker blocking"
    ),
    CUSTOM(
        "Custom DoH",
        "https://cloudflare-dns.com/dns-query",
        "https://cloudflare-dns.com/dns-query",
        "Custom",
        "User-defined DNS-over-HTTPS endpoint"
    )
}

enum class ThemePreset(val displayName: String, val previewHex: Long) {
    OCEANIC_TEAL("Oceanic Teal", 0xFF00E5FF),
    MIDNIGHT_OBSIDIAN("Midnight Obsidian", 0xFF2EF2A0),
    SOLARIS_AMBER("Solaris Amber", 0xFFF5A623),
    CYBER_VIOLET("Cyber Violet", 0xFF9E86FF),
    SYSTEM_DYNAMIC("Material You", 0xFF64B5F6)
}

enum class DarkModeSetting(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AppLanguage(val displayName: String, val code: String) {
    ENGLISH("English", "en"),
    SPANISH("Español", "es"),
    FRENCH("Français", "fr"),
    GERMAN("Deutsch", "de"),
    ARABIC("العربية", "ar"),
    HINDI("हिन्दी", "hi"),
    URDU("اردو", "ur"),
    JAPANESE("日本語", "ja")
}

enum class BookmarkCategory(val label: String, val isAdultVault: Boolean) {
    POPULAR("Popular", false),
    SAVED("Saved", false),
    VAULT_18_LGBTQ("18+ LGBTQ+", true),
    VAULT_18_STRAIGHT("18+ Straight", true),
    VAULT_18_GENERAL("18+ General", true)
}

enum class RuleType(val label: String) {
    BLOCK_DOMAIN("Block Domain"),
    ALLOW_DOMAIN("Allow / Whitelist")
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class BrowserSettings(
    val adBlockEnabled: Boolean = true,
    val trackerBlockEnabled: Boolean = true,
    val dnsFilteringEnabled: Boolean = true,
    val autoDnsSwitchEnabled: Boolean = true,
    val dnsProvider: DnsProvider = DnsProvider.AUTO_SMART,
    val customDohUrl: String = "https://cloudflare-dns.com/dns-query",
    val desktopMode: Boolean = false,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val themePreset: ThemePreset = ThemePreset.OCEANIC_TEAL,
    val darkModeSetting: DarkModeSetting = DarkModeSetting.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val javascriptEnabled: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val httpsOnly: Boolean = false,
    val doNotTrack: Boolean = true,
    val downloadThreads: Int = 4,
    val vpnShieldEnabled: Boolean = false,
    val adultVaultUnlocked: Boolean = false
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "FreeFlow Home",
    val url: String = HOME_URL,
    val isIncognito: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val adsBlockedOnTab: Int = 0,
    val trackersBlockedOnTab: Int = 0,
    val activeDnsLabel: String = "1.1.1.1 DoH",
    val lastSwitchedDomain: String? = null
) {
    val isHome: Boolean get() = url == HOME_URL
}

data class StorageBreakdown(
    val webCacheBytes: Long = 0L,
    val appCacheBytes: Long = 0L,
    val downloadsBytes: Long = 0L,
    val databaseBytes: Long = 0L
) {
    val totalCacheBytes: Long get() = webCacheBytes + appCacheBytes
    val totalBytes: Long get() = webCacheBytes + appCacheBytes + downloadsBytes + databaseBytes
}

const val HOME_URL = "freeflow://home"
const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
