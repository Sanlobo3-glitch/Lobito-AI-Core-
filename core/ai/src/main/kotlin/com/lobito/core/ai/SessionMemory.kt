package com.lobito.core.ai

object SessionMemory {

    private val visitedUrls = mutableListOf<String>()
    private val searchQueries = mutableListOf<String>()
    private val aiInteractions = mutableListOf<String>()
    private var sessionStart = System.currentTimeMillis()
    private var pageCount = 0
    private var tabCount = 0

    fun recordUrl(url: String) {
        visitedUrls.add(url)
        pageCount++
        if (visitedUrls.size > 200) visitedUrls.removeAt(0)
    }

    fun recordSearch(query: String) {
        searchQueries.add(query)
        if (searchQueries.size > 50) searchQueries.removeAt(0)
    }

    fun recordAiInteraction(query: String) {
        aiInteractions.add(query)
        if (aiInteractions.size > 20) aiInteractions.removeAt(0)
    }

    fun recordTabOpened() { tabCount++ }

    fun getSessionDurationMin(): Long =
        (System.currentTimeMillis() - sessionStart) / 60000

    fun getVisitedUrls(): List<String> = visitedUrls.toList()
    fun getSearches(): List<String> = searchQueries.toList()
    fun getAiInteractions(): List<String> = aiInteractions.toList()

    fun getSummary(): String = buildString {
        appendLine("📱 SESIÓN ACTUAL")
        appendLine("⏱️ Duración: ${getSessionDurationMin()} min")
        appendLine("📄 Páginas visitadas: $pageCount")
        appendLine("🗂️ Pestañas abiertas: $tabCount")
        appendLine("🔍 Búsquedas: ${searchQueries.size}")
        appendLine("🤖 Consultas IA: ${aiInteractions.size}")
    }

    fun clear() {
        visitedUrls.clear()
        searchQueries.clear()
        aiInteractions.clear()
        sessionStart = System.currentTimeMillis()
        pageCount = 0
        tabCount = 0
    }
}
