package com.lobito.feature.chat

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lobito.core.ai.CoreEvent
import com.lobito.core.database.*
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.ProfileManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.lobito.core.ai.LocalLLMEngine
import com.lobito.core.ai.LobitoAIOperations
import com.lobito.core.ai.CognitivePipeline
import com.lobito.core.ai.LobitoRAGEngine
import kotlinx.coroutines.*
import com.lobito.core.utils.LobitoErrorHandler
import kotlinx.coroutines.flow.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
open class AIChatViewModel @Inject constructor(
    application: Application,
    protected val repository: ChatRepository,
    protected val memory: LobitoMemoryManager,
    protected val ragEngine: LobitoRAGEngine,
    private val cacheManagerParam: LobitoCacheManager,
    private val injectedAiOperations: LobitoAIOperations
) : AndroidViewModel(application) {

    var sessionId = "session_${System.currentTimeMillis()}"


    // aiOperations inyectado via Hilt — ver AiModule
    private val aiOperations: LobitoAIOperations get() = injectedAiOperations

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions = _sessions.asStateFlow()

    private val _selectedFiles = MutableStateFlow<List<Uri>>(emptyList())
    val selectedFiles = _selectedFiles.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _overlayStatus = MutableStateFlow<String?>(null)
    val overlayStatus = _overlayStatus.asStateFlow()

    protected val userName: String get() = ProfileManager.getUserFirstName(getApplication())
    protected val userBio: String get() = ProfileManager.getUserBio(getApplication())

    private var lastUserMessage: String = ""
    private var lastWasGemini3: Boolean = false
    private var isFirstLoad = true
    private var pendingWebContext: String = ""
    private var streamingJob: Job? = null

    // cacheManager inyectado via constructor

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                cacheManagerParam.evictOld()
                val db = com.lobito.core.database.LobitoDatabase.getDatabase(getApplication())
                val cutoff = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
                db.metricDao().deleteOlderThan(cutoff)
                val integrity = com.lobito.core.utils.LobitoIntegrityChecker.getIntegrityReport(getApplication())
                if (integrity.isRooted) {
                    _overlayStatus.value = "⚠️ Dispositivo rooteado — datos cifrados activos"
                }
            } catch (t: Throwable) {
                // Graceful fallback — no crashear si SQLCipher o DB no disponible
                // (primer arranque, entorno de test, dispositivo sin soporte nativo)
                android.util.Log.w("AIChatViewModel", "Cache init skipped: \${t.message}")
            }
        }
        viewModelScope.launch {
            repository.getAllSessions().collectLatest { list ->
                _sessions.value = list
                if (isFirstLoad && list.isNotEmpty()) {
                    sessionId = list.first().id
                    loadChatHistory()
                    isFirstLoad = false
                }
            }
        }
    }

    fun addSelectedFile(uri: Uri) {
        val current = _selectedFiles.value.toMutableList()
        if (!current.contains(uri)) {
            current.add(uri)
            _selectedFiles.value = current
        }
    }

    fun removeFile(uri: Uri) {
        val current = _selectedFiles.value.toMutableList()
        current.remove(uri)
        _selectedFiles.value = current
    }

    fun saveUserMessageOnly(text: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMessage(sessionId, text, true, null)
            loadChatHistory()
        }
    }

    fun sendMessage(text: String, isGemini3: Boolean = false, isHidden: Boolean = false) {
        if (text.isBlank() && _selectedFiles.value.isEmpty()) return
        if (_isLoading.value) return  // guard: evita llamadas concurrentes
        lastUserMessage = text
        lastWasGemini3 = isGemini3
        _isLoading.value = true
        _overlayStatus.value = "Olfateando la red..."

        viewModelScope.launch(Dispatchers.IO) {
            val currentUris = _selectedFiles.value.toList()
            _selectedFiles.value = emptyList()
            try {
                val fileParts = currentUris.mapNotNull { processUriToPart(it) }

                if (!isHidden) {
                    val allBase64 = fileParts.filter { it.first == "image" }.joinToString(",") { it.second }
                    repository.saveMessage(sessionId, text, true, allBase64)
                    loadChatHistory()
                }

                val masterContext = repository.getMasterContext(sessionId, text)

                ragEngine.extractAndSave(text)
                val memoryContext = ragEngine.buildMemoryContext(text)

                val userContextBlock = buildString {
                    appendLine("[DATOS_DEL_USUARIO_ACTUAL]")
                    appendLine("- Nombre del Usuario: $userName")
                    if (userBio.isNotBlank()) {
                        appendLine("- Perfil/Biografía: $userBio")
                    }
                    appendLine("Trata al usuario de forma personalizada usando su nombre cuando sea natural.")
                }

                val webContextBlock = if (pendingWebContext.isNotBlank()) {
                    val ctx = "[INFORMACIÓN_EXTRAÍDA_DE_LA_WEB_FANTASMA]\n$pendingWebContext\nUsa estos datos frescos para responder la pregunta del usuario con precisión."
                    pendingWebContext = ""
                    ctx
                } else {
                    ""
                }

                val prompt = "${LobitoConfig.SYSTEM_INSTRUCTION}\n\n$userContextBlock\n\n$memoryContext\n\n$webContextBlock\n\n[HISTORIAL]:\n$masterContext\n\n[PREGUNTA]: $text"
                val modelToUse = if (isGemini3) LobitoConfig.MODEL_CHAT else LobitoConfig.MODEL_CHAT

                if (isNetworkAvailable()) {
                    processAiResponseStream(prompt, fileParts, modelToUse)
                } else {
                    _overlayStatus.value = "📴 Sin conexión — IA local activa"
                    processLocalResponse(text, memoryContext)
                }

            } catch (e: Exception) {
                val error = LobitoErrorHandler.handle(e, "sendMessage")
                _isLoading.value = false
                _overlayStatus.value = if (error.isRetryable) error.userMessage else null
            }
        }
    }

    fun retryLastMessage() {
        if (lastUserMessage.isNotBlank()) {
            sendMessage(lastUserMessage, lastWasGemini3)
        }
    }

    fun deleteMessage(msg: ChatMessage) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteMessage(msg.id)
            loadChatHistory()
        }
    }

    fun processScrapedData(data: String) {
        pendingWebContext = data
        if (lastUserMessage.isNotBlank()) {
            sendMessage(lastUserMessage, lastWasGemini3, isHidden = true)
        } else {
            sendMessage("Analiza estos datos web", lastWasGemini3)
        }
    }

    fun switchSession(newId: String) {
        sessionId = newId
        loadChatHistory()
    }

    fun deleteSession(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSession(id)
            if (sessionId == id) {
                withContext(Dispatchers.Main) {
                    createNewSession()
                }
            }
        }
    }

    fun createNewSession() {
        sessionId = "session_${System.currentTimeMillis()}"
        _messages.value = emptyList()
        loadChatHistory()
    }

    protected open suspend fun processAiResponseStream(
        prompt: String,
        parts: List<Pair<String, String>>,
        model: String
    ): Boolean {
        var botMessageId = -1L
        var fullResponse = ""
        return try {
            aiOperations.process(
                userText   = lastUserMessage,
                fullPrompt = prompt,
                fileParts  = parts,
                model      = model,
                isOnline   = isNetworkAvailable()
            ).collect { event ->
                if (event is CoreEvent.Partial) {
                    val chunk = event.chunk
                    if (botMessageId == -1L) {
                        botMessageId = repository.saveMessage(sessionId, chunk, false, null)
                        fullResponse = chunk
                    } else {
                        fullResponse += chunk
                    }
                    repository.updateStreamingText(botMessageId, fullResponse)
                    val tempMsg = ChatMessage(
                        id = botMessageId,
                        sessionId = sessionId,
                        text = fullResponse,
                        isUser = false,
                        timestamp = System.currentTimeMillis()
                    )
                    withContext(Dispatchers.Main) {
                        val current = _messages.value.toMutableList()
                        val idx = current.indexOfFirst { it.id == botMessageId }
                        if (idx >= 0) current[idx] = tempMsg else current.add(tempMsg)
                        _messages.value = current
                    }
                }
            }
            true
        } catch (e: Exception) {
            false
        } finally {
            _isLoading.value = false
            _overlayStatus.value = null
            loadChatHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        streamingJob?.cancel()
    }

    private fun processUriToPart(uri: Uri): Pair<String, String>? {
        val context = getApplication<Application>()
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            Pair("image", Base64.encodeToString(bytes, Base64.NO_WRAP))
        } catch (e: Exception) { null }
    }

    fun loadChatHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = repository.loadMessages(sessionId)
            withContext(Dispatchers.Main) { _messages.value = list }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun processLocalResponse(userText: String, memoryContext: String = ""): Boolean =
        withContext(Dispatchers.IO) {
            val engine = LocalLLMEngine.getInstance(getApplication())
            _overlayStatus.value = "🤖 Cargando modelo local..."

            val initResult = engine.initialize()
            if (initResult == LocalLLMEngine.InitResult.MODEL_NOT_FOUND) {
                val msg = "⚠️ Modelo offline no instalado.\n" +
                        "Abre el Hub → 🤖 IA Local Offline para descargarlo."
                repository.saveMessage(sessionId, msg, false, null)
                _isLoading.value = false
                _overlayStatus.value = null
                loadChatHistory()
                return@withContext false
            }

            if (initResult != LocalLLMEngine.InitResult.SUCCESS) {
                repository.saveMessage(
                    sessionId,
                    "❌ Error al cargar el modelo local. Intenta reiniciar la app.",
                    false, null
                )
                _isLoading.value = false
                _overlayStatus.value = null
                loadChatHistory()
                return@withContext false
            }

            _overlayStatus.value = "🤖 Pensando offline..."

            val recentMessages = repository.loadMessages(sessionId)
                .filter { !it.isHidden }
                .takeLast(6)
                .map { Pair(it.isUser, it.text.take(150)) }

            val directRecall = ragEngine.tryDirectRecall(userText)
            val response = if (directRecall != null) {
                directRecall
            } else {
                engine.generateWithHistory(userText, userName, recentMessages)
            }

            val finalText = if (response.isBlank())
                "No pude generar una respuesta en modo offline. Intenta con una pregunta más simple."
            else response

            repository.saveMessage(sessionId, finalText, false, null)
            _isLoading.value = false
            _overlayStatus.value = null
            loadChatHistory()
            true
        }
}
