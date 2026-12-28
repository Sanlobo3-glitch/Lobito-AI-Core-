package com.lobito.core.ai

object BehaviorAnalyzer {

    private val eventLog = mutableListOf<LobitoEvent>()
    private val urlFrequency = mutableMapOf<String, Int>()
    private val searchFrequency = mutableMapOf<String, Int>()
    private val hourlyActivity = mutableMapOf<Int, Int>()

    fun record(event: LobitoEvent) {
        eventLog.add(event)
        if (eventLog.size > 500) eventLog.removeAt(0)

        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        hourlyActivity[hour] = (hourlyActivity[hour] ?: 0) + 1

        when (event) {
            is LobitoEvent.PageLoaded -> {
                val domain = extractDomain(event.url)
                urlFrequency[domain] = (urlFrequency[domain] ?: 0) + 1
            }
            is LobitoEvent.SearchPerformed -> {
                searchFrequency[event.query] = (searchFrequency[event.query] ?: 0) + 1
            }
            else -> {}
        }
    }

    fun getTopSites(limit: Int = 5): List<Pair<String, Int>> =
        urlFrequency.entries.sortedByDescending { it.value }
            .take(limit).map { it.key to it.value }

    fun getTopSearches(limit: Int = 5): List<Pair<String, Int>> =
        searchFrequency.entries.sortedByDescending { it.value }
            .take(limit).map { it.key to it.value }

    fun getPeakHour(): Int =
        hourlyActivity.maxByOrNull { it.value }?.key ?: -1

    fun getSummary(): String {
        val sites = getTopSites(3).joinToString { "${it.first}(${it.second})" }
        val searches = getTopSearches(3).joinToString { "${it.first}(${it.second})" }
        val peak = getPeakHour()
        return "🧠 Top sites: $sites\n🔍 Top búsquedas: $searches\n⏰ Hora pico: ${peak}h"
    }

    private fun extractDomain(url: String): String {
        return try {
            url.replace("https://", "").replace("http://", "").split("/").first()
        } catch (e: Exception) { url }
    }

    fun clear() {
        eventLog.clear()
        urlFrequency.clear()
        searchFrequency.clear()
        hourlyActivity.clear()
    }
}
