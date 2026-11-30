package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.PrivacyStatsEntity
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.ui.BrowserScreenRoute
import com.example.ui.BrowserViewModel
import com.example.ui.components.BrowserWebView
import com.example.ui.theme.IncognitoAccent
import com.example.ui.theme.IncognitoBg
import com.example.ui.theme.IncognitoSurface
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ShieldGreen

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    tabs: List<BrowserTab>,
    activeTab: BrowserTab,
    settings: BrowserSettings,
    stats: PrivacyStatsEntity,
    bookmarks: List<BookmarkEntity>,
    vpnRunning: Boolean,
    onToggleVpn: () -> Unit,
    onOpenBookmarksVault: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val strings = LocalAppStrings.current
    val omniboxFocusRequester = remember { FocusRequester() }

    var isEditingOmnibox by remember { mutableStateOf(false) }
    var omniboxText by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (activeTab.isHome) "" else activeTab.url)
    }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showTabSwitcher by remember { mutableStateOf(false) }
    var showShieldInspector by remember { mutableStateOf(false) }
    var showFindInPage by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    LaunchedEffect(activeTab.url, isEditingOmnibox) {
        if (!isEditingOmnibox) {
            omniboxText = if (activeTab.isHome) "" else activeTab.url
        }
    }

    // Handle Android Back button inside WebView first
    BackHandler(enabled = !activeTab.isHome) {
        val wv = viewModel.getActiveWebView()
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            viewModel.goHome()
        }
    }

    val containerBg = if (activeTab.isIncognito) IncognitoBg else MaterialTheme.colorScheme.background
    val barBg = if (activeTab.isIncognito) IncognitoSurface else MaterialTheme.colorScheme.surface

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(containerBg)
    ) {
        // Top Omnibox Chrome
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = barBg,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Shield / Security Indicator
                    IconButton(
                        onClick = { showShieldInspector = true },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("omnibox_shield_btn")
                    ) {
                        val blockedCount = activeTab.adsBlockedOnTab + activeTab.trackersBlockedOnTab
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (activeTab.isIncognito) Icons.Filled.VisibilityOff
                                else if (activeTab.url.startsWith("https://")) Icons.Filled.Lock
                                else Icons.Filled.Shield,
                                contentDescription = "Site Shield",
                                tint = if (activeTab.isIncognito) IncognitoAccent
                                else if (settings.adBlockEnabled) ShieldGreen
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                            if (blockedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (blockedCount > 9) "9+" else "$blockedCount",
                                        fontSize = 8.sp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Address / Search Field
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(
                                width = 1.dp,
                                color = if (isEditingOmnibox) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(22.dp)
                            ),
                        color = if (activeTab.isIncognito) Color(0xFF2B2440)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (settings.desktopMode && !activeTab.isHome) {
                                Icon(
                                    imageVector = Icons.Filled.DesktopWindows,
                                    contentDescription = "Desktop Mode",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(15.dp)
                                )
                            }
                            BasicTextField(
                                value = omniboxText,
                                onValueChange = { omniboxText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = if (activeTab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        isEditingOmnibox = false
                                        focusManager.clearFocus()
                                        viewModel.submitInput(omniboxText, activeTab.id)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(omniboxFocusRequester)
                                    .onFocusChanged { focusState ->
                                        isEditingOmnibox = focusState.isFocused
                                    }
                                    .testTag("omnibox_input"),
                                decorationBox = { innerTextField ->
                                    if (omniboxText.isEmpty()) {
                                        Text(
                                            text = "${settings.searchEngine.displayName} · ${strings.searchOrEnterUrl}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                            if (isEditingOmnibox && omniboxText.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { omniboxText = "" }
                                )
                            }
                        }
                    }

                    // Reload / Stop / Go button
                    if (!activeTab.isHome) {
                        IconButton(
                            onClick = {
                                if (activeTab.isLoading) {
                                    viewModel.getActiveWebView()?.stopLoading()
                                } else {
                                    viewModel.getActiveWebView()?.reload()
                                }
                            },
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = if (activeTab.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                                contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Find in Page Bar
                AnimatedVisibility(visible = showFindInPage && !activeTab.isHome) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = {
                                findQuery = it
                                viewModel.getActiveWebView()?.findAllAsync(it)
                            },
                            placeholder = { Text("Find on page...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.getActiveWebView()?.findNext(false) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Match")
                        }
                        IconButton(onClick = { viewModel.getActiveWebView()?.findNext(true) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Match")
                        }
                        IconButton(onClick = {
                            showFindInPage = false
                            findQuery = ""
                            viewModel.getActiveWebView()?.clearMatches()
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Find")
                        }
                    }
                }

                if (activeTab.isLoading && !activeTab.isHome) {
                    LinearProgressIndicator(
                        progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }
            }
        }

        // Main Viewport: Home Start Page OR Live WebView
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (activeTab.isHome) {
                HomeStartPage(
                    isIncognito = activeTab.isIncognito,
                    settings = settings,
                    stats = stats,
                    bookmarks = bookmarks,
                    vpnRunning = vpnRunning,
                    onFocusSearchBar = { omniboxFocusRequester.requestFocus() },
                    onSelectSearchEngine = { viewModel.setSearchEngine(it) },
                    onOpenUrl = { url -> viewModel.loadUrlInTab(url, activeTab.id) },
                    onOpenDashboard = { viewModel.navigateToRoute(BrowserScreenRoute.DASHBOARD) },
                    onOpenBookmarks = { tabIdx ->
                        if (tabIdx == 2) onOpenBookmarksVault()
                        else viewModel.navigateToRoute(BrowserScreenRoute.BOOKMARKS)
                    },
                    onOpenDownloads = { viewModel.navigateToRoute(BrowserScreenRoute.DOWNLOADS) },
                    onToggleVpn = onToggleVpn,
                    onToggleAutoDns = { viewModel.toggleAutoDnsSwitch(!settings.autoDnsSwitchEnabled) },
                    onToggleDesktopMode = { viewModel.toggleDesktopMode(!settings.desktopMode) },
                    onClearCacheOneTap = { viewModel.clearCacheOneTap() }
                )
            } else {
                BrowserWebView(
                    tab = activeTab,
                    settings = settings,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Bottom Navigation Bar (Home) / Web Toolbar (Active Webpage)
        if (activeTab.isHome) {
            NavigationBar(
                containerColor = barBg,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_bottom_nav_bar")
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = { viewModel.navigateToRoute(BrowserScreenRoute.DASHBOARD) },
                    icon = { Icon(Icons.Filled.Shield, contentDescription = "Shield & Home") },
                    label = { Text("Home", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("bottom_nav_home")
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { viewModel.navigateToRoute(BrowserScreenRoute.BOOKMARKS) },
                    icon = { Icon(Icons.Filled.Bookmarks, contentDescription = "Bookmarks") },
                    label = { Text("Bookmarks", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("bottom_nav_bookmarks")
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenBookmarksVault,
                    icon = { Icon(Icons.Filled.Lock, contentDescription = "18+ Section") },
                    label = { Text("18+ Section", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("bottom_nav_18_section")
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { viewModel.navigateToRoute(BrowserScreenRoute.SETTINGS) },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
                    label = { Text("Settings", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("bottom_nav_settings")
                )
                NavigationBarItem(
                    selected = showMenuSheet,
                    onClick = { showMenuSheet = true },
                    icon = { Icon(Icons.Filled.MoreVert, contentDescription = "Menu") },
                    label = { Text("Menu", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("nav_menu_btn")
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = barBg,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val wv = viewModel.getActiveWebView()
                            if (wv != null && wv.canGoBack()) {
                                wv.goBack()
                            } else {
                                viewModel.goHome()
                            }
                        },
                        modifier = Modifier.testTag("nav_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }

                    IconButton(
                        onClick = { viewModel.getActiveWebView()?.goForward() },
                        enabled = activeTab.canGoForward,
                        modifier = Modifier.testTag("nav_forward")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
                    }

                    IconButton(
                        onClick = { viewModel.goHome() },
                        modifier = Modifier.testTag("nav_home_or_dashboard")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "Home",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Tabs Counter Pill
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { showTabSwitcher = true }
                            .testTag("nav_tabs_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .border(
                                    width = 1.8.dp,
                                    color = if (activeTab.isIncognito) IncognitoAccent else MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tabs.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (activeTab.isIncognito) IncognitoAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = { showMenuSheet = true },
                        modifier = Modifier.testTag("nav_menu_btn")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Browser Menu")
                    }
                }
            }
        }
    }

    if (showMenuSheet) {
        BrowserMenuSheet(
            activeTab = activeTab,
            settings = settings,
            vpnRunning = vpnRunning,
            onDismiss = { showMenuSheet = false },
            onNewTab = { incognito -> viewModel.createNewTab(incognito = incognito) },
            onNavigate = { route -> viewModel.navigateToRoute(route) },
            onOpenBookmarksVault = onOpenBookmarksVault,
            onBookmarkCurrentPage = {
                viewModel.addBookmark(activeTab.title, activeTab.url, BookmarkCategory.SAVED)
            },
            onShareCurrentPage = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                    putExtra(Intent.EXTRA_TEXT, activeTab.url)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Website"))
            },
            onFindInPage = { showFindInPage = true },
            onToggleAdBlock = { viewModel.toggleAdBlock(it) },
            onToggleDesktopMode = { viewModel.toggleDesktopMode(it) },
            onToggleVpnShield = onToggleVpn,
            onClearCacheOneTap = { viewModel.clearCacheOneTap() }
        )
    }

    if (showTabSwitcher) {
        TabSwitcherSheet(
            tabs = tabs,
            activeTabId = activeTab.id,
            onDismiss = { showTabSwitcher = false },
            onSelectTab = { viewModel.selectTab(it) },
            onCloseTab = { viewModel.closeTab(it) },
            onNewTab = { incognito -> viewModel.createNewTab(incognito = incognito) },
            onCloseAll = { viewModel.closeAllTabs() }
        )
    }

    if (showShieldInspector) {
        SiteShieldInspectorSheet(
            tab = activeTab,
            settings = settings,
            onDismiss = { showShieldInspector = false },
            onToggleAdBlock = { viewModel.toggleAdBlock(it) },
            onToggleTrackerBlock = { viewModel.toggleTrackerBlock(it) },
            onToggleAutoDns = { viewModel.toggleAutoDnsSwitch(it) },
            onOpenDashboard = { viewModel.navigateToRoute(BrowserScreenRoute.DASHBOARD) }
        )
    }
}
