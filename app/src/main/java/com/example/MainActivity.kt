package com.example

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BrowserScreenRoute
import com.example.ui.BrowserViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FilterRulesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FreeFlowTheme
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.stringsFor
import com.example.vpn.FreeFlowDnsVpnService

class MainActivity : ComponentActivity() {

    private var pendingViewUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingViewUrl = extractBrowsableUrl(intent)

        setContent {
            val viewModel: BrowserViewModel = viewModel()
            FreeFlowBrowserRoot(
                viewModel = viewModel,
                initialExternalUrl = pendingViewUrl,
                onConsumeExternalUrl = { pendingViewUrl = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingViewUrl = extractBrowsableUrl(intent)
    }

    private fun extractBrowsableUrl(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_VIEW) {
            return intent.dataString?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }
        return null
    }
}

@Composable
private fun FreeFlowBrowserRoot(
    viewModel: BrowserViewModel,
    initialExternalUrl: String?,
    onConsumeExternalUrl: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val filterRules by viewModel.filterRules.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val dnsEvents by viewModel.dnsEvents.collectAsStateWithLifecycle()
    val stats by viewModel.privacyStats.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val storage by viewModel.storageBreakdown.collectAsStateWithLifecycle()
    val vpnRunning by viewModel.vpnRunning.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val lastDnsProbe by viewModel.lastDnsProbeSummary.collectAsStateWithLifecycle()

    var bookmarksInitialTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val startIntent = Intent(context, FreeFlowDnsVpnService::class.java).apply {
                action = FreeFlowDnsVpnService.ACTION_START
            }
            ContextCompat.startForegroundService(context, startIntent)
            viewModel.setVpnShieldPref(true)
            viewModel.showMessage("DNS VPN Shield enabled")
        } else {
            viewModel.setVpnShieldPref(false)
            viewModel.showMessage("VPN permission declined")
        }
    }

    val toggleVpn: () -> Unit = {
        if (vpnRunning) {
            val stopIntent = Intent(context, FreeFlowDnsVpnService::class.java).apply {
                action = FreeFlowDnsVpnService.ACTION_STOP
            }
            context.startService(stopIntent)
            viewModel.setVpnShieldPref(false)
            viewModel.showMessage("DNS VPN Shield stopped")
        } else {
            val prepIntent = VpnService.prepare(context)
            if (prepIntent != null) {
                vpnPermissionLauncher.launch(prepIntent)
            } else {
                val startIntent = Intent(context, FreeFlowDnsVpnService::class.java).apply {
                    action = FreeFlowDnsVpnService.ACTION_START
                }
                ContextCompat.startForegroundService(context, startIntent)
                viewModel.setVpnShieldPref(true)
                viewModel.showMessage("DNS VPN Shield enabled")
            }
        }
    }

    LaunchedEffect(initialExternalUrl) {
        if (!initialExternalUrl.isNullOrBlank()) {
            viewModel.createNewTab(url = initialExternalUrl, incognito = false)
            onConsumeExternalUrl()
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.first()
    val localizedStrings = remember(settings.language) { stringsFor(settings.language) }

    FreeFlowTheme(
        themePreset = settings.themePreset,
        darkModeSetting = settings.darkModeSetting
    ) {
        CompositionLocalProvider(LocalAppStrings provides localizedStrings) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (currentRoute) {
                    BrowserScreenRoute.BROWSER -> BrowserScreen(
                        viewModel = viewModel,
                        tabs = tabs,
                        activeTab = activeTab,
                        settings = settings,
                        stats = stats,
                        bookmarks = bookmarks,
                        vpnRunning = vpnRunning,
                        onToggleVpn = toggleVpn,
                        onOpenBookmarksVault = {
                            bookmarksInitialTab = 2
                            viewModel.navigateToRoute(BrowserScreenRoute.BOOKMARKS)
                        }
                    )

                    BrowserScreenRoute.DASHBOARD -> DashboardScreen(
                        settings = settings,
                        stats = stats,
                        telemetry = telemetry,
                        dnsEvents = dnsEvents,
                        vpnRunning = vpnRunning,
                        lastProbeSummary = lastDnsProbe,
                        onBack = { viewModel.navigateToRoute(BrowserScreenRoute.BROWSER) },
                        onToggleVpn = toggleVpn,
                        onToggleAutoDns = { viewModel.toggleAutoDnsSwitch(it) },
                        onSelectDnsProvider = { viewModel.setDnsProvider(it) },
                        onProbeDns = { viewModel.runManualDnsProbe(it) },
                        onResetStats = { viewModel.resetDashboardStats() }
                    )

                    BrowserScreenRoute.BOOKMARKS -> BookmarksScreen(
                        bookmarks = bookmarks,
                        settings = settings,
                        initialTab = bookmarksInitialTab,
                        onBack = {
                            bookmarksInitialTab = 0
                            viewModel.navigateToRoute(BrowserScreenRoute.BROWSER)
                        },
                        onOpenUrl = { url, incognito ->
                            if (incognito) viewModel.createNewTab(url = url, incognito = true)
                            else viewModel.loadUrlInTab(url)
                        },
                        onAddBookmark = { title, url, cat -> viewModel.addBookmark(title, url, cat) },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onUnlockVault = { viewModel.unlockAdultVault() },
                        onLockVault = { viewModel.lockAdultVault() }
                    )

                    BrowserScreenRoute.DOWNLOADS -> DownloadsScreen(
                        downloads = downloads,
                        configuredThreads = settings.downloadThreads,
                        onBack = { viewModel.navigateToRoute(BrowserScreenRoute.BROWSER) },
                        onStartUrlDownload = { viewModel.startUrlDownload(it) },
                        onCancelDownload = { viewModel.downloadManager.cancelOrPauseDownload(it) },
                        onRetryDownload = { viewModel.downloadManager.retryDownload(it) },
                        onOpenDownload = {
                            if (!viewModel.downloadManager.openDownloadedFile(it)) {
                                viewModel.showMessage("No app available to open ${it.fileName}")
                            }
                        },
                        onDeleteDownload = { viewModel.downloadManager.deleteDownload(it) }
                    )

                    BrowserScreenRoute.HISTORY -> HistoryScreen(
                        history = history,
                        onBack = { viewModel.navigateToRoute(BrowserScreenRoute.BROWSER) },
                        onOpenUrl = { viewModel.loadUrlInTab(it) },
                        onDeleteItem = { viewModel.deleteHistoryItem(it) },
                        onClearAll = { viewModel.clearHistory() }
                    )

                    BrowserScreenRoute.SETTINGS -> SettingsScreen(
                        settings = settings,
                        storage = storage,
                        vpnRunning = vpnRunning,
                        onBack = { viewModel.navigateToRoute(BrowserScreenRoute.BROWSER) },
                        onToggleAdBlock = { viewModel.toggleAdBlock(it) },
                        onToggleTrackerBlock = { viewModel.toggleTrackerBlock(it) },
                        onToggleDnsFiltering = { viewModel.toggleDnsFiltering(it) },
                        onToggleAutoDnsSwitch = { viewModel.toggleAutoDnsSwitch(it) },
                        onSetDnsProvider = { p, url -> viewModel.setDnsProvider(p, url) },
                        onToggleVpn = toggleVpn,
                        onToggleDesktopMode = { viewModel.toggleDesktopMode(it) },
                        onSetSearchEngine = { viewModel.setSearchEngine(it) },
                        onSetThemePreset = { viewModel.setThemePreset(it) },
                        onSetDarkMode = { viewModel.setDarkMode(it) },
                        onSetLanguage = { viewModel.setLanguage(it) },
                        onToggleJavascript = { viewModel.toggleJavascript(it) },
                        onToggleBlock3pCookies = { viewModel.toggleBlockThirdPartyCookies(it) },
                        onToggleHttpsOnly = { viewModel.toggleHttpsOnly(it) },
                        onToggleDoNotTrack = { viewModel.toggleDoNotTrack(it) },
                        onSetDownloadThreads = { viewModel.setDownloadThreads(it) },
                        onOpenFilterRules = { viewModel.navigateToRoute(BrowserScreenRoute.FILTER_RULES) },
                        onClearCacheOneTap = { viewModel.clearCacheOneTap() },
                        onClearCookies = { viewModel.clearCookiesAndSiteData() },
                        onClearHistory = { viewModel.clearHistory() }
                    )

                    BrowserScreenRoute.FILTER_RULES -> FilterRulesScreen(
                        rules = filterRules,
                        onBack = { viewModel.navigateToRoute(BrowserScreenRoute.SETTINGS) },
                        onAddRule = { pattern, type -> viewModel.addFilterRule(pattern, type) },
                        onToggleRule = { viewModel.toggleFilterRule(it) },
                        onDeleteRule = { viewModel.deleteFilterRule(it) }
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 64.dp)
                )
            }
        }
    }
}
