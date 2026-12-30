package com.lobito.core.ai

import android.content.Context
import com.lobito.core.utils.LobitoConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class LobitoCognitiveEngine(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    private val factory = EventSources.createFactory(client)

    fun processInput(
        prompt: String,
        model: String = LobitoConfig.MODEL_CHAT,
        fileParts: List<Pair<String, String>> = emptyList()
    ): Flow<String> = callbackFlow {

        val apiKey = LobitoConfig.getRuntimeKey(context)
        val url = "${LobitoConfig.BASE_URL}models/$model:streamGenerateContent?alt=sse&key=$apiKey"

        val parts = JSONArray().apply {
            put(JSONObject().apply { put("text", prompt) })
            fileParts.forEach { (mimeType, base64) ->
                put(JSONObject().apply {
                    put("inlineData", JSONObject().apply {
                        put("mimeType", mimeType)
                        put("data", base64)
                    })
                })
            }
        }

        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply { put("parts", parts) }))
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().apply {
                    put("text", LobitoConfig.SYSTEM_INSTRUCTION)
                }))
            })
        }.toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .post(body)
            .header("Accept", "text/event-stream")
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                if (data == "[DONE]") return
                try {
                    val text = JSONObject(data)
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                    trySend(text)
                } catch (_: Exception) { android.util.Log.w("Lobito", "Error no critico") }
            }

            override fun onFailure(
                eventSource: EventSource,
                t: Throwable?,
                response: Response?
            ) {
                val code = response?.code ?: 0
                val msg  = t?.message ?: "Error SSE (HTTP $code)"
                trySend("⚠️ Error de red: $msg")
                close()
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        }

        val source = factory.newEventSource(request, listener)
        awaitClose { source.cancel() }

    }.flowOn(Dispatchers.IO)
}
