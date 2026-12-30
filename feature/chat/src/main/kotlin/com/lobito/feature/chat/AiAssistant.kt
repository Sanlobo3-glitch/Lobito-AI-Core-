package com.lobito.feature.chat

import android.content.Context
import android.util.Base64
import com.lobito.core.network.LobitoHttpClient
import com.lobito.core.utils.LobitoConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONArray
import org.json.JSONObject
import com.lobito.core.utils.LobitoErrorHandler

object AiAssistant {
    suspend fun askGeminiStream(
        context: Context,
        prompt: String,
        modelName: String = LobitoConfig.MODEL_CHAT
    ): Flow<String> = flow {
        try {
            val cleanPrompt = if (prompt.length > 3500) prompt.take(3500) else prompt
            val body = buildBody(cleanPrompt, 0.7)
            val response = LobitoHttpClient.postAdvanced(context, body, modelName)
            if (response.contains("\"code\": 429") || response.contains("Too Many Requests")) {
                emit("⏳ Cuota excedida. Richard, espera 60 segundos.")
                return@flow
            }
            emit(extractText(response))
        } catch (e: Exception) {
            val error = LobitoErrorHandler.handle(e, "askGeminiStream")
            emit(error.userMessage)
        }
    }

    suspend fun askCaseAnalysis(
        context: Context,
        prompt: String,
        modelName: String = LobitoConfig.MODEL_CHAT
    ): String {
        return try {
            delay(1000)
            val body = buildBody(prompt, 0.3)
            val response = LobitoHttpClient.postAdvanced(context, body, modelName)
            extractText(response)
        } catch (e: Exception) {
            "ERROR_ANALYSIS: ${e.message}"
        }
    }

    suspend fun askGeminiMultimodal(
        context: Context,
        prompt: String,
        parts: List<Pair<String, String>>,
        modelName: String = LobitoConfig.MODEL_CHAT
    ): Flow<String> = flow {
        try {
            val body = buildMultimodalBody(prompt, parts)
            val response = LobitoHttpClient.postAdvanced(context, body, modelName)
            if (response.contains("\"code\": 429")) {
                emit("⏳ Archivo demasiado pesado o cuota saturada.")
                return@flow
            }
            emit(extractText(response))
        } catch (e: Exception) {
            val error = LobitoErrorHandler.handle(e, "askGeminiMultimodal")
            emit(error.userMessage)
        }
    }

    private fun buildBody(prompt: String, temp: Double): String {
        val partsArr = JSONArray().apply {
            put(JSONObject().apply { put("text", prompt) })
        }
        return JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", partsArr)
                })
            })
            put("generationConfig", getGenerationConfig(temp))
        }.toString()
    }

    private fun buildMultimodalBody(prompt: String, parts: List<Pair<String, String>>): String {
        val partsArr = JSONArray()
        partsArr.put(JSONObject().apply { put("text", prompt) })
        parts.forEach { (type, data) ->
            val mimeType = when {
                type.contains("image") -> "image/jpeg"
                type.contains("pdf") -> "application/pdf"
                else -> "text/plain"
            }
            val base64Data = if (data.contains(",")) data.substringAfter(",") else data
            partsArr.put(JSONObject().apply {
                put("inline_data", JSONObject().apply {
                    put("mime_type", mimeType)
                    put("data", base64Data.filter { !it.isWhitespace() })
                })
            })
        }
        return JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", partsArr)
                })
            })
            put("generationConfig", getGenerationConfig(0.7))
        }.toString()
    }

    private fun extractText(response: String): String {
        return try {
            val json = JSONObject(response)
            if (json.has("error")) {
                val error = json.getJSONObject("error")
                return "❌ Error API: ${error.optString("message")}"
            }
            val candidates = json.optJSONArray("candidates")
            val candidate = candidates?.optJSONObject(0)
            val content = candidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            parts?.optJSONObject(0)?.optString("text") ?: "⚠️ Respuesta vacía."
        } catch (e: Exception) {
            "❌ Error parseo: ${e.message}"
        }
    }

    private fun getGenerationConfig(temp: Double): JSONObject {
        return JSONObject().apply {
            put("temperature", temp)
            put("maxOutputTokens", 8192)
        }
    }
}
