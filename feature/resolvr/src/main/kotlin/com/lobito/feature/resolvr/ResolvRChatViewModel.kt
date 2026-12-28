package com.lobito.feature.resolvr

import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lobito.core.database.CaseDao
import com.lobito.core.database.CaseEntity
import com.lobito.core.utils.ProfileManager
import com.lobito.core.ai.AIModelService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LocalChatMessage(
    val text: String,
    val isUser: Boolean
)

@HiltViewModel
class ResolvRChatViewModel @Inject constructor(
    application: Application,
    private val caseDao: CaseDao,
    private val modelService: AIModelService
) : AndroidViewModel(application) {
    private var activeJob: Job? = null

    private val _messages = MutableStateFlow<List<LocalChatMessage>>(emptyList())
    val messages: StateFlow<List<LocalChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        val userName = ProfileManager.getUserFirstName(application)
        _messages.value = listOf(
            LocalChatMessage(
                text = "Sistema Operador ResolvR Activo. Hola $userName, describe detalladamente el conflicto económico, legal o contractual que deseas auditar para estructurar tu plan de acción.",
                isUser = false
            )
        )
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        val context = getApplication<Application>()
        val userFirstName = ProfileManager.getUserFirstName(context)
        val userFullName = ProfileManager.getUserName(context).ifBlank { userFirstName }

        // Snapshot inmutable del estado actual
        val currentList = _messages.value.toMutableList()
        currentList.add(LocalChatMessage(userText, true))
        _messages.value = currentList.toList()
        _isLoading.value = true

        activeJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val contextHistory = currentList.takeLast(5)
                    .joinToString("\n") {
                        if (it.isUser) "$userFirstName: ${it.text}"
                        else "Consultor IA: ${it.text}"
                    }

                val systemPrompt = """
[ROL DEL SISTEMA: Actúas como un Investigador de Riesgos y Consultor Experto de Lobito AI.]

CONTEXTO:
$contextHistory

Analiza el caso del usuario y responde profesionalmente.
Si tienes suficiente información agrega:
||JSON||{"title":"Caso","diagnosis":"Diagnóstico","recommendation":"Pasos","riskLevel":"ALTO"}||JSON||
                """.trimIndent()

                val aiResponse = modelService.generate(systemPrompt)
                val updatedList = _messages.value.toMutableList()

                if (aiResponse.contains("||JSON||")) {
                    val rawJson = aiResponse.substringAfter("||JSON||").substringBefore("||JSON||")
                    val cleanTextResponse = aiResponse.substringBefore("||JSON||")

                    val title = rawJson.substringAfter("\"title\":\"").substringBefore("\"")
                    val diagnosis = rawJson.substringAfter("\"diagnosis\":\"").substringBefore("\"")
                    val recommendation = rawJson.substringAfter("\"recommendation\":\"").substringBefore("\"")
                    val riskLevel = rawJson.substringAfter("\"riskLevel\":\"").substringBefore("\"")
                    val sessionKey = "SESSION_${userFirstName.uppercase().trim()}"

                    caseDao.insertCase(
                        CaseEntity(
                            sessionId = sessionKey,
                            title = title.ifBlank { userText.take(30) },
                            diagnosis = diagnosis,
                            recommendation = recommendation,
                            riskLevel = riskLevel
                        )
                    )
                    updatedList.add(LocalChatMessage(cleanTextResponse, false))
                } else {
                    updatedList.add(LocalChatMessage(aiResponse, false))
                }

                withContext(Dispatchers.Main) {
                    _messages.value = updatedList.toList()
                }

            } catch (e: Exception) {
                val errorMsg = if (!isNetworkAvailable(context))
                    "📴 Sin conexión. Respuesta generada por IA local."
                else "❌ Error: ${e.localizedMessage}"

                withContext(Dispatchers.Main) {
                    val updatedList = _messages.value.toMutableList()
                    updatedList.add(LocalChatMessage(errorMsg, false))
                    _messages.value = updatedList.toList()
                }
            } finally {
                withContext(Dispatchers.Main) {
                    _isLoading.value = false
                }
            }
        }
    }

    private fun isNetworkAvailable(context: android.content.Context): Boolean {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
                as android.net.ConnectivityManager
        val cap = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
    }
}
