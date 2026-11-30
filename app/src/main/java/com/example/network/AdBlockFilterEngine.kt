package com.example.network

import com.example.data.local.CustomFilterRuleEntity
import com.example.data.model.RuleType
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

enum class FilterDecision {
    ALLOWED,
    BLOCKED_AD,
    BLOCKED_TRACKER,
    BLOCKED_CUSTOM_RULE
}

object AdBlockFilterEngine {

    private val builtInAdDomains = hashSetOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adnxs.com",
        "adsrvr.org",
        "advertising.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "criteo.com",
        "criteo.net",
        "taboola.com",
        "outbrain.com",
        "mgid.com",
        "revcontent.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "ads.yahoo.com",
        "adcolony.com",
        "applovin.com",
        "vungle.com",
        "unityads.unity3d.com",
        "chartboost.com",
        "inmobi.com",
        "mopub.com",
        "smaato.net",
        "media.net",
        "amazon-adsystem.com",
        "aaxads.com",
        "casalemedia.com",
        "bidswitch.net",
        "turn.com",
        "yieldmo.com",
        "sharethrough.com",
        "triplelift.com",
        "33across.com",
        "teads.tv",
        "smartadserver.com",
        "adform.net",
        "zedo.com",
        "buysellads.com",
        "carbonads.net",
        "flashtalking.com",
        "adroll.com"
    )

    private val builtInTrackerDomains = hashSetOf(
        "google-analytics.com",
        "ssl.google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "analytics.google.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "an.facebook.com",
        "scorecardresearch.com",
        "quantserve.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "heapanalytics.com",
        "fullstory.com",
        "mouseflow.com",
        "crazyegg.com",
        "newrelic.com",
        "nr-data.net",
        "bugsnag.com",
        "sentry.io",
        "clarity.ms",
        "bat.bing.com",
        "ads-twitter.com",
        "analytics.twitter.com",
        "t.co",
        "snap.licdn.com",
        "px.ads.linkedin.com",
        "analytics.tiktok.com",
        "omtrdc.net",
        "demdex.net",
        "krxd.net",
        "bluekai.com",
        "rlcdn.com",
        "pippio.com",
        "mathtag.com",
        "liadm.com",
        "crwdcntrl.net",
        "chartbeat.com",
        "parsely.com",
        "branch.io",
        "appsflyer.com",
        "adjust.com",
        "kochava.com"
    )

    private val adPathHints = listOf(
        "/pagead/",
        "/ads/js",
        "/adserver",
        "/adframe",
        "doubleclick.net/gampad",
        "googlesyndication.com/pagead"
    )

    private val customBlockDomains = ConcurrentHashMap.newKeySet<String>()
    private val customAllowDomains = ConcurrentHashMap.newKeySet<String>()

    fun syncCustomRules(rules: List<CustomFilterRuleEntity>) {
        val nextBlock = HashSet<String>()
        val nextAllow = HashSet<String>()
        for (rule in rules) {
            if (!rule.enabled) continue
            val host = rule.pattern.trim().lowercase()
            if (host.isBlank()) continue
            if (rule.ruleType == RuleType.ALLOW_DOMAIN.name) {
                nextAllow.add(host)
            } else {
                nextBlock.add(host)
            }
        }
        customBlockDomains.clear()
        customBlockDomains.addAll(nextBlock)
        customAllowDomains.clear()
        customAllowDomains.addAll(nextAllow)
    }

    fun evaluate(
        url: String,
        pageHost: String?,
        adBlockEnabled: Boolean,
        trackerBlockEnabled: Boolean
    ): FilterDecision {
        val host = runCatching { URI(url).host?.lowercase() }.getOrNull() ?: return FilterDecision.ALLOWED

        // Never block the main page navigation host unless explicitly in custom block list
        if (matchesDomainSet(host, customAllowDomains)) {
            return FilterDecision.ALLOWED
        }

        if (adBlockEnabled && matchesDomainSet(host, customBlockDomains)) {
            return FilterDecision.BLOCKED_CUSTOM_RULE
        }

        val lowerUrl = url.lowercase()
        val isSameSite = pageHost != null && (host == pageHost || host.endsWith(".$pageHost"))

        if (adBlockEnabled && !isSameSite) {
            if (matchesDomainSet(host, builtInAdDomains) || adPathHints.any { lowerUrl.contains(it) }) {
                return FilterDecision.BLOCKED_AD
            }
        }

        if (trackerBlockEnabled && !isSameSite) {
            if (matchesDomainSet(host, builtInTrackerDomains)) {
                return FilterDecision.BLOCKED_TRACKER
            }
        }

        return FilterDecision.ALLOWED
    }

    fun shouldBlockDnsHost(host: String): Boolean {
        val clean = host.trim().lowercase().trimEnd('.')
        if (clean.isBlank()) return false
        if (matchesDomainSet(clean, customAllowDomains)) return false
        return matchesDomainSet(clean, customBlockDomains) ||
            matchesDomainSet(clean, builtInAdDomains) ||
            matchesDomainSet(clean, builtInTrackerDomains)
    }

    private fun matchesDomainSet(host: String, domainSet: Set<String>): Boolean {
        if (domainSet.isEmpty()) return false
        var current: String? = host
        while (current != null) {
            if (domainSet.contains(current)) return true
            val dot = current.indexOf('.')
            current = if (dot >= 0 && dot + 1 < current.length) current.substring(dot + 1) else null
        }
        return false
    }
}
