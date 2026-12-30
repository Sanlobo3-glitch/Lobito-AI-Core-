package com.lobito.feature.chat

import android.app.Application
import android.net.Uri
import android.util.Base64
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lobito.core.ai.CoreEvent
import com.lobito.core.database.*
import com.lobito.core.utils.LobitoConfig
import com.lobito.core.utils.ProfileManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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

    fun saveUserMessageOnly(text: String) { lastUserMessage = text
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
                                var fileParts = currentUris.mapNotNull { processUriToPart(it) }
                if (fileParts.isNotEmpty()) saveAttachments(fileParts)
                else if (Regex("(?i)cancion|canción|audio|mp3|archivo|adjunto|codigo|código|proyecto|documento|imagen|foto|anterior|enviado|transcrib|letra").containsMatchIn(text)) fileParts = loadAttachments()

                if (!isHidden) {
                    val allBase64 = fileParts.filter { it.first.startsWith("image") }.joinToString(",") { it.second }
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

                val prompt = "${LobitoConfig.SYSTEM_INSTRUCTION}\n\n$userContextBlock\n\n$memoryContext\n\n$webContextBlock\n\n[HISTORIAL]:\n$masterContext\n\n[ARCHIVOS]: Si el usuario pide un archivo Excel, CSV o tabla descargable, entrega los datos en un bloque de codigo csv con encabezados; la app lo guarda automaticamente en Descargas. Si pide Word o PDF, entrega el contenido completo en un bloque de codigo con la etiqueta exacta documento, con titulos usando # y ##. Si pide un proyecto o varios archivos de codigo, entrega cada archivo en un bloque con etiqueta archivo:ruta/nombre.ext. Nunca digas que no puedes generar archivos.\n\n[PREGUNTA]: $text"
                val modelToUse = if (isGemini3) LobitoConfig.MODEL_CHAT else LobitoConfig.MODEL_CHAT

                if (isNetworkAvailable()) {
                    withTimeoutOrNull(60000){ processAiResponseStream(prompt, fileParts, modelToUse) } ?: run { _isLoading.value=false; _overlayStatus.value="Sin respuesta de la IA, intenta de nuevo" }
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
        pendingWebContext = data.lines().map{it.trim()}.filter{it.length>3}.distinct().joinToString("\n").take(6000)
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
            ZipWriter.saveFromResponse(getApplication(), fullResponse)?.let { _overlayStatus.value = "ZIP guardado en Descargas: " + it }; DocWriter.saveFromResponse(getApplication(), fullResponse)?.let { _overlayStatus.value = "Guardado en Descargas: " + it }; XlsxWriter.saveFromResponse(getApplication(), fullResponse)?.let { _overlayStatus.value = "Excel guardado en Descargas: " + it }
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

            private fun saveCsvFromResponse(resp: String) {
        try {
            val csv = Regex("```csv\\s*(.*?)```", RegexOption.DOT_MATCHES_ALL).find(resp)?.groupValues?.get(1)?.trim()
                ?: resp.lines().filter { it.trim().startsWith("|") && !it.contains("---") }.takeIf { it.size > 1 }?.joinToString("\n") { l -> l.trim().trim('|').split("|").joinToString(",") { c -> "\"" + c.trim().replace("\"", "\"\"") + "\"" } }
                ?: return
            val ctx = getApplication<Application>()
            val name = "lobito_" + System.currentTimeMillis() + ".csv"
            val values = android.content.ContentValues().apply { put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name); put(android.provider.MediaStore.Downloads.MIME_TYPE, "text/csv") }
            val uri = ctx.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
            _overlayStatus.value = "Archivo guardado en Descargas: " + name
        } catch (e: Exception) {}
    }
    private fun attFile() = java.io.File(getApplication<Application>().filesDir, "att_$sessionId.txt")
    private fun saveAttachments(parts: List<Pair<String,String>>) { try { attFile().writeText(parts.joinToString("\n") { it.first + "\t" + android.util.Base64.encodeToString(it.second.toByteArray(), android.util.Base64.NO_WRAP) }) } catch (e: Exception) {} }
    private fun loadAttachments(): List<Pair<String,String>> = try { attFile().readLines().mapNotNull { val p = it.split("\t", limit = 2); if (p.size == 2) Pair(p[0], String(android.util.Base64.decode(p[1], android.util.Base64.NO_WRAP))) else null } } catch (e: Exception) { emptyList() }
    private fun processUriToPart(uri: Uri): Pair<String, String>? {
        val context = getApplication<Application>()
        return try {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            if (!mime.startsWith("image")) {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
                return Pair(mime, Base64.encodeToString(bytes, Base64.NO_WRAP))
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val scale = minOf(1f, 1024f / maxOf(bmp.width, bmp.height))
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width*scale).toInt(), (bmp.height*scale).toInt(), true) else bmp
            val out = ByteArrayOutputStream(); scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
            Pair("image/jpeg", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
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
            val msg = ragEngine.tryDirectRecall(userText)
                ?: "Sin conexion. Revisa tu internet e intentalo de nuevo."
            repository.saveMessage(sessionId, msg, false, null)
            _isLoading.value = false
            _overlayStatus.value = null
            loadChatHistory()
            true
        }
}
