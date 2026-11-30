package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BookmarkCategory
import com.example.data.model.RuleType

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        CustomFilterRuleEntity::class,
        DownloadEntity::class,
        DnsEventEntity::class,
        PrivacyStatsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FreeFlowDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun customFilterRuleDao(): CustomFilterRuleDao
    abstract fun downloadDao(): DownloadDao
    abstract fun dnsEventDao(): DnsEventDao
    abstract fun privacyStatsDao(): PrivacyStatsDao

    companion object {
        @Volatile
        private var INSTANCE: FreeFlowDatabase? = null

        fun getInstance(context: Context): FreeFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FreeFlowDatabase::class.java,
                    "freeflow_browser.db"
                ).build().also { INSTANCE = it }
            }
        }

        val defaultBookmarks: List<BookmarkEntity> = listOf(
            BookmarkEntity(title = "Google", url = "https://www.google.com", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "Wikipedia", url = "https://www.wikipedia.org", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "GitHub", url = "https://github.com", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "YouTube", url = "https://m.youtube.com", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "Reddit", url = "https://www.reddit.com", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "BBC News", url = "https://www.bbc.com", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "Internet Archive", url = "https://archive.org", category = BookmarkCategory.POPULAR.name),
            BookmarkEntity(title = "OpenStreetMap", url = "https://www.openstreetmap.org", category = BookmarkCategory.SAVED.name),
            // 18+ Private Section starter bookmarks (LGBTQ+, Straight & General community/health hubs)
            BookmarkEntity(title = "GLAAD Community & Media", url = "https://glaad.org", category = BookmarkCategory.VAULT_18_LGBTQ.name),
            BookmarkEntity(title = "The Advocate", url = "https://www.advocate.com", category = BookmarkCategory.VAULT_18_LGBTQ.name),
            BookmarkEntity(title = "Trevor Project", url = "https://www.thetrevorproject.org", category = BookmarkCategory.VAULT_18_LGBTQ.name),
            BookmarkEntity(title = "LGBTQ+ Encyclopedia", url = "https://en.wikipedia.org/wiki/LGBTQ_culture", category = BookmarkCategory.VAULT_18_LGBTQ.name),
            BookmarkEntity(title = "Human Sexuality Wiki", url = "https://en.wikipedia.org/wiki/Human_sexuality", category = BookmarkCategory.VAULT_18_STRAIGHT.name),
            BookmarkEntity(title = "Planned Parenthood", url = "https://www.plannedparenthood.org", category = BookmarkCategory.VAULT_18_STRAIGHT.name),
            BookmarkEntity(title = "Adult Wellness Guide", url = "https://www.scarleteen.com", category = BookmarkCategory.VAULT_18_GENERAL.name),
            BookmarkEntity(title = "Reddit R18 Discussions", url = "https://www.reddit.com", category = BookmarkCategory.VAULT_18_GENERAL.name)
        )

        val defaultFilterRules: List<CustomFilterRuleEntity> = listOf(
            CustomFilterRuleEntity(pattern = "doubleclick.net", ruleType = RuleType.BLOCK_DOMAIN.name, listSource = "EasyList Core"),
            CustomFilterRuleEntity(pattern = "googlesyndication.com", ruleType = RuleType.BLOCK_DOMAIN.name, listSource = "EasyList Core"),
            CustomFilterRuleEntity(pattern = "google-analytics.com", ruleType = RuleType.BLOCK_DOMAIN.name, listSource = "EasyPrivacy"),
            CustomFilterRuleEntity(pattern = "scorecardresearch.com", ruleType = RuleType.BLOCK_DOMAIN.name, listSource = "EasyPrivacy"),
            CustomFilterRuleEntity(pattern = "taboola.com", ruleType = RuleType.BLOCK_DOMAIN.name, listSource = "EasyList Core"),
            CustomFilterRuleEntity(pattern = "outbrain.com", ruleType = RuleType.BLOCK_DOMAIN.name, listSource = "EasyList Core")
        )
    }
}
