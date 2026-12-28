package com.lobito.feature.resolvr

import org.junit.Assert.*
import org.junit.Test

class LevelSystemTest {

    @Test
    fun `nivel 1 con 0 XP`() {
        val info = LevelSystem.calculate(0)
        assertEquals(1, info.level)
        assertEquals("Aprendiz", info.title)
        assertEquals(0, info.progressXP)
        assertEquals(0f, info.progressPercent, 0.01f)
    }

    @Test
    fun `nivel 2 con exactamente 500 XP`() {
        val info = LevelSystem.calculate(500)
        assertEquals(2, info.level)
        assertEquals("Investigador", info.title)
        assertEquals(0, info.progressXP)
        assertEquals(0f, info.progressPercent, 0.01f)
    }

    @Test
    fun `progreso parcial dentro de un nivel`() {
        val info = LevelSystem.calculate(750)
        assertEquals(2, info.level)
        assertEquals(250, info.progressXP)
        assertEquals(0.5f, info.progressPercent, 0.01f)
    }

    @Test
    fun `nivel 9 es Leyenda y no desborda títulos`() {
        val info = LevelSystem.calculate(4000) // nivel 9
        assertEquals(9, info.level)
        assertEquals("Leyenda", info.title)
    }

    @Test
    fun `nivel mayor a 9 sigue usando titulo Leyenda`() {
        val info = LevelSystem.calculate(10_000) // nivel 21
        assertEquals("Leyenda", info.title)
    }

    @Test
    fun `xpForRisk critico retorna 500`() {
        assertEquals(500, LevelSystem.xpForRisk("crítico"))
        assertEquals(500, LevelSystem.xpForRisk("Crítico"))
        assertEquals(500, LevelSystem.xpForRisk("CRITICO"))
    }

    @Test
    fun `xpForRisk alto retorna 250`() {
        assertEquals(250, LevelSystem.xpForRisk("alto"))
        assertEquals(250, LevelSystem.xpForRisk("Alto"))
    }

    @Test
    fun `xpForRisk medio retorna 150`() {
        assertEquals(150, LevelSystem.xpForRisk("medio"))
    }

    @Test
    fun `xpForRisk bajo retorna 100`() {
        assertEquals(100, LevelSystem.xpForRisk("bajo"))
        assertEquals(100, LevelSystem.xpForRisk("desconocido"))
    }

    @Test
    fun `xpToNextLevel es correcto a mitad de nivel`() {
        assertEquals(250, LevelSystem.xpToNextLevel(250))
        assertEquals(500, LevelSystem.xpToNextLevel(0))
        assertEquals(1,   LevelSystem.xpToNextLevel(499))
    }

    @Test
    fun `totalXP se preserva en LevelInfo`() {
        val xp = 1337
        val info = LevelSystem.calculate(xp)
        assertEquals(xp, info.totalXP)
    }

    @Test
    fun `progressPercent nunca supera 1f`() {
        // XP exacto de nivel nunca da > 1
        (0..20).forEach { lvl ->
            val xp = lvl * 500
            val info = LevelSystem.calculate(xp)
            assertTrue("progressPercent > 1 en xp=$xp", info.progressPercent <= 1f)
        }
    }
}
