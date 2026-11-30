package com.example.data

import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.CustomFilterRuleDao
import com.example.data.local.CustomFilterRuleEntity
import com.example.data.local.DnsEventDao
import com.example.data.local.DnsEventEntity
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.FreeFlowDatabase
import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntity
import com.example.data.local.PrivacyStatsDao
import com.example.data.local.PrivacyStatsEntity
import com.example.data.local.SettingsPreferences
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserSettings
import com.example.data.model.RuleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BrowserRepository(
    private val db: FreeFlowDatabase,
    private val settingsPrefs: SettingsPreferences
) {
    private val bookmarkDao: BookmarkDao = db.bookmarkDao()
    private val historyDao: HistoryDao = db.historyDao()
    private val filterDao: CustomFilterRuleDao = db.customFilterRuleDao()
    private val downloadDao: DownloadDao = db.downloadDao()
    private val dnsEventDao: DnsEventDao = db.dnsEventDao()
    private val statsDao: PrivacyStatsDao = db.privacyStatsDao()

    val settings: Flow<BrowserSettings> = settingsPrefs.settingsFlow
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    val filterRules: Flow<List<CustomFilterRuleEntity>> = filterDao.observeAll()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val dnsEvents: Flow<List<DnsEventEntity>> = dnsEventDao.observeRecent()
    val privacyStats: Flow<PrivacyStatsEntity> = statsDao.observeStats().map { it ?: PrivacyStatsEntity() }

    suspend fun ensureSeeded() {
        if (statsDao.getStatsOnce() == null) {
            statsDao.upsert(PrivacyStatsEntity())
        }
        if (bookmarkDao.count() == 0) {
            bookmarkDao.insertAll(FreeFlowDatabase.defaultBookmarks)
        }
        if (filterDao.count() == 0) {
            filterDao.insertAll(FreeFlowDatabase.defaultFilterRules)
        }
    }

    suspend fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        settingsPrefs.update(transform)
    }

    suspend fun addBookmark(title: String, url: String, category: BookmarkCategory) {
        bookmarkDao.insert(BookmarkEntity(title = title.trim(), url = url.trim(), category = category.name))
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun recordHistory(title: String, url: String, host: String) {
        historyDao.insert(HistoryEntity(title = title.ifBlank { host }, url = url, host = host))
        statsDao.incrementPageVisit()
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun addFilterRule(pattern: String, ruleType: RuleType) {
        val clean = pattern.trim().lowercase().removePrefix("http://").removePrefix("https://").substringBefore("/")
        if (clean.isNotBlank()) {
            filterDao.insert(CustomFilterRuleEntity(pattern = clean, ruleType = ruleType.name))
        }
    }

    suspend fun toggleFilterRule(rule: CustomFilterRuleEntity) {
        filterDao.update(rule.copy(enabled = !rule.enabled))
    }

    suspend fun deleteFilterRule(id: Long) = filterDao.deleteById(id)

    suspend fun getEnabledFilterRules(): List<CustomFilterRuleEntity> = filterDao.getEnabledOnce()

    suspend fun recordAdOrTrackerBlocked(isTracker: Boolean) {
        if (isTracker) {
            statsDao.incrementAdBlock(ads = 0L, trackers = 1L, savedBytes = 16_384L)
        } else {
            statsDao.incrementAdBlock(ads = 1L, trackers = 0L, savedBytes = 49_152L)
        }
    }

    suspend fun recordDnsFiltered() {
        statsDao.incrementDnsFiltered()
    }

    suspend fun recordDnsSwitch(host: String, fromResolver: String, toResolver: String, reason: String, latencyMs: Long) {
        dnsEventDao.insert(
            DnsEventEntity(
                host = host,
                fromResolver = fromResolver,
                toResolver = toResolver,
                reason = reason,
                latencyMs = latencyMs
            )
        )
        statsDao.incrementDnsSwitch()
    }

    suspend fun clearDnsEvents() = dnsEventDao.clearAll()

    suspend fun updateTotalDataUsed(bytes: Long) = statsDao.updateTotalDataUsed(bytes)

    suspend fun resetPrivacyStats() = statsDao.resetStats()

    suspend fun insertDownload(download: DownloadEntity): Long = downloadDao.insert(download)
    suspend fun updateDownload(download: DownloadEntity) = downloadDao.update(download)
    suspend fun getDownloadById(id: Long): DownloadEntity? = downloadDao.getById(id)
    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)
}
