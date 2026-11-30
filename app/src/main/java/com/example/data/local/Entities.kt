package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BookmarkCategory
import com.example.data.model.DownloadStatus
import com.example.data.model.RuleType

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = BookmarkCategory.SAVED.name,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val host: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_filter_rules")
data class CustomFilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val ruleType: String = RuleType.BLOCK_DOMAIN.name,
    val listSource: String = "User Custom",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val localPath: String,
    val mimeType: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String = DownloadStatus.QUEUED.name,
    val threadCount: Int = 4,
    val speedBytesPerSec: Long = 0L,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dns_events")
data class DnsEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val host: String,
    val fromResolver: String,
    val toResolver: String,
    val reason: String,
    val latencyMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "privacy_stats")
data class PrivacyStatsEntity(
    @PrimaryKey val id: Int = 1,
    val adsBlocked: Long = 0L,
    val trackersBlocked: Long = 0L,
    val dnsQueriesFiltered: Long = 0L,
    val autoDnsSwitches: Long = 0L,
    val dataSavedBytes: Long = 0L,
    val totalDataUsedBytes: Long = 0L,
    val pagesVisited: Long = 0L
)
