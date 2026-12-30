import os
K_DIR = "feature/clima/src/main/kotlin/com/lobito/feature/clima"

repo_code = """package com.lobito.feature.clima

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ClimaRepository {
    private val client = OkHttpClient()
    private val BASE_URL = "http://localhost:5000/api"

    suspend fun obtenerPrediccion(municipio: String): Map<String, String> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, String>()
        try {
            val request = Request.Builder()
                .url("$BASE_URL/municipio?nombre=$municipio")
                .build()
            
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "{}")
                    result["temp"] = json.optString("temperatura", "N/A")
                    result["riesgo"] = json.optString("nivel_riesgo", "BAJO")
                    result["desc"] = json.optString("estado", "Despejado")
                    result["hum"] = json.optString("humedad", "0%")
                }
            }
        } catch (e: Exception) {
            result["error"] = e.message ?: "Error de conexión"
        }
        result
    }
}
"""
with open(f"{K_DIR}/ClimaRepository.kt", "w") as f: f.write(repo_code)
print("[OK] Repository actualizado con lógica SICP.")
