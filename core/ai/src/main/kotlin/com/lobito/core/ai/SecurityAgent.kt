package com.lobito.core.ai

object SecurityAgent {

    private val phishingPatterns = listOf(
        "paypal-", "amazon-", "google-login", "facebook-login",
        "secure-bank", "verify-account", "update-payment"
    )

    private val malwarePatterns = listOf(
        "free-download", "crack", "keygen", "warez",
        "hack-tool", "cheat-engine"
    )

    fun analyzeUrl(url: String): ThreatLevel {
        val lower = url.lowercase()
        return when {
            phishingPatterns.any { lower.contains(it) } -> ThreatLevel.PHISHING
            malwarePatterns.any { lower.contains(it) } -> ThreatLevel.MALWARE
            KnowledgeStore.isRiskyDomain(extractDomain(url)) -> ThreatLevel.KNOWN_RISK
            else -> ThreatLevel.SAFE
        }
    }

    fun onDomainBlocked(domain: String, reason: String) {
        UserMemory.recordBlockedDomain(domain)
        KnowledgeStore.markRiskyDomain(domain, reason)
        EventBus.emit(LobitoEvent.DomainBlocked(domain, reason))
    }

    fun onTrackerDetected(domain: String) {
        EventBus.emit(LobitoEvent.TrackerBlocked(domain))
    }

    fun onThreatDetected(url: String, type: String) {
        KnowledgeStore.markRiskyDomain(extractDomain(url), type)
        EventBus.emit(LobitoEvent.ThreatDetected(url, type))
    }

    private fun extractDomain(url: String) =
        url.replace("https://", "").replace("http://", "").split("/").first()

    enum class ThreatLevel { SAFE, PHISHING, MALWARE, KNOWN_RISK }
}
