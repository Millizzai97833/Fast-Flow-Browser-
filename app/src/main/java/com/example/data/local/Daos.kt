package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM bookmarks")
    suspend fun count(): Int
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 250")
    fun observeRecent(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface CustomFilterRuleDao {
    @Query("SELECT * FROM custom_filter_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomFilterRuleEntity>>

    @Query("SELECT * FROM custom_filter_rules WHERE enabled = 1")
    suspend fun getEnabledOnce(): List<CustomFilterRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: CustomFilterRuleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rules: List<CustomFilterRuleEntity>)

    @Update
    suspend fun update(rule: CustomFilterRuleEntity)

    @Query("DELETE FROM custom_filter_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM custom_filter_rules")
    suspend fun count(): Int
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getById(id: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity): Long

    @Update
    suspend fun update(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DnsEventDao {
    @Query("SELECT * FROM dns_events ORDER BY timestamp DESC LIMIT 50")
    fun observeRecent(): Flow<List<DnsEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: DnsEventEntity)

    @Query("DELETE FROM dns_events")
    suspend fun clearAll()
}

@Dao
interface PrivacyStatsDao {
    @Query("SELECT * FROM privacy_stats WHERE id = 1")
    fun observeStats(): Flow<PrivacyStatsEntity?>

    @Query("SELECT * FROM privacy_stats WHERE id = 1")
    suspend fun getStatsOnce(): PrivacyStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: PrivacyStatsEntity)

    @Query("UPDATE privacy_stats SET adsBlocked = adsBlocked + :ads, trackersBlocked = trackersBlocked + :trackers, dataSavedBytes = dataSavedBytes + :savedBytes WHERE id = 1")
    suspend fun incrementAdBlock(ads: Long, trackers: Long, savedBytes: Long)

    @Query("UPDATE privacy_stats SET dnsQueriesFiltered = dnsQueriesFiltered + 1, dataSavedBytes = dataSavedBytes + 18000 WHERE id = 1")
    suspend fun incrementDnsFiltered()

    @Query("UPDATE privacy_stats SET autoDnsSwitches = autoDnsSwitches + 1 WHERE id = 1")
    suspend fun incrementDnsSwitch()

    @Query("UPDATE privacy_stats SET pagesVisited = pagesVisited + 1 WHERE id = 1")
    suspend fun incrementPageVisit()

    @Query("UPDATE privacy_stats SET totalDataUsedBytes = :bytes WHERE id = 1")
    suspend fun updateTotalDataUsed(bytes: Long)

    @Query("UPDATE privacy_stats SET adsBlocked = 0, trackersBlocked = 0, dnsQueriesFiltered = 0, autoDnsSwitches = 0, dataSavedBytes = 0, totalDataUsedBytes = 0, pagesVisited = 0 WHERE id = 1")
    suspend fun resetStats()
}
