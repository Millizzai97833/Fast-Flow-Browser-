package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookmarkEntity
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserSettings
import com.example.ui.theme.IncognitoAccent
import com.example.ui.theme.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    settings: BrowserSettings,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onOpenUrl: (url: String, incognito: Boolean) -> Unit,
    onAddBookmark: (title: String, url: String, category: BookmarkCategory) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onUnlockVault: () -> Unit,
    onLockVault: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var vaultSubFilter by remember { mutableStateOf<BookmarkCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredBookmarks = remember(bookmarks, selectedTab, vaultSubFilter) {
        when (selectedTab) {
            0 -> bookmarks.filter { it.category == BookmarkCategory.POPULAR.name }
            1 -> bookmarks.filter { it.category == BookmarkCategory.SAVED.name }
            else -> bookmarks.filter { bm ->
                val cat = runCatching { BookmarkCategory.valueOf(bm.category) }.getOrNull()
                val isVault = cat?.isAdultVault == true
                if (!isVault) false else (vaultSubFilter == null || cat == vaultSubFilter)
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(strings.bookmarksTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bookmarks_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                },
                actions = {
                    if (selectedTab == 2 && settings.adultVaultUnlocked) {
                        IconButton(onClick = onLockVault) {
                            Icon(Icons.Filled.Lock, contentDescription = "Lock 18+ Vault")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab != 2 || settings.adultVaultUnlocked) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_bookmark_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addBookmark)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Popular") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Saved") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("18+ Section") }
                )
            }

            if (selectedTab == 2 && !settings.adultVaultUnlocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 440.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(strings.vault18Title, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Confirm you are 18 years or older to access the private 18+ bookmarks section (LGBTQ+, Straight, and custom user links). Sites can be launched directly in Incognito Mode with Ad-Block & Tracker Protection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onUnlockVault,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("unlock_18_vault_btn")
                            ) {
                                Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("I am 18+ · Unlock Section")
                            }
                        }
                    }
                }
            } else {
                if (selectedTab == 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = vaultSubFilter == null,
                            onClick = { vaultSubFilter = null },
                            label = { Text("All 18+") }
                        )
                        FilterChip(
                            selected = vaultSubFilter == BookmarkCategory.VAULT_18_LGBTQ,
                            onClick = { vaultSubFilter = BookmarkCategory.VAULT_18_LGBTQ },
                            label = { Text("LGBTQ+") }
                        )
                        FilterChip(
                            selected = vaultSubFilter == BookmarkCategory.VAULT_18_STRAIGHT,
                            onClick = { vaultSubFilter = BookmarkCategory.VAULT_18_STRAIGHT },
                            label = { Text("Straight") }
                        )
                        FilterChip(
                            selected = vaultSubFilter == BookmarkCategory.VAULT_18_GENERAL,
                            onClick = { vaultSubFilter = BookmarkCategory.VAULT_18_GENERAL },
                            label = { Text("General 18+") }
                        )
                    }
                }

                if (filteredBookmarks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No bookmarks in this category yet. Tap + to add any website.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredBookmarks, key = { it.id }) { bm ->
                            BookmarkRowCard(
                                bookmark = bm,
                                showCategoryBadge = selectedTab == 2,
                                onOpenNormal = { onOpenUrl(bm.url, selectedTab == 2) },
                                onOpenIncognito = { onOpenUrl(bm.url, true) },
                                onDelete = { onDeleteBookmark(bm.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBookmarkDialog(
            defaultCategory = when (selectedTab) {
                0 -> BookmarkCategory.POPULAR
                1 -> BookmarkCategory.SAVED
                else -> vaultSubFilter ?: BookmarkCategory.VAULT_18_LGBTQ
            },
            includeVaultCategories = selectedTab == 2 || settings.adultVaultUnlocked,
            onDismiss = { showAddDialog = false },
            onSave = { title, url, cat ->
                onAddBookmark(title, url, cat)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun BookmarkRowCard(
    bookmark: BookmarkEntity,
    showCategoryBadge: Boolean,
    onOpenNormal: () -> Unit,
    onOpenIncognito: () -> Unit,
    onDelete: () -> Unit
) {
    val categoryLabel = remember(bookmark.category) {
        runCatching { BookmarkCategory.valueOf(bookmark.category).label }.getOrDefault("Saved")
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenNormal() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = bookmark.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showCategoryBadge) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = bookmark.url,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpenIncognito) {
                Icon(Icons.Filled.VisibilityOff, contentDescription = "Open in Incognito", tint = IncognitoAccent)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Bookmark", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AddBookmarkDialog(
    defaultCategory: BookmarkCategory,
    includeVaultCategories: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, BookmarkCategory) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(defaultCategory) }

    val availableCategories = remember(includeVaultCategories) {
        if (includeVaultCategories) BookmarkCategory.entries
        else listOf(BookmarkCategory.POPULAR, BookmarkCategory.SAVED)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Site Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL (e.g. example.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) onSave(title, url, category)
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
