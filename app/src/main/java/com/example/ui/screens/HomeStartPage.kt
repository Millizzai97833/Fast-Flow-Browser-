package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.PrivacyStatsEntity
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserSettings
import com.example.data.model.SearchEngine
import com.example.network.StorageManager
import com.example.ui.theme.IncognitoAccent
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ShieldGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeStartPage(
    isIncognito: Boolean,
    settings: BrowserSettings,
    stats: PrivacyStatsEntity,
    bookmarks: List<BookmarkEntity>,
    vpnRunning: Boolean,
    onFocusSearchBar: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenBookmarks: (initialTab: Int) -> Unit,
    onOpenDownloads: () -> Unit,
    onToggleVpn: () -> Unit,
    onToggleAutoDns: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onClearCacheOneTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val popularBookmarks = bookmarks
        .filter { it.category == BookmarkCategory.POPULAR.name || it.category == BookmarkCategory.SAVED.name }
        .take(8)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDashboard() }
                        .testTag("home_hero_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_privacy_shield_hero),
                            contentDescription = "FreeFlow Privacy Shield Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x66071124),
                                            Color(0xCC071124),
                                            Color(0xF2071124)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isIncognito) IncognitoAccent.copy(alpha = 0.22f)
                                        else Color(0xFF00E5FF).copy(alpha = 0.18f)
                                    ) {
                                        Icon(
                                            imageVector = if (isIncognito) Icons.Filled.VisibilityOff else Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = if (isIncognito) IncognitoAccent else Color(0xFF00E5FF),
                                            modifier = Modifier
                                                .padding(8.dp)
                                                .size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isIncognito) "${strings.brandTitle} · ${strings.incognitoMode}" else strings.brandTitle,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = strings.brandSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFB5CCE6)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (vpnRunning) ShieldGreen.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VpnKey,
                                            contentDescription = null,
                                            tint = if (vpnRunning) ShieldGreen else Color(0xFF9FB4D1),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (vpnRunning) strings.vpnActive else "DoH",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(22.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniHeroMetric(
                                    label = strings.adsBlocked,
                                    value = stats.adsBlocked.toString(),
                                    accent = Color(0xFF00E5FF),
                                    modifier = Modifier.weight(1f)
                                )
                                MiniHeroMetric(
                                    label = strings.trackersBlocked,
                                    value = stats.trackersBlocked.toString(),
                                    accent = ShieldGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniHeroMetric(
                                    label = strings.dataSaved,
                                    value = StorageManager.formatBytes(stats.dataSavedBytes),
                                    accent = Color(0xFFFFC857),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Omnibox Trigger & Search Engine Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onFocusSearchBar() }
                            .testTag("home_search_trigger"),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(settings.searchEngine.accentHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = settings.searchEngine.badgeLetter,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "${settings.searchEngine.displayName} · ${strings.searchOrEnterUrl}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SearchEngine.entries.forEach { engine ->
                            val selected = engine == settings.searchEngine
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSearchEngine(engine) },
                                label = {
                                    Text(
                                        text = engine.displayName,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(engine.accentHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = engine.badgeLetter,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // Quick Shield & Utility Toggles
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Filled.VpnKey,
                        title = strings.vpnShield,
                        subtitle = if (vpnRunning) strings.vpnActive else strings.vpnOff,
                        active = vpnRunning,
                        onClick = onToggleVpn,
                        tag = "quick_vpn_toggle"
                    )
                    QuickActionTile(
                        icon = Icons.Filled.Dns,
                        title = strings.autoDns,
                        subtitle = if (settings.autoDnsSwitchEnabled) "Smart DoH" else "Manual",
                        active = settings.autoDnsSwitchEnabled,
                        onClick = onToggleAutoDns,
                        tag = "quick_autodns_toggle"
                    )
                    QuickActionTile(
                        icon = Icons.Filled.DesktopWindows,
                        title = strings.desktopMode,
                        subtitle = if (settings.desktopMode) "Desktop" else "Mobile",
                        active = settings.desktopMode,
                        onClick = onToggleDesktopMode,
                        tag = "quick_desktop_toggle"
                    )
                    QuickActionTile(
                        icon = Icons.Filled.CleaningServices,
                        title = strings.clearCacheOneTap,
                        subtitle = "Instant",
                        active = false,
                        onClick = onClearCacheOneTap,
                        tag = "quick_clear_cache"
                    )
                }
            }

            // Popular Bookmarks Grid + 18+ Private Vault Shortcut
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.quickBookmarks,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenBookmarks(0) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        maxItemsInEachRow = 4,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        popularBookmarks.forEach { bm ->
                            SpeedDialTile(
                                title = bm.title,
                                letter = bm.title.firstOrNull()?.uppercaseChar()?.toString() ?: "W",
                                accent = speedDialColorFor(bm.url),
                                onClick = { onOpenUrl(bm.url) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Feature Hub Cards (Privacy Dashboard, 18+ Vault, Multi-Thread Downloads)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubShortcutCard(
                        icon = Icons.Filled.Security,
                        title = "Dashboard",
                        subtitle = "${stats.autoDnsSwitches} DNS switches",
                        onClick = onOpenDashboard,
                        modifier = Modifier.weight(1f),
                        tag = "hub_dashboard"
                    )
                    HubShortcutCard(
                        icon = Icons.Filled.Lock,
                        title = "18+ Section",
                        subtitle = "LGBTQ+ & All",
                        onClick = { onOpenBookmarks(2) },
                        modifier = Modifier.weight(1f),
                        tag = "hub_18_vault"
                    )
                    HubShortcutCard(
                        icon = Icons.Filled.Download,
                        title = "Downloads",
                        subtitle = "${settings.downloadThreads}-thread",
                        onClick = onOpenDownloads,
                        modifier = Modifier.weight(1f),
                        tag = "hub_downloads"
                    )
                }
            }

            // Team Millizai Footer Credit under Website Menu in Home
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.teamCredit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniHeroMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD0E0F5),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    title: String,
    letter: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(16.dp),
            color = accent.copy(alpha = 0.16f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HubShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun speedDialColorFor(url: String): Color = when {
    url.contains("google.com") -> Color(0xFF4285F4)
    url.contains("wikipedia") -> Color(0xFF90A4AE)
    url.contains("github") -> Color(0xFF8B6CFF)
    url.contains("duckduckgo") -> Color(0xFFDE5833)
    url.contains("youtube") -> Color(0xFFFF3D57)
    url.contains("reddit") -> Color(0xFFFF6D2D)
    url.contains("bbc") -> Color(0xFFE53935)
    url.contains("archive") -> Color(0xFF00C896)
    else -> Color(0xFF00E5FF)
}
