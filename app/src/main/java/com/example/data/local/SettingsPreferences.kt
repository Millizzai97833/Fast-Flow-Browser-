package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.BrowserSettings
import com.example.data.model.DarkModeSetting
import com.example.data.model.DnsProvider
import com.example.data.model.SearchEngine
import com.example.data.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "freeflow_settings")

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
        val TRACKER_BLOCK = booleanPreferencesKey("tracker_block_enabled")
        val DNS_FILTER = booleanPreferencesKey("dns_filtering_enabled")
        val AUTO_DNS = booleanPreferencesKey("auto_dns_switch_enabled")
        val DNS_PROVIDER = stringPreferencesKey("dns_provider")
        val CUSTOM_DOH_URL = stringPreferencesKey("custom_doh_url")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val JS_ENABLED = booleanPreferencesKey("javascript_enabled")
        val BLOCK_3P_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val HTTPS_ONLY = booleanPreferencesKey("https_only")
        val DO_NOT_TRACK = booleanPreferencesKey("do_not_track")
        val DOWNLOAD_THREADS = intPreferencesKey("download_threads")
        val VPN_SHIELD = booleanPreferencesKey("vpn_shield_enabled")
        val ADULT_VAULT_UNLOCKED = booleanPreferencesKey("adult_vault_unlocked")
    }

    val settingsFlow: Flow<BrowserSettings> = context.dataStore.data.map { prefs ->
        BrowserSettings(
            adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
            trackerBlockEnabled = prefs[Keys.TRACKER_BLOCK] ?: true,
            dnsFilteringEnabled = prefs[Keys.DNS_FILTER] ?: true,
            autoDnsSwitchEnabled = prefs[Keys.AUTO_DNS] ?: true,
            dnsProvider = prefs[Keys.DNS_PROVIDER]?.let { runCatching { DnsProvider.valueOf(it) }.getOrNull() } ?: DnsProvider.AUTO_SMART,
            customDohUrl = prefs[Keys.CUSTOM_DOH_URL] ?: "https://cloudflare-dns.com/dns-query",
            desktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() } ?: SearchEngine.GOOGLE,
            themePreset = prefs[Keys.THEME_PRESET]?.let { runCatching { ThemePreset.valueOf(it) }.getOrNull() } ?: ThemePreset.OCEANIC_TEAL,
            darkModeSetting = prefs[Keys.DARK_MODE]?.let { runCatching { DarkModeSetting.valueOf(it) }.getOrNull() } ?: DarkModeSetting.DARK,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.ENGLISH,
            javascriptEnabled = prefs[Keys.JS_ENABLED] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_3P_COOKIES] ?: true,
            httpsOnly = prefs[Keys.HTTPS_ONLY] ?: false,
            doNotTrack = prefs[Keys.DO_NOT_TRACK] ?: true,
            downloadThreads = (prefs[Keys.DOWNLOAD_THREADS] ?: 4).coerceIn(1, 8),
            vpnShieldEnabled = prefs[Keys.VPN_SHIELD] ?: false,
            adultVaultUnlocked = prefs[Keys.ADULT_VAULT_UNLOCKED] ?: false
        )
    }

    suspend fun update(transform: (BrowserSettings) -> BrowserSettings) {
        context.dataStore.edit { prefs ->
            val current = BrowserSettings(
                adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
                trackerBlockEnabled = prefs[Keys.TRACKER_BLOCK] ?: true,
                dnsFilteringEnabled = prefs[Keys.DNS_FILTER] ?: true,
                autoDnsSwitchEnabled = prefs[Keys.AUTO_DNS] ?: true,
                dnsProvider = prefs[Keys.DNS_PROVIDER]?.let { runCatching { DnsProvider.valueOf(it) }.getOrNull() } ?: DnsProvider.AUTO_SMART,
                customDohUrl = prefs[Keys.CUSTOM_DOH_URL] ?: "https://cloudflare-dns.com/dns-query",
                desktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
                searchEngine = prefs[Keys.SEARCH_ENGINE]?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() } ?: SearchEngine.GOOGLE,
                themePreset = prefs[Keys.THEME_PRESET]?.let { runCatching { ThemePreset.valueOf(it) }.getOrNull() } ?: ThemePreset.OCEANIC_TEAL,
                darkModeSetting = prefs[Keys.DARK_MODE]?.let { runCatching { DarkModeSetting.valueOf(it) }.getOrNull() } ?: DarkModeSetting.DARK,
                language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.ENGLISH,
                javascriptEnabled = prefs[Keys.JS_ENABLED] ?: true,
                blockThirdPartyCookies = prefs[Keys.BLOCK_3P_COOKIES] ?: true,
                httpsOnly = prefs[Keys.HTTPS_ONLY] ?: false,
                doNotTrack = prefs[Keys.DO_NOT_TRACK] ?: true,
                downloadThreads = (prefs[Keys.DOWNLOAD_THREADS] ?: 4).coerceIn(1, 8),
                vpnShieldEnabled = prefs[Keys.VPN_SHIELD] ?: false,
                adultVaultUnlocked = prefs[Keys.ADULT_VAULT_UNLOCKED] ?: false
            )
            val next = transform(current)
            prefs[Keys.AD_BLOCK] = next.adBlockEnabled
            prefs[Keys.TRACKER_BLOCK] = next.trackerBlockEnabled
            prefs[Keys.DNS_FILTER] = next.dnsFilteringEnabled
            prefs[Keys.AUTO_DNS] = next.autoDnsSwitchEnabled
            prefs[Keys.DNS_PROVIDER] = next.dnsProvider.name
            prefs[Keys.CUSTOM_DOH_URL] = next.customDohUrl
            prefs[Keys.DESKTOP_MODE] = next.desktopMode
            prefs[Keys.SEARCH_ENGINE] = next.searchEngine.name
            prefs[Keys.THEME_PRESET] = next.themePreset.name
            prefs[Keys.DARK_MODE] = next.darkModeSetting.name
            prefs[Keys.LANGUAGE] = next.language.name
            prefs[Keys.JS_ENABLED] = next.javascriptEnabled
            prefs[Keys.BLOCK_3P_COOKIES] = next.blockThirdPartyCookies
            prefs[Keys.HTTPS_ONLY] = next.httpsOnly
            prefs[Keys.DO_NOT_TRACK] = next.doNotTrack
            prefs[Keys.DOWNLOAD_THREADS] = next.downloadThreads.coerceIn(1, 8)
            prefs[Keys.VPN_SHIELD] = next.vpnShieldEnabled
            prefs[Keys.ADULT_VAULT_UNLOCKED] = next.adultVaultUnlocked
        }
    }
}
