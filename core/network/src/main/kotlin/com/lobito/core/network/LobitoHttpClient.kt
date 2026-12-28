package com.lobito.core.network

import android.content.Context
import android.util.Log
import com.lobito.core.utils.LobitoConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object LobitoHttpClient {

    /**
     * Certificate Pinning para generativelanguage.googleapis.com
     * SHA-256 pins de los certificados raíz de Google Trust Services.
     * Actualizar si Google rota certificados (verificar con:
     *   openssl s_client -connect generativelanguage.googleapis.com:443 | openssl x509 -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | base64
     */
    private val certificatePinner = CertificatePinner.Builder()
        .add("generativelanguage.googleapis.com",
            "sha256/ANHTyyylE/AlY6Yh8gdXbovssnaCzAM4vv7gX0mFVrw=",  // Hoja activa — Jun 2025
            "sha256/FEzVOUp4dF3gI0ZVPRJhFbSJVXR+uQmMH65xhs1glH4=", // GTS Root R1 (backup)
            "sha256/hxqRlPTu1bMS/0DITB1SSu0vd4u/8l8TjPgfaAp63Vg="  // GTS CA 1C3 (backup)
        )
        .add("storage.googleapis.com",
            "sha256/FEzVOUp4dF3gI0ZVPRJhFbSJVXR+uQmMH65xhs1glH4="
        )
        .build()

    val client = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)  // Desactivado — evita cascada de requests en 429
        .certificatePinner(certificatePinner)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "LobitoAI-Slim-Security-2026")
                .header("X-Goog-Api-Client", "genai-android-lobito")
                .header("Content-Type", "application/json")
                .header("Connection", "keep-alive")
                .build()
            chain.proceed(request)
        }
        .build()

    suspend fun postAdvanced(
        context: Context,
        jsonBody: String,
        model: String,
        apiKey: String = ""
    ): String = withContext(Dispatchers.IO) {
        // Recuperamos la clave activa usando el método dinámico centralizado
        val activeKey = if (apiKey.isNotEmpty() && apiKey.startsWith("AIzaSy")) {
            apiKey
        } else {
            LobitoConfig.getRuntimeKey(context)
        }
        
        val url = "${LobitoConfig.BASE_URL}models/$model:generateContent?key=$activeKey"
        
        Log.d("LOBITO_REQUEST", "POST -> $url")
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = jsonBody.toRequestBody(mediaType)
        val request = Request.Builder().url(url).post(body).build()

        return@withContext suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(e)
                }
                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val responseBody = res.body?.string() ?: ""
                        if (res.isSuccessful) {
                            if (continuation.isActive) continuation.resume(responseBody)
                        } else {
                            continuation.resumeWithException(Exception("HTTP ${res.code}: $responseBody"))
                        }
                    }
                }
            })
            continuation.invokeOnCancellation { call.cancel() }
        }
    }
}
