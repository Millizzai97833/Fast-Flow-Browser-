package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.ui.BrowserScreenRoute
import com.example.ui.theme.IncognitoAccent
import com.example.ui.theme.IncognitoSurface
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ShieldGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowserMenuSheet(
    activeTab: BrowserTab,
    settings: BrowserSettings,
    vpnRunning: Boolean,
    onDismiss: () -> Unit,
    onNewTab: (incognito: Boolean) -> Unit,
    onNavigate: (BrowserScreenRoute) -> Unit,
    onOpenBookmarksVault: () -> Unit,
    onBookmarkCurrentPage: () -> Unit,
    onShareCurrentPage: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleVpnShield: () -> Unit,
    onClearCacheOneTap: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top quick actions row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuGridButton(Icons.Filled.Add, strings.newTab, Modifier.weight(1f), "menu_new_tab") {
                    onDismiss()
                    onNewTab(false)
                }
                MenuGridButton(Icons.Filled.VisibilityOff, strings.newIncognitoTab, Modifier.weight(1f), "menu_new_incognito") {
                    onDismiss()
                    onNewTab(true)
                }
                MenuGridButton(Icons.Filled.Bookmarks, "Bookmarks", Modifier.weight(1f), "menu_bookmarks") {
                    onDismiss()
                    onNavigate(BrowserScreenRoute.BOOKMARKS)
                }
                MenuGridButton(Icons.Filled.Lock, "18+ Section", Modifier.weight(1f), "menu_18_vault") {
                    onDismiss()
                    onOpenBookmarksVault()
                }
                MenuGridButton(Icons.Filled.Dashboard, "Dashboard", Modifier.weight(1f), "menu_dashboard") {
                    onDismiss()
                    onNavigate(BrowserScreenRoute.DASHBOARD)
                }
                MenuGridButton(Icons.Filled.Download, "Downloads", Modifier.weight(1f), "menu_downloads") {
                    onDismiss()
                    onNavigate(BrowserScreenRoute.DOWNLOADS)
                }
                MenuGridButton(Icons.Filled.History, "History", Modifier.weight(1f), "menu_history") {
                    onDismiss()
                    onNavigate(BrowserScreenRoute.HISTORY)
                }
                MenuGridButton(Icons.Filled.Settings, "Settings", Modifier.weight(1f), "menu_settings") {
                    onDismiss()
                    onNavigate(BrowserScreenRoute.SETTINGS)
                }
            }

            if (!activeTab.isHome) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onBookmarkCurrentPage()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onFindInPage()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.FindInPage, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Find", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShareCurrentPage()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", maxLines = 1)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            // Instant Switches
            MenuToggleRow(
                icon = Icons.Filled.Shield,
                title = strings.adBlocker,
                subtitle = "${activeTab.adsBlockedOnTab + activeTab.trackersBlockedOnTab} blocked on this tab",
                checked = settings.adBlockEnabled,
                onCheckedChange = onToggleAdBlock
            )
            MenuToggleRow(
                icon = Icons.Filled.VpnKey,
                title = strings.vpnShield,
                subtitle = if (vpnRunning) "DNS VPN tunnel active (${settings.dnsProvider.displayName})" else "Tap to enable DNS VPN Shield",
                checked = vpnRunning,
                onCheckedChange = { onToggleVpnShield() }
            )
            MenuToggleRow(
                icon = Icons.Filled.DesktopWindows,
                title = strings.desktopMode,
                subtitle = "Request full desktop websites",
                checked = settings.desktopMode,
                onCheckedChange = onToggleDesktopMode
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onNavigate(BrowserScreenRoute.FILTER_RULES)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.FilterAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Filter Rules", maxLines = 1)
                }
                Button(
                    onClick = {
                        onClearCacheOneTap()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Cache", maxLines = 1)
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("menu_team_millizai_credits"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Text(
                    text = strings.teamCredit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuGridButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag(tag),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MenuToggleRow(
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
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabSwitcherSheet(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (incognito: Boolean) -> Unit,
    onCloseAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.tabsTitle} (${tabs.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(onClick = onCloseAll) {
                    Text("Close All")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) {
                                    if (tab.isIncognito) IncognitoAccent else MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSelectTab(tab.id)
                                onDismiss()
                            },
                        color = if (tab.isIncognito) IncognitoSurface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (tab.isIncognito) Icons.Filled.VisibilityOff else Icons.Filled.Public,
                                contentDescription = null,
                                tint = if (tab.isIncognito) IncognitoAccent else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (tab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tab.url,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Tab")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onNewTab(false)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.newTab)
                }
                OutlinedButton(
                    onClick = {
                        onNewTab(true)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.incognitoMode)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteShieldInspectorSheet(
    tab: BrowserTab,
    settings: BrowserSettings,
    onDismiss: () -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleTrackerBlock: (Boolean) -> Unit,
    onToggleAutoDns: (Boolean) -> Unit,
    onOpenDashboard: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ShieldGreen.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = ShieldGreen)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("FreeFlow Site Shield", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = tab.url,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${tab.adsBlockedOnTab}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Ads Blocked", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${tab.trackersBlockedOnTab}", style = MaterialTheme.typography.headlineSmall, color = ShieldGreen)
                        Text("Trackers Stopped", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(tab.activeDnsLabel, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text("Active DNS", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            MenuToggleRow(
                icon = Icons.Filled.Shield,
                title = "Block Ads on Sites",
                subtitle = "Filter EasyList & custom ad domains",
                checked = settings.adBlockEnabled,
                onCheckedChange = onToggleAdBlock
            )
            MenuToggleRow(
                icon = Icons.Filled.Dns,
                title = "Block Trackers",
                subtitle = "Stop analytics & fingerprinting beacons",
                checked = settings.trackerBlockEnabled,
                onCheckedChange = onToggleTrackerBlock
            )
            MenuToggleRow(
                icon = Icons.Filled.Public,
                title = "Auto DNS Switching (DoH)",
                subtitle = "Bypass ISP DNS blocks without VPN",
                checked = settings.autoDnsSwitchEnabled,
                onCheckedChange = onToggleAutoDns
            )

            Button(
                onClick = {
                    onDismiss()
                    onOpenDashboard()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Full Privacy & Data Dashboard")
            }
        }
    }
}
