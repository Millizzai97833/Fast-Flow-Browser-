package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BrowserSettings
import com.example.data.model.DarkModeSetting
import com.example.data.model.DnsProvider
import com.example.data.model.SearchEngine
import com.example.data.model.StorageBreakdown
import com.example.data.model.ThemePreset
import com.example.network.StorageManager
import com.example.ui.theme.LocalAppStrings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    storage: StorageBreakdown,
    vpnRunning: Boolean,
    onBack: () -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleTrackerBlock: (Boolean) -> Unit,
    onToggleDnsFiltering: (Boolean) -> Unit,
    onToggleAutoDnsSwitch: (Boolean) -> Unit,
    onSetDnsProvider: (DnsProvider, String?) -> Unit,
    onToggleVpn: () -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetThemePreset: (ThemePreset) -> Unit,
    onSetDarkMode: (DarkModeSetting) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onToggleJavascript: (Boolean) -> Unit,
    onToggleBlock3pCookies: (Boolean) -> Unit,
    onToggleHttpsOnly: (Boolean) -> Unit,
    onToggleDoNotTrack: (Boolean) -> Unit,
    onSetDownloadThreads: (Int) -> Unit,
    onOpenFilterRules: () -> Unit,
    onClearCacheOneTap: () -> Unit,
    onClearCookies: () -> Unit,
    onClearHistory: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Storage & One-Tap Cache Clear Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.storageManager, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = StorageManager.formatBytes(storage.totalBytes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StoragePill("Cache", StorageManager.formatBytes(storage.totalCacheBytes), Modifier.weight(1f))
                                StoragePill("Downloads", StorageManager.formatBytes(storage.downloadsBytes), Modifier.weight(1f))
                                StoragePill("Database", StorageManager.formatBytes(storage.databaseBytes), Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onClearCacheOneTap,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_clear_cache_btn")
                                ) {
                                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.clearCacheOneTap, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(onClick = onClearCookies, modifier = Modifier.weight(1f)) {
                                    Text("Clear Cookies", maxLines = 1)
                                }
                                OutlinedButton(onClick = onClearHistory, modifier = Modifier.weight(1f)) {
                                    Text("Clear History", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Ad Blocking, DNS & VPN Section
                item {
                    SectionCard(title = "Privacy, Ad-Block & DNS") {
                        SettingSwitchRow(
                            icon = Icons.Filled.Shield,
                            title = strings.adBlocker,
                            subtitle = "Block banner ads, pop-ups & custom filter lists",
                            checked = settings.adBlockEnabled,
                            onCheckedChange = onToggleAdBlock
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Security,
                            title = strings.trackerPrevention,
                            subtitle = "Block analytics scripts & cross-site trackers",
                            checked = settings.trackerBlockEnabled,
                            onCheckedChange = onToggleTrackerBlock
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Dns,
                            title = strings.dnsFiltering,
                            subtitle = "Filter ad & tracker hosts at DNS resolution level",
                            checked = settings.dnsFilteringEnabled,
                            onCheckedChange = onToggleDnsFiltering
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Dns,
                            title = strings.autoDns,
                            subtitle = "Access DNS-blocked sites automatically via DoH without VPN",
                            checked = settings.autoDnsSwitchEnabled,
                            onCheckedChange = onToggleAutoDnsSwitch
                        )
                        SettingClickRow(
                            icon = Icons.Filled.Dns,
                            title = "DNS-over-HTTPS Provider",
                            subtitle = settings.dnsProvider.displayName,
                            onClick = { showDnsDialog = true }
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.VpnKey,
                            title = strings.vpnShield,
                            subtitle = if (vpnRunning) "Encrypted DNS VPN Shield is running" else "Enable local DNS-filtering VPN tunnel",
                            checked = vpnRunning,
                            onCheckedChange = { onToggleVpn() }
                        )
                        SettingClickRow(
                            icon = Icons.Filled.FilterAlt,
                            title = strings.filterListsTitle,
                            subtitle = "Add or manage custom domain block/allow rules",
                            onClick = onOpenFilterRules
                        )
                    }
                }

                // Search Engine, Language & Browsing Behavior
                item {
                    SectionCard(title = "Browsing & Search") {
                        SettingClickRow(
                            icon = Icons.Filled.Search,
                            title = strings.searchEngine,
                            subtitle = settings.searchEngine.displayName,
                            onClick = { showSearchEngineDialog = true }
                        )
                        SettingClickRow(
                            icon = Icons.Filled.Language,
                            title = strings.languageLabel,
                            subtitle = settings.language.displayName,
                            onClick = { showLanguageDialog = true }
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.DesktopWindows,
                            title = strings.desktopMode,
                            subtitle = "Load full desktop site layouts by default",
                            checked = settings.desktopMode,
                            onCheckedChange = onToggleDesktopMode
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Https,
                            title = "HTTPS-Only Mode",
                            subtitle = "Automatically upgrade HTTP requests to encrypted HTTPS",
                            checked = settings.httpsOnly,
                            onCheckedChange = onToggleHttpsOnly
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Cookie,
                            title = "Block Third-Party Cookies",
                            subtitle = "Prevent cross-site cookie tracking",
                            checked = settings.blockThirdPartyCookies,
                            onCheckedChange = onToggleBlock3pCookies
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Security,
                            title = "Send Do Not Track (DNT)",
                            subtitle = "Attach DNT: 1 header to outgoing requests",
                            checked = settings.doNotTrack,
                            onCheckedChange = onToggleDoNotTrack
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Code,
                            title = "Enable JavaScript",
                            subtitle = "Required for modern interactive websites",
                            checked = settings.javascriptEnabled,
                            onCheckedChange = onToggleJavascript
                        )
                    }
                }

                // Multi-Thread Downloader Config
                item {
                    SectionCard(title = "Multi-Thread Download Engine") {
                        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Parallel Download Threads", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${settings.downloadThreads} threads",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.downloadThreads.toFloat(),
                                onValueChange = { onSetDownloadThreads(it.roundToInt()) },
                                valueRange = 1f..8f,
                                steps = 6
                            )
                            Text(
                                text = "Splits supported files across multiple concurrent HTTP range connections for faster acquisition.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Custom Theme Selector
                item {
                    SectionCard(title = strings.customTheme) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ThemePreset.entries.forEach { preset ->
                                    val selected = settings.themePreset == preset
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) Color(preset.previewHex)
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSetThemePreset(preset) },
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(preset.previewHex))
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(preset.displayName, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DarkModeSetting.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.darkModeSetting == mode,
                                        onClick = { onSetDarkMode(mode) },
                                        label = { Text(mode.displayName) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Team Millizai Footer
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "FreeFlow — Fast & Secure Browser",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.teamCredit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showSearchEngineDialog) {
        AlertDialog(
            onDismissRequest = { showSearchEngineDialog = false },
            title = { Text(strings.searchEngine) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(SearchEngine.entries.size) { index ->
                        val engine = SearchEngine.entries[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetSearchEngine(engine)
                                    showSearchEngineDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.searchEngine == engine,
                                onClick = {
                                    onSetSearchEngine(engine)
                                    showSearchEngineDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(engine.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(engine.host, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchEngineDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.languageLabel) },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(AppLanguage.entries.size) { index ->
                        val lang = AppLanguage.entries[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.language == lang,
                                onClick = {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(lang.displayName, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDnsDialog) {
        var customUrl by remember(settings.customDohUrl) { mutableStateOf(settings.customDohUrl) }
        AlertDialog(
            onDismissRequest = { showDnsDialog = false },
            title = { Text("DNS-over-HTTPS Provider") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DnsProvider.entries.forEach { provider ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetDnsProvider(provider, customUrl)
                                    if (provider != DnsProvider.CUSTOM) showDnsDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.dnsProvider == provider,
                                onClick = {
                                    onSetDnsProvider(provider, customUrl)
                                    if (provider != DnsProvider.CUSTOM) showDnsDialog = false
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(provider.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(provider.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (settings.dnsProvider == DnsProvider.CUSTOM) {
                        OutlinedTextField(
                            value = customUrl,
                            onValueChange = { customUrl = it },
                            label = { Text("Custom DoH Endpoint") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetDnsProvider(settings.dnsProvider, customUrl)
                    showDnsDialog = false
                }) { Text("Apply") }
            }
        )
    }
}

@Composable
private fun StoragePill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
