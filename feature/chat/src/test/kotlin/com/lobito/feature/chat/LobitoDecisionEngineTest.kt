package com.lobito.feature.chat

import com.google.common.truth.Truth.assertThat
import com.lobito.core.database.LobitoTelemetryManager
import com.lobito.core.database.LobitoUsageMonitor
import io.mockk.*
import io.mockk.coEvery
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Tests unitarios para LobitoDecisionEngine
 * Cubre toda la lógica de routing:
 *   Online / Cache / Offline (CRITICAL, RAM, AI deshabilitada)
 *   compactMode (DEGRADED, CPU alta)
 *   registerTimeout / resetTimeouts
 */
class LobitoDecisionEngineTest {

    private lateinit var telemetryManager: LobitoTelemetryManager
    private lateinit var diagnosticsEngine: LobitoDiagnosticsEngine
    private lateinit var cacheManager: LobitoCacheManager
    private lateinit var usageMonitor: LobitoUsageMonitor
    private lateinit var basicEngine: BasicResponseEngine
    private lateinit var engine: LobitoDecisionEngine

    @Before
    fun setup() {
        // Mocks relajados — métodos no configurados devuelven defaults seguros
        telemetryManager = mockk(relaxed = true)
        diagnosticsEngine = mockk(relaxed = true)
        cacheManager = mockk(relaxed = true)
        usageMonitor = mockk(relaxed = true)
        basicEngine = mockk(relaxed = true)

        // LobitoTelemetryManager.getDetailedReport() es companion/static
        mockkObject(LobitoTelemetryManager.Companion)
        every { LobitoTelemetryManager.getDetailedReport(any()) } returns "reporte-test"

        // Estado base: red normal, sin presión de recursos, sin caché
        coEvery { cacheManager.getCachedResponse(any()) } returns null
        coEvery { diagnosticsEngine.getNetworkMode() } returns NetworkMode.NORMAL
        coEvery { usageMonitor.isCpuHigh() } returns false
        coEvery { usageMonitor.isRamCritical() } returns false
        every { basicEngine.generateResponse(any(), any()) } returns "respuesta-offline"

        engine = LobitoDecisionEngine(
            telemetryManager, diagnosticsEngine, cacheManager, usageMonitor, basicEngine
        )
    }

    @After
    fun teardown() {
        unmockkAll()
    }

    // ── Test 1: Ruta feliz → Online, compactMode=false ────────────
    @Test
    fun `processPrompt - condiciones normales devuelve Online sin compactMode`() = runBlocking {
        val result = engine.processPrompt("Explícame coroutines", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Online::class.java)
        assertThat((result as DecisionResult.Online).compactMode).isFalse()
        assertThat(result.prompt).isEqualTo("Explícame coroutines")
    }

    // ── Test 2: Online incluye contexto de telemetría ─────────────
    @Test
    fun `processPrompt - Online incluye contexto del reporte de comportamiento`() = runBlocking {
        every { LobitoTelemetryManager.getDetailedReport(any()) } returns "telemetry-summary-v2"
        // mockkObject ya activo desde @Before

        val result = engine.processPrompt("hola", "Richard") as DecisionResult.Online

        assertThat(result.context).isEqualTo("telemetry-summary-v2")
    }

    // ── Test 3: Cache hit → devuelve la respuesta cacheada ────────
    @Test
    fun `processPrompt - cache hit devuelve DecisionResult Cache`() = runBlocking {
        coEvery { cacheManager.getCachedResponse("pregunta cacheada") } returns "respuesta del cache"

        val result = engine.processPrompt("pregunta cacheada", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Cache::class.java)
        assertThat((result as DecisionResult.Cache).response).isEqualTo("respuesta del cache")
    }

    // ── Test 4: Red CRITICAL → fuerza Offline ────────────────────
    @Test
    fun `processPrompt - red CRITICAL fuerza DecisionResult Offline`() = runBlocking {
        coEvery { diagnosticsEngine.getNetworkMode() } returns NetworkMode.CRITICAL

        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Offline::class.java)
    }

    // ── Test 5: RAM crítica → fuerza Offline ─────────────────────
    @Test
    fun `processPrompt - RAM critica fuerza DecisionResult Offline`() = runBlocking {
        coEvery { usageMonitor.isRamCritical() } returns true

        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Offline::class.java)
    }

    // ── Test 6: Red DEGRADED → Online con compactMode=true ────────
    @Test
    fun `processPrompt - red DEGRADED activa compactMode en Online`() = runBlocking {
        coEvery { diagnosticsEngine.getNetworkMode() } returns NetworkMode.DEGRADED

        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Online::class.java)
        assertThat((result as DecisionResult.Online).compactMode).isTrue()
    }

    // ── Test 7: CPU alta → Online con compactMode=true ────────────
    @Test
    fun `processPrompt - CPU alta fuerza Offline via isResourceConstrained`() = runBlocking {
        // isCpuHigh=true → isResourceConstrained=true → mismo path que RAM crítica
        coEvery { usageMonitor.isCpuHigh() } returns true

        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Offline::class.java)
    }

    // ── Test 8: 3 timeouts consecutivos deshabilitan AI ──────────
    @Test
    fun `registerTimeout - 3 timeouts consecutivos fuerzan Offline`() = runBlocking {
        repeat(3) { engine.registerTimeout() }

        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Offline::class.java)
        assertThat((result as DecisionResult.Offline).response).isEqualTo("respuesta-offline")
    }

    // ── Test 9: Menos de 3 timeouts NO deshabilitan AI ───────────
    @Test
    fun `registerTimeout - 2 timeouts consecutivos no deshabilitan AI`() = runBlocking {
        repeat(2) { engine.registerTimeout() }

        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Online::class.java)
    }

    // ── Test 10: resetTimeouts reinicia el contador ───────────────
    @Test
    fun `resetTimeouts - reinicia contador permitiendo nuevos timeouts desde cero`() = runBlocking {
        // Acumular 2 timeouts, resetear, acumular 2 más → total efectivo = 2, no 4
        repeat(2) { engine.registerTimeout() }
        engine.resetTimeouts()
        repeat(2) { engine.registerTimeout() }

        // Con solo 2 timeouts efectivos, el AI sigue activo
        val result = engine.processPrompt("hola", "Richard")

        assertThat(result).isInstanceOf(DecisionResult.Online::class.java)
    }
}
