package com.lobito.core.ai

object DomainSecurity {

    private val trackerList = setOf(
        "doubleclick.net", "googlesyndication.com", "adnxs.com",
        "facebook.net", "ads.twitter.com", "googleadservices.com",
        "amazon-adsystem.com", "advertising.com", "scorecardresearch.com",
        "quantserve.com", "chartbeat.com", "hotjar.com"
    )

    private val phishingKeywords = listOf(
        "paypal-secure", "amazon-verify", "google-signin-",
        "facebook-login-", "apple-id-verify", "bank-secure-login"
    )

    private val malwareKeywords = listOf(
        "free-crack", "keygen-", "warez-", "nulled-",
        "hack-tool", "cheat-download"
    )

    fun isTracker(domain: String): Boolean =
        trackerList.any { domain.contains(it) }

    fun isPhishing(url: String): Boolean =
        phishingKeywords.any { url.lowercase().contains(it) }

    fun isMalware(url: String): Boolean =
        malwareKeywords.any { url.lowercase().contains(it) }

    fun scanUrl(url: String): ScanResult {
        val domain = extractDomain(url)
        return when {
            isPhishing(url) -> ScanResult(
                domain, ThreatType.PHISHING,
                "⚠️ Posible sitio de phishing detectado"
            )
            isMalware(url) -> ScanResult(
                domain, ThreatType.MALWARE,
                "🦠 Posible malware detectado"
            )
            isTracker(domain) -> ScanResult(
                domain, ThreatType.TRACKER,
                "👁️ Rastreador detectado"
            )
            KnowledgeStore.isRiskyDomain(domain) -> ScanResult(
                domain, ThreatType.KNOWN_RISK,
                "🚫 Dominio marcado como riesgoso"
            )
            else -> ScanResult(domain, ThreatType.SAFE, "✅ Seguro")
        }
    }

    data class ScanResult(
        val domain: String,
        val threatType: ThreatType,
        val message: String
    ) {
        val isSafe get() = threatType == ThreatType.SAFE
    }

    enum class ThreatType { SAFE, TRACKER, PHISHING, MALWARE, KNOWN_RISK }

    private fun extractDomain(url: String) =
        url.replace("https://", "").replace("http://", "")
            .split("/").first().lowercase()
}
