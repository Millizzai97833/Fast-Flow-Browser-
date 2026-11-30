package com.example.ui

import android.app.Application
import android.net.TrafficStats
import android.net.Uri
import android.os.Process
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FreeFlowApp
import com.example.data.local.BookmarkEntity
import com.example.data.local.CustomFilterRuleEntity
import com.example.data.local.DnsEventEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PrivacyStatsEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.data.model.DarkModeSetting
import com.example.data.model.DnsProvider
import com.example.data.model.HOME_URL
import com.example.data.model.RuleType
import com.example.data.model.SearchEngine
import com.example.data.model.StorageBreakdown
import com.example.data.model.ThemePreset
import com.example.network.AdBlockFilterEngine
import com.example.network.DohDnsResolver
import com.example.network.FilterDecision
import com.example.network.StorageManager
import com.example.vpn.FreeFlowDnsVpnService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

enum class BrowserScreenRoute {
    BROWSER,
    DASHBOARD,
    BOOKMARKS,
    DOWNLOADS,
    HISTORY,
    SETTINGS,
    FILTER_RULES
}

data class LiveTelemetryState(
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val currentSpeedBps: Long = 0L,
    val recentBlockedPoints: List<Int> = listOf(0, 0, 0, 0, 0, 0, 0, 0)
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FreeFlowApp
    val repository = app.repository
    val downloadManager = app.downloadManager

    val settings: StateFlow<BrowserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filterRules: StateFlow<List<CustomFilterRuleEntity>> = repository.filterRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dnsEvents: StateFlow<List<DnsEventEntity>> = repository.dnsEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val privacyStats: StateFlow<PrivacyStatsEntity> = repository.privacyStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrivacyStatsEntity())

    val vpnRunning: StateFlow<Boolean> = FreeFlowDnsVpnService.isRunning

    private val _tabs = MutableStateFlow(listOf(BrowserTab()))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _currentRoute = MutableStateFlow(BrowserScreenRoute.BROWSER)
    val currentRoute: StateFlow<BrowserScreenRoute> = _currentRoute.asStateFlow()

    private val _telemetry = MutableStateFlow(LiveTelemetryState())
    val telemetry: StateFlow<LiveTelemetryState> = _telemetry.asStateFlow()

    private val _storageBreakdown = MutableStateFlow(StorageBreakdown())
    val storageBreakdown: StateFlow<StorageBreakdown> = _storageBreakdown.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastDnsProbeSummary = MutableStateFlow<String?>(null)
    val lastDnsProbeSummary: StateFlow<String?> = _lastDnsProbeSummary.asStateFlow()

    private val webViews = ConcurrentHashMap<String, WebView>()
    private var lastRxSnapshot = TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0L)
    private var lastTxSnapshot = TrafficStats.getUidTxBytes(Process.myUid()).coerceAtLeast(0L)
    private val initialRx = lastRxSnapshot
    private val initialTx = lastTxSnapshot
    private var blockedThisInterval = 0

    init {
        viewModelScope.launch {
            repository.filterRules.collect { rules ->
                AdBlockFilterEngine.syncCustomRules(rules)
            }
        }
        viewModelScope.launch {
            refreshStorageBreakdown()
        }
        viewModelScope.launch {
            val uid = Process.myUid()
            while (isActive) {
                delay(1500L)
                val rxNow = TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L)
                val txNow = TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L)
                val deltaBytes = ((rxNow - lastRxSnapshot) + (txNow - lastTxSnapshot)).coerceAtLeast(0L)
                lastRxSnapshot = rxNow
                lastTxSnapshot = txNow

                val sessionRx = (rxNow - initialRx).coerceAtLeast(0L)
                val sessionTx = (txNow - initialTx).coerceAtLeast(0L)
                val currentPoint = blockedThisInterval
                blockedThisInterval = 0

                _telemetry.update { state ->
                    val nextPoints = (state.recentBlockedPoints.drop(1) + currentPoint)
                    state.copy(
                        sessionRxBytes = sessionRx,
                        sessionTxBytes = sessionTx,
                        currentSpeedBps = (deltaBytes * 1000L) / 1500L,
                        recentBlockedPoints = nextPoints
                    )
                }
                if (deltaBytes > 0L) {
                    repository.updateTotalDataUsed(sessionRx + sessionTx)
                }
            }
        }
    }

    fun getOrRegisterWebView(tabId: String, factory: () -> WebView): WebView {
        return webViews.getOrPut(tabId, factory)
    }

    fun getActiveWebView(): WebView? = webViews[_activeTabId.value]

    fun activeTab(): BrowserTab {
        return _tabs.value.find { it.id == _activeTabId.value } ?: _tabs.value.first()
    }

    fun navigateToRoute(route: BrowserScreenRoute) {
        _currentRoute.value = route
        if (route == BrowserScreenRoute.SETTINGS || route == BrowserScreenRoute.DASHBOARD) {
            refreshStorageBreakdown()
        }
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun clearMessage() {
        _statusBanner.value = null
    }

    fun createNewTab(url: String = HOME_URL, incognito: Boolean = false) {
        val newTab = BrowserTab(
            title = if (incognito) "Incognito Tab" else "FreeFlow Home",
            url = url,
            isIncognito = incognito,
            activeDnsLabel = settings.value.dnsProvider.primaryIp + " DoH"
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _currentRoute.value = BrowserScreenRoute.BROWSER
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
            _currentRoute.value = BrowserScreenRoute.BROWSER
        }
    }

    fun closeTab(tabId: String) {
        val removedWebView = webViews.remove(tabId)
        removedWebView?.stopLoading()
        removedWebView?.destroy()

        _tabs.update { list ->
            val filtered = list.filterNot { it.id == tabId }
            if (filtered.isEmpty()) {
                val fresh = BrowserTab()
                _activeTabId.value = fresh.id
                listOf(fresh)
            } else {
                if (_activeTabId.value == tabId) {
                    _activeTabId.value = filtered.last().id
                }
                filtered
            }
        }
    }

    fun closeAllTabs(incognitoOnly: Boolean = false) {
        val toRemove = if (incognitoOnly) _tabs.value.filter { it.isIncognito } else _tabs.value
        toRemove.forEach { tab ->
            webViews.remove(tab.id)?.apply {
                stopLoading()
                destroy()
            }
        }
        _tabs.update { current ->
            val remaining = if (incognitoOnly) current.filterNot { it.isIncognito } else emptyList()
            if (remaining.isEmpty()) {
                val fresh = BrowserTab()
                _activeTabId.value = fresh.id
                listOf(fresh)
            } else {
                if (remaining.none { it.id == _activeTabId.value }) {
                    _activeTabId.value = remaining.last().id
                }
                remaining
            }
        }
    }

    fun submitInput(input: String, tabId: String = _activeTabId.value) {
        val resolvedUrl = resolveUserInputToUrl(input, settings.value.searchEngine, settings.value.httpsOnly)
        loadUrlInTab(resolvedUrl, tabId)
    }

    fun loadUrlInTab(url: String, tabId: String = _activeTabId.value) {
        val targetUrl = if (settings.value.httpsOnly && url.startsWith("http://")) {
            "https://" + url.removePrefix("http://")
        } else {
            url
        }
        updateTab(tabId) {
            it.copy(
                url = targetUrl,
                isLoading = targetUrl != HOME_URL,
                progress = if (targetUrl != HOME_URL) 10 else 0,
                adsBlockedOnTab = 0,
                trackersBlockedOnTab = 0,
                lastSwitchedDomain = null
            )
        }
        _currentRoute.value = BrowserScreenRoute.BROWSER
        val wv = webViews[tabId]
        if (targetUrl != HOME_URL && wv != null && wv.url != targetUrl) {
            val headers = if (settings.value.doNotTrack) mapOf("DNT" to "1") else emptyMap()
            wv.loadUrl(targetUrl, headers)
        }
    }

    fun goHome() {
        val id = _activeTabId.value
        webViews[id]?.stopLoading()
        updateTab(id) {
            it.copy(
                title = if (it.isIncognito) "Incognito Home" else "FreeFlow Home",
                url = HOME_URL,
                isLoading = false,
                progress = 0
            )
        }
    }

    fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list -> list.map { if (it.id == tabId) transform(it) else it } }
    }

    fun onResourceEvaluated(tabId: String, decision: FilterDecision) {
        if (decision == FilterDecision.ALLOWED) return
        val isTracker = decision == FilterDecision.BLOCKED_TRACKER
        blockedThisInterval++
        updateTab(tabId) {
            if (isTracker) it.copy(trackersBlockedOnTab = it.trackersBlockedOnTab + 1)
            else it.copy(adsBlockedOnTab = it.adsBlockedOnTab + 1)
        }
        viewModelScope.launch {
            repository.recordAdOrTrackerBlocked(isTracker)
        }
    }

    fun onPageCommitted(tabId: String, title: String, url: String) {
        val tab = _tabs.value.find { it.id == tabId } ?: return
        if (!tab.isIncognito && url.startsWith("http")) {
            val host = runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)
            viewModelScope.launch {
                repository.recordHistory(title, url, host)
            }
        }
    }

    suspend fun attemptAutomaticDnsBypass(tabId: String, failedUrl: String): Pair<String, String>? {
        val currentSettings = settings.value
        if (!currentSettings.autoDnsSwitchEnabled) return null
        val host = runCatching { Uri.parse(failedUrl).host }.getOrNull() ?: return null

        val dnsInfo = DohDnsResolver.resolveWithFallback(
            host = host,
            preferred = currentSettings.dnsProvider,
            customDohUrl = currentSettings.customDohUrl,
            autoSwitch = true
        ) ?: return null

        val page = DohDnsResolver.fetchPageViaDoh(
            url = failedUrl,
            userAgent = if (currentSettings.desktopMode) com.example.data.model.DESKTOP_USER_AGENT else WebView(app).settings.userAgentString,
            doNotTrack = currentSettings.doNotTrack,
            preferred = dnsInfo.usedProvider,
            customDohUrl = currentSettings.customDohUrl,
            autoSwitch = true
        ) ?: return null

        repository.recordDnsSwitch(
            host = host,
            fromResolver = dnsInfo.switchedFrom ?: "System ISP DNS",
            toResolver = dnsInfo.usedProvider.displayName,
            reason = "Auto DoH switch after DNS lookup block",
            latencyMs = dnsInfo.latencyMs
        )
        updateTab(tabId) {
            it.copy(
                activeDnsLabel = dnsInfo.usedProvider.primaryIp + " DoH",
                lastSwitchedDomain = host
            )
        }
        val html = String(page.bodyBytes, runCatching { charset(page.encoding) }.getOrDefault(Charsets.UTF_8))
        return page.finalUrl to html
    }

    fun runManualDnsProbe(domainInput: String) {
        val cleanHost = domainInput.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .ifBlank { "wikipedia.org" }

        viewModelScope.launch {
            _lastDnsProbeSummary.value = "Probing $cleanHost via DoH..."
            val s = settings.value
            val result = DohDnsResolver.resolveWithFallback(
                host = cleanHost,
                preferred = s.dnsProvider,
                customDohUrl = s.customDohUrl,
                autoSwitch = s.autoDnsSwitchEnabled
            )
            if (result != null) {
                val ips = result.addresses.take(2).joinToString(", ") { it.hostAddress ?: "" }
                if (result.switchedFrom != null) {
                    repository.recordDnsSwitch(
                        host = cleanHost,
                        fromResolver = result.switchedFrom,
                        toResolver = result.usedProvider.displayName,
                        reason = "Automatic DoH Fallback Probe",
                        latencyMs = result.latencyMs
                    )
                }
                _lastDnsProbeSummary.value = "${result.host} -> $ips via ${result.usedProvider.displayName} (${result.latencyMs}ms)"
            } else {
                _lastDnsProbeSummary.value = "Resolution failed for $cleanHost"
            }
        }
    }

    fun toggleAdBlock(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(adBlockEnabled = enabled) }
    }

    fun toggleTrackerBlock(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(trackerBlockEnabled = enabled) }
    }

    fun toggleDnsFiltering(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(dnsFilteringEnabled = enabled) }
    }

    fun toggleAutoDnsSwitch(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(autoDnsSwitchEnabled = enabled) }
    }

    fun setDnsProvider(provider: DnsProvider, customUrl: String? = null) = viewModelScope.launch {
        repository.updateSettings {
            it.copy(
                dnsProvider = provider,
                customDohUrl = customUrl ?: it.customDohUrl
            )
        }
        DohDnsResolver.clearCache()
    }

    fun toggleDesktopMode(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(desktopMode = enabled) }
        val active = activeTab()
        if (!active.isHome) {
            webViews[active.id]?.let { wv ->
                wv.settings.userAgentString = if (enabled) com.example.data.model.DESKTOP_USER_AGENT else null
                wv.settings.useWideViewPort = enabled
                wv.settings.loadWithOverviewMode = enabled
                wv.reload()
            }
        }
    }

    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch {
        repository.updateSettings { it.copy(searchEngine = engine) }
    }

    fun setThemePreset(preset: ThemePreset) = viewModelScope.launch {
        repository.updateSettings { it.copy(themePreset = preset) }
    }

    fun setDarkMode(mode: DarkModeSetting) = viewModelScope.launch {
        repository.updateSettings { it.copy(darkModeSetting = mode) }
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        repository.updateSettings { it.copy(language = language) }
    }

    fun toggleJavascript(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(javascriptEnabled = enabled) }
    }

    fun toggleBlockThirdPartyCookies(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(blockThirdPartyCookies = enabled) }
    }

    fun toggleHttpsOnly(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(httpsOnly = enabled) }
    }

    fun toggleDoNotTrack(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(doNotTrack = enabled) }
    }

    fun setDownloadThreads(threads: Int) = viewModelScope.launch {
        repository.updateSettings { it.copy(downloadThreads = threads.coerceIn(1, 8)) }
    }

    fun setVpnShieldPref(enabled: Boolean) = viewModelScope.launch {
        repository.updateSettings { it.copy(vpnShieldEnabled = enabled) }
    }

    fun unlockAdultVault() = viewModelScope.launch {
        repository.updateSettings { it.copy(adultVaultUnlocked = true) }
    }

    fun lockAdultVault() = viewModelScope.launch {
        repository.updateSettings { it.copy(adultVaultUnlocked = false) }
    }

    fun addBookmark(title: String, url: String, category: BookmarkCategory) = viewModelScope.launch {
        val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        repository.addBookmark(title.ifBlank { cleanUrl }, cleanUrl, category)
        showMessage("Bookmark added")
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch {
        repository.deleteBookmark(id)
    }

    fun addFilterRule(pattern: String, ruleType: RuleType) = viewModelScope.launch {
        repository.addFilterRule(pattern, ruleType)
        showMessage("Filter rule saved")
    }

    fun toggleFilterRule(rule: CustomFilterRuleEntity) = viewModelScope.launch {
        repository.toggleFilterRule(rule)
    }

    fun deleteFilterRule(id: Long) = viewModelScope.launch {
        repository.deleteFilterRule(id)
    }

    fun clearHistory() = viewModelScope.launch {
        repository.clearHistory()
        showMessage("History cleared")
    }

    fun deleteHistoryItem(id: Long) = viewModelScope.launch {
        repository.deleteHistoryItem(id)
    }

    fun refreshStorageBreakdown() = viewModelScope.launch {
        _storageBreakdown.value = StorageManager.inspectStorage(app)
    }

    fun clearCacheOneTap() = viewModelScope.launch {
        val freed = StorageManager.clearCacheOneTap(app, getActiveWebView())
        refreshStorageBreakdown()
        showMessage("Cache cleared (${StorageManager.formatBytes(freed)} freed)")
    }

    fun clearCookiesAndSiteData() = viewModelScope.launch {
        StorageManager.clearCookiesAndSiteData()
        showMessage("Cookies & site data cleared")
    }

    fun resetDashboardStats() = viewModelScope.launch {
        repository.resetPrivacyStats()
        repository.clearDnsEvents()
        showMessage("Privacy dashboard counters reset")
    }

    fun startUrlDownload(url: String) {
        val resolved = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        downloadManager.enqueueDownload(
            url = resolved,
            requestedThreads = settings.value.downloadThreads
        )
        showMessage("Multi-thread download started (${settings.value.downloadThreads} threads)")
    }

    companion object {
        fun resolveUserInputToUrl(input: String, searchEngine: SearchEngine, httpsOnly: Boolean): String {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return HOME_URL
            if (trimmed == HOME_URL || trimmed.equals("about:home", ignoreCase = true)) return HOME_URL
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return if (httpsOnly && trimmed.startsWith("http://")) {
                    "https://" + trimmed.removePrefix("http://")
                } else trimmed
            }
            val looksLikeDomain = !trimmed.contains(" ") && trimmed.contains(".") && !trimmed.endsWith(".")
            return if (looksLikeDomain) {
                "https://$trimmed"
            } else {
                searchEngine.buildSearchUrl(trimmed)
            }
        }
    }
}
