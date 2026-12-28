package com.lobito.feature.chat

import org.json.JSONObject

data class PieChartData(
    val title: String,
    val entries: List<Pair<String, Float>>,  // label → valor
    val colors: List<Int>
)

object LobitoChartParser {

    private val DEFAULT_COLORS = listOf(
        0xFF6200EE.toInt(), 0xFF03DAC6.toInt(), 0xFFFF6D00.toInt(),
        0xFFBB86FC.toInt(), 0xFF00BCD4.toInt(), 0xFFFF5252.toInt(),
        0xFF69F0AE.toInt(), 0xFFFFD740.toInt(), 0xFF40C4FF.toInt(),
        0xFFFF80AB.toInt()
    )

    // Detecta si el texto contiene un bloque ```chart-pie ... ```
    fun hasChart(text: String): Boolean =
        text.contains("```chart-pie", ignoreCase = true) ||
        text.contains("```chart_pie", ignoreCase = true)

    // Extrae el texto SIN el bloque de chart para mostrarlo en el TextView
    fun stripChartBlock(text: String): String =
        text.replace(Regex("```chart[-_]pie[\\s\\S]*?```", RegexOption.IGNORE_CASE), "").trim()

    // Parsea el bloque y devuelve PieChartData o null si falla
    fun parse(text: String): PieChartData? {
        return try {
            val regex = Regex("```chart[-_]pie\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
            val match = regex.find(text) ?: return null
            val json = JSONObject(match.groupValues[1].trim())
            val title = json.optString("title", "")
            val dataArr = json.getJSONArray("data")
            val entries = mutableListOf<Pair<String, Float>>()
            for (i in 0 until dataArr.length()) {
                val item = dataArr.getJSONObject(i)
                val label = item.optString("label", "Item $i")
                val value = item.optDouble("value", 0.0).toFloat()
                if (value > 0) entries.add(label to value)
            }
            if (entries.isEmpty()) return null
            PieChartData(title, entries, DEFAULT_COLORS)
        } catch (_: Exception) { null }
    }
}
