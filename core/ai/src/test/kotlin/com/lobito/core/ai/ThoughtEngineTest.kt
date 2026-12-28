package com.lobito.core.ai

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test

class ThoughtEngineTest {

    private lateinit var engine: ThoughtEngine

    @Before
    fun setup() {
        engine = ThoughtEngine()
    }

    // ── estimateComplexity ─────────────────────────────────────────

    @Test
    fun `mensaje simple tiene complejidad baja`() {
        val score = engine.estimateComplexity("hola")
        assertThat(score).isLessThan(0.4f)
    }

    @Test
    fun `mensaje con palabra tecnica tiene complejidad alta`() {
        val score = engine.estimateComplexity("refactoriza el viewmodel con coroutines")
        // techKeywords suma 0.3f — threshold correcto es > 0.25f
        assertThat(score).isGreaterThan(0.25f)
    }

    @Test
    fun `mensaje con archivos adjuntos tiene complejidad base alta`() {
        val score = engine.estimateComplexity("analiza esto", hasFiles = true)
        assertThat(score).isAtLeast(0.5f)
    }

    @Test
    fun `mensaje muy largo tiene complejidad mayor`() {
        val long = "palabra ".repeat(50)
        val short = "hola"
        assertThat(engine.estimateComplexity(long))
            .isGreaterThan(engine.estimateComplexity(short))
    }

    @Test
    fun `complejidad nunca supera 1f`() {
        val text = "gradle viewmodel coroutine refactor activity dependency " +
                   "analiza compara explica código implementa ".repeat(10)
        val score = engine.estimateComplexity(text, hasFiles = true)
        assertThat(score).isAtMost(1.0f)
    }

    @Test
    fun `complejidad nunca es negativa`() {
        val score = engine.estimateComplexity("")
        assertThat(score).isAtLeast(0.0f)
    }

    // ── think ──────────────────────────────────────────────────────

    @Test
    fun `mensaje simple devuelve prompt sin modificar`() {
        val result = engine.think("hola", "")
        assertThat(result.finalPrompt).isEqualTo("hola")
        assertThat(result.thoughts).isEmpty()
    }

    @Test
    fun `mensaje complejo devuelve prompt enriquecido`() {
        val result = engine.think("implementa un viewmodel con coroutines", "")
        assertThat(result.finalPrompt).contains("implementa un viewmodel")
        assertThat(result.complexity).isGreaterThan(0.4f)
    }

    @Test
    fun `think no lanza excepcion con texto vacio`() {
        val result = engine.think("", "")
        assertThat(result).isNotNull()
    }

    @Test
    fun `think no lanza excepcion con texto muy largo`() {
        val text = "a ".repeat(1000)
        val result = engine.think(text, "")
        assertThat(result).isNotNull()
    }
}
