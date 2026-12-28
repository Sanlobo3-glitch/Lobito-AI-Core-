package com.lobito.feature.resolvr

object LevelSystem {

    // 500 XP por nivel — escala lineal simple
    private const val XP_PER_LEVEL = 500

    data class LevelInfo(
        val level: Int,
        val title: String,
        val totalXP: Int,
        val progressXP: Int,      // XP dentro del nivel actual
        val progressPercent: Float // 0.0 - 1.0
    )

    private val TITLES = listOf(
        "Aprendiz",       // 1
        "Investigador",   // 2
        "Analista",       // 3
        "Consultor",      // 4
        "Estratega",      // 5
        "Auditor Senior", // 6
        "Maestro Core",   // 7
        "Elite ResolvR",  // 8
        "Leyenda"         // 9+
    )

    fun calculate(totalXP: Int): LevelInfo {
        val level = (totalXP / XP_PER_LEVEL) + 1
        val progressXP = totalXP % XP_PER_LEVEL
        val progressPercent = progressXP.toFloat() / XP_PER_LEVEL.toFloat()
        val titleIndex = (level - 1).coerceIn(0, TITLES.lastIndex)
        return LevelInfo(
            level = level,
            title = TITLES[titleIndex],
            totalXP = totalXP,
            progressXP = progressXP,
            progressPercent = progressPercent
        )
    }

    fun xpForRisk(riskLevel: String): Int = when (riskLevel.lowercase()) {
        "crítico", "critico" -> 500
        "alto"               -> 250
        "medio"              -> 150
        else                 -> 100
    }

    fun xpToNextLevel(totalXP: Int): Int {
        val progressXP = totalXP % XP_PER_LEVEL
        return XP_PER_LEVEL - progressXP
    }
}
