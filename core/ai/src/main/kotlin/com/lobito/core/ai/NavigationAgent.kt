package com.lobito.core.ai

object NavigationAgent {

    fun onPageLoaded(url: String, title: String) {
        SessionMemory.recordUrl(url)
        UserMemory.recordSiteVisit(extractDomain(url))
        UserMemory.recordActivity()
        EventBus.emit(LobitoEvent.PageLoaded(url, title))
    }

    fun onSearch(query: String) {
        SessionMemory.recordSearch(query)
        UserMemory.recordSearch(query)
        detectTopics(query)
        EventBus.emit(LobitoEvent.SearchPerformed(query))
    }

    fun onTabOpened(url: String, isIncognito: Boolean) {
        SessionMemory.recordTabOpened()
        EventBus.emit(LobitoEvent.TabOpened(url, isIncognito))
    }

    fun getSuggestions(): List<String> =
        UserMemory.getTopSites(5)

    private fun detectTopics(query: String) {
        val topics = mapOf(
            "noticias|news|titular" to "noticias",
            "tecnolog|android|kotlin|codigo|programar" to "tecnología",
            "futbol|deporte|sport" to "deportes",
            "musica|cancion|artista" to "música",
            "clima|tiempo|lluvia" to "clima",
            "finanzas|bitcoin|crypto|bolsa" to "finanzas"
        )
        topics.forEach { (pattern, topic) ->
            if (Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(query)) {
                UserMemory.recordTopic(topic)
            }
        }
    }

    private fun extractDomain(url: String) =
        url.replace("https://", "").replace("http://", "").split("/").first()
}
