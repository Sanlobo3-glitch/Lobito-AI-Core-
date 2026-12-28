import os
K_DIR = "feature/clima/src/main/kotlin/com/lobito/feature/clima"

# Aseguramos que la carpeta exista antes de escribir
if not os.path.exists(K_DIR):
    os.makedirs(K_DIR)

repo_final = """package com.lobito.feature.clima

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ClimaRepository {
    private val client = OkHttpClient()
    private val BASE_URL = "http://127.0.0.1:5000/api"

    suspend fun obtenerPrediccion(municipio: String): Map<String, String> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, String>()
        try {
            val request = Request.Builder()
                .url("$BASE_URL/municipio?nombre=$municipio")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    val json = JSONObject(body ?: "{}")
                    result["temp"] = json.optString("temperatura", "N/A")
                    result["riesgo"] = json.optString("nivel_riesgo", "BAJO")
                    result["desc"] = json.optString("estado", "Despejado")
                    result["hum"] = json.optString("humedad", "0%")
                }
            }
        } catch (e: Exception) {
            result["error"] = e.message ?: "Error"
            println("Error SICP: ${e.message}")
        }
        result
    }
}
"""
with open(f"{K_DIR}/ClimaRepository.kt", "w") as f: 
    f.write(repo_final)
print("[OK] Puente de red actualizado en LobitoAIcore")
