package com.lobito.feature.resolvr

import android.app.Application
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.lobito.core.database.CaseDao
import com.lobito.core.database.CaseEntity
import com.lobito.core.database.XpDao
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ResolvRViewModelTest {

    @get:Rule
    val instantRule = InstantTaskExecutorRule()

    // UnconfinedTestDispatcher: ejecuta coroutines eagerly — cubre Dispatchers.IO también
    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var caseDao: CaseDao
    private lateinit var xpDao: XpDao
    private lateinit var app: Application
    private lateinit var viewModel: ResolvRViewModel

    private val caseCritico = CaseEntity(id=1L, sessionId="TEST", title="Fraude",
        diagnosis="d", recommendation="r", riskLevel="Crítico")
    private val caseAlto    = CaseEntity(id=2L, sessionId="TEST", title="Anomalía",
        diagnosis="d", recommendation="r", riskLevel="Alto")
    private val caseMedio   = CaseEntity(id=3L, sessionId="TEST", title="Retraso",
        diagnosis="d", recommendation="r", riskLevel="Medio")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        caseDao = mockk(relaxed = true)
        xpDao   = mockk(relaxed = true)
        app     = mockk(relaxed = true)
        every { caseDao.getCasesBySession(any()) } returns flowOf(emptyList())
        viewModel = ResolvRViewModel(app, caseDao, xpDao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Estado inicial ────────────────────────────────────

    @Test
    fun `levelInfo inicial es nivel 1 Aprendiz`() {
        val info = viewModel.levelInfo.value
        assertEquals(1, info.level)
        assertEquals("Aprendiz", info.title)
    }

    @Test
    fun `totalXP inicial es 0`() = runTest(testDispatcher) {
        assertEquals(0, viewModel.totalXP.value)
    }

    @Test
    fun `levelUpEvent inicial es null`() {
        assertNull(viewModel.levelUpEvent.value)
    }

    @Test
    fun `clearLevelUpEvent pone levelUpEvent en null`() {
        viewModel.clearLevelUpEvent()
        assertNull(viewModel.levelUpEvent.value)
    }

    // ── loadCasesForSession ───────────────────────────────

    @Test
    fun `loadCasesForSession calcula XP correctamente`() = runTest(testDispatcher) {
        every { caseDao.getCasesBySession("TEST") } returns
            flowOf(listOf(caseCritico, caseAlto, caseMedio))

        viewModel.loadCasesForSession("TEST")

        // 500 + 250 + 150 = 900
        assertEquals(900, viewModel.totalXP.value)
    }

    @Test
    fun `loadCasesForSession actualiza levelInfo`() = runTest(testDispatcher) {
        // 500+250 = 750 XP → nivel 2
        every { caseDao.getCasesBySession("TEST") } returns
            flowOf(listOf(caseCritico, caseAlto))

        viewModel.loadCasesForSession("TEST")

        assertEquals(2, viewModel.levelInfo.value.level)
        assertEquals("Investigador", viewModel.levelInfo.value.title)
    }

    @Test
    fun `loadCasesForSession con lista vacia mantiene XP en 0`() = runTest(testDispatcher) {
        every { caseDao.getCasesBySession("TEST") } returns flowOf(emptyList())
        viewModel.loadCasesForSession("TEST")
        assertEquals(0, viewModel.totalXP.value)
    }

    @Test
    fun `loadCasesForSession detecta level up al cruzar nivel`() = runTest(testDispatcher) {
        // Primero nivel 1 (300 XP)
        every { caseDao.getCasesBySession("S1") } returns
            flowOf(listOf(caseMedio.copy(id=10), caseMedio.copy(id=11)))
        viewModel.loadCasesForSession("S1")
        val nivelAntes = viewModel.levelInfo.value.level
        assertEquals(1, nivelAntes)

        // Luego suficiente XP para nivel 2 (500 XP exactos)
        every { caseDao.getCasesBySession("S1") } returns
            flowOf(listOf(caseCritico.copy(id=20)))
        viewModel.loadCasesForSession("S1")

        assertEquals(2, viewModel.levelUpEvent.value)
    }

    // ── registerCaseXp ───────────────────────────────────

    @Test
    fun `registerCaseXp inserta 500 XP para critico`() = runTest(testDispatcher) {
        viewModel.registerCaseXp("crítico", "SESSION_RICHARD")

        coVerify {
            xpDao.insertXpEvent(match { e ->
                e.xpAmount == 500 && e.sessionId == "SESSION_RICHARD" && e.reason == "case_resolved"
            })
        }
    }

    @Test
    fun `registerCaseXp inserta 250 XP para alto`() = runTest(testDispatcher) {
        viewModel.registerCaseXp("alto", "S1")
        coVerify { xpDao.insertXpEvent(match { it.xpAmount == 250 }) }
    }

    // ── deleteCase ───────────────────────────────────────

    @Test
    fun `deleteCase llama a caseDao deleteCaseById`() = runTest(testDispatcher) {
        viewModel.deleteCase(42L)
        coVerify { caseDao.deleteCaseById(42L) }
    }
}
