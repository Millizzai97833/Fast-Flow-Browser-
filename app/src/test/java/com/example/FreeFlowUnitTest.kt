package com.example

import com.example.data.local.CustomFilterRuleEntity
import com.example.data.model.RuleType
import com.example.data.model.SearchEngine
import com.example.network.AdBlockFilterEngine
import com.example.network.FilterDecision
import com.example.network.StorageManager
import com.example.ui.BrowserViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeFlowUnitTest {

    @Test
    fun `adblock engine blocks known ads and trackers and respects whitelist`() {
        AdBlockFilterEngine.syncCustomRules(
            listOf(
                CustomFilterRuleEntity(pattern = "customads.example", ruleType = RuleType.BLOCK_DOMAIN.name, enabled = true),
                CustomFilterRuleEntity(pattern = "google-analytics.com", ruleType = RuleType.ALLOW_DOMAIN.name, enabled = true)
            )
        )

        assertEquals(
            FilterDecision.BLOCKED_AD,
            AdBlockFilterEngine.evaluate("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "news.com", true, true)
        )
        assertEquals(
            FilterDecision.BLOCKED_CUSTOM_RULE,
            AdBlockFilterEngine.evaluate("https://sub.customads.example/banner.png", "news.com", true, true)
        )
        assertEquals(
            FilterDecision.ALLOWED,
            AdBlockFilterEngine.evaluate("https://www.google-analytics.com/analytics.js", "news.com", true, true)
        )
        assertTrue(AdBlockFilterEngine.shouldBlockDnsHost("doubleclick.net"))
        assertFalse(AdBlockFilterEngine.shouldBlockDnsHost("wikipedia.org"))
    }

    @Test
    fun `omnibox resolves domains, search queries, and https upgrade`() {
        assertEquals(
            "https://wikipedia.org",
            BrowserViewModel.resolveUserInputToUrl("wikipedia.org", SearchEngine.GOOGLE, httpsOnly = false)
        )
        assertEquals(
            "https://duckduckgo.com/?q=privacy+browser",
            BrowserViewModel.resolveUserInputToUrl("privacy browser", SearchEngine.DUCKDUCKGO, httpsOnly = false)
        )
        assertEquals(
            "https://example.com",
            BrowserViewModel.resolveUserInputToUrl("http://example.com", SearchEngine.GOOGLE, httpsOnly = true)
        )
    }

    @Test
    fun `storage formatter formats bytes cleanly`() {
        assertEquals("0 B", StorageManager.formatBytes(0L))
        assertEquals("1.0 KB", StorageManager.formatBytes(1024L))
        assertEquals("2.0 MB", StorageManager.formatBytes(2L * 1024L * 1024L))
    }
}
