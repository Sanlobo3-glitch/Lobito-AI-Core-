package com.lobito.feature.chat

import android.app.Application
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import com.lobito.core.ai.LobitoRAGEngine
import com.lobito.core.utils.LobitoIntegrityChecker
import io.mockk.*
import com.lobito.core.ai.LobitoAIOperations
import io.mockk.coEvery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Tests unitarios para AIChatViewModel.
 * Cubre: estado inicial, selección de archivos,
 * gestión de sesiones, y guardias de entrada.
 *
 * El init block del ViewModel usa DB y AndroidKeystore;
 * todos los puntos de entrada Android están mockeados.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AIChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var viewModel: AIChatViewModel
    private lateinit var repository: ChatRepository
    private lateinit var memory: LobitoMemoryManager
    private lateinit var ragEngine: LobitoRAGEngine
    private lateinit var mockApp: Application
    private lateinit var mockCacheManager: LobitoCacheManager
    private lateinit var mockAiOperations: LobitoAIOperations

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Crear mocks de dependencias PRIMERO, antes de configurar statics
        // Así evitamos que MockK intente crear stubs de Context con any()
        repository = mockk(relaxed = true)
        coEvery { repository.getAllSessions() } returns emptyFlow()
        coEvery { repository.loadMessages(any()) } returns emptyList()
        memory    = mockk(relaxed = true)
        ragEngine = mockk(relaxed = true)
        mockApp   = mockk(relaxed = true)

        mockCacheManager = mockk(relaxed = true)
        mockAiOperations = mockk(relaxed = true)

        mockkObject(LobitoIntegrityChecker)
        every { LobitoIntegrityChecker.getIntegrityReport(mockApp) } returns
            mockk(relaxed = true) { every { isRooted } returns false }

        viewModel = AIChatViewModel(mockApp, repository, memory, ragEngine, mockCacheManager, mockAiOperations)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    // ── Test 1 ─────────────────────────────────────────────────────
    @Test
    fun `estado inicial - messages es lista vacia`() {
        assertThat(viewModel.messages.value).isEmpty()
    }

    // ── Test 2 ─────────────────────────────────────────────────────
    @Test
    fun `estado inicial - isLoading es false`() {
        assertThat(viewModel.isLoading.value).isFalse()
    }

    // ── Test 3 ─────────────────────────────────────────────────────
    @Test
    fun `estado inicial - overlayStatus es null`() {
        assertThat(viewModel.overlayStatus.value).isNull()
    }

    // ── Test 4 ─────────────────────────────────────────────────────
    @Test
    fun `addSelectedFile - agrega URI a la lista`() {
        val uri = mockk<Uri>()
        viewModel.addSelectedFile(uri)
        assertThat(viewModel.selectedFiles.value).contains(uri)
    }

    // ── Test 5 ─────────────────────────────────────────────────────
    @Test
    fun `addSelectedFile - no duplica URIs ya existentes`() {
        val uri = mockk<Uri>()
        viewModel.addSelectedFile(uri)
        viewModel.addSelectedFile(uri)
        assertThat(viewModel.selectedFiles.value).hasSize(1)
    }

    // ── Test 6 ─────────────────────────────────────────────────────
    @Test
    fun `removeFile - elimina URI de la lista`() {
        val uri = mockk<Uri>()
        viewModel.addSelectedFile(uri)
        viewModel.removeFile(uri)
        assertThat(viewModel.selectedFiles.value).doesNotContain(uri)
    }

    // ── Test 7 ─────────────────────────────────────────────────────
    @Test
    fun `createNewSession - limpia messages y genera nuevo sessionId`() = runTest {
        val previousId = viewModel.sessionId
        viewModel.createNewSession()
        assertThat(viewModel.messages.value).isEmpty()
        assertThat(viewModel.sessionId).isNotEqualTo(previousId)
    }

    // ── Test 8 ─────────────────────────────────────────────────────
    @Test
    fun `switchSession - actualiza el sessionId activo`() {
        viewModel.switchSession("session_nuevo_123")
        assertThat(viewModel.sessionId).isEqualTo("session_nuevo_123")
    }

    // ── Test 9 ─────────────────────────────────────────────────────
    @Test
    fun `sendMessage con texto vacio no activa isLoading`() {
        // sendMessage("") retorna early — sin coroutines, no necesita runTest
        viewModel.sendMessage("")
        assertThat(viewModel.isLoading.value).isFalse()
    }

    // ── Test 10 ────────────────────────────────────────────────────
    @Test
    fun `retryLastMessage sin mensaje previo no lanza excepcion`() = runTest {
        // lastUserMessage == "" → sendMessage no es invocado
        val result = runCatching { viewModel.retryLastMessage() }
        assertThat(result.isSuccess).isTrue()
        assertThat(viewModel.isLoading.value).isFalse()
    }
}
