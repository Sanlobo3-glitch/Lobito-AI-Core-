package com.lobito.core.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * ModelDownloadManager — Descarga Gemma 2B INT4 con soporte de reanudación
 * Módulo: core/ai
 * Guarda en filesDir/models/ — misma ruta que LocalLLMEngine
 */
class ModelDownloadManager(private val context: Context) {

    companion object {
        private const val TAG = "ModelDownloadManager"
        private const val BUFFER_SIZE = 8192
        private const val CONNECT_TIMEOUT = 15_000
        private const val READ_TIMEOUT = 60_000
        const val MODEL_FILENAME = "gemma2b-it-int4.bin"

        // URL oficial de MediaPipe / Google Storage
        const val MODEL_URL =
            "https://storage.googleapis.com/mediapipe-models/llm_inference/" +
            "gemma-2b-it-gpu-int4/float32/1/gemma-2b-it-gpu-int4.bin"

        // Tamaño mínimo esperado ~900 MB para validar que no está corrupto
        private const val MIN_VALID_SIZE = 800_000_000L

        // SHA256 oficial del modelo — actualizar si cambia la versión
        const val MODEL_SHA256 = "ef44d548e44a2a6f313c3f3e94a48e1de786871ad95f4cd81bfb35372032cdbd" // SHA256 verificado via HuggingFace mirror — confirmar contra Google Storage oficial
    }

    sealed class DownloadState {
        object Idle : DownloadState()
        data class Downloading(
            val progress: Int,
            val downloadedMB: Float,
            val totalMB: Float
        ) : DownloadState()
        object Verifying : DownloadState()
        object Success : DownloadState()
        data class Error(val message: String) : DownloadState()
        object AlreadyExists : DownloadState()
    }

    private fun getModelDir(): File {
        val dir = File(context.filesDir, "models")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getModelFile(): File = File(getModelDir(), MODEL_FILENAME)

    private fun getTempFile(): File = File(getModelDir(), "$MODEL_FILENAME.tmp")

    /** Retorna true si el modelo existe y tiene tamaño válido */
    fun modelExists(): Boolean {
        val f = getModelFile()
        return f.exists() && f.length() > MIN_VALID_SIZE
    }

    /** Elimina modelo y archivo temporal (para resetear) */
    fun deleteModel() {
        getModelFile().delete()
        getTempFile().delete()
        Log.i(TAG, "Modelo eliminado")
    }

    /** Calcula el SHA256 hex de un archivo */
    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(BUFFER_SIZE)
            var read: Int
            while (stream.read(buffer).also { read = it } != -1)
                digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Descarga el modelo emitiendo estados de progreso.
     * Reanuda automáticamente si existe un .tmp parcial.
     * Colectar este Flow desde un lifecycleScope o viewModelScope.
     */
    fun download(): Flow<DownloadState> = flow {

        val modelFile = getModelFile()
        val tempFile  = getTempFile()

        // Ya existe y es válido → nada que hacer
        if (modelExists()) {
            emit(DownloadState.AlreadyExists)
            return@flow
        }

        // Reanudación: si hay .tmp parcial usamos Range header
        val resumeFrom = if (tempFile.exists() && tempFile.length() > 0)
            tempFile.length() else 0L

        if (resumeFrom > 0) {
            Log.i(TAG, "Reanudando desde ${resumeFrom / 1_048_576} MB")
        }

        emit(DownloadState.Downloading(0, resumeFrom / 1_048_576f, 0f))

        try {
            val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT
                readTimeout    = READ_TIMEOUT
                setRequestProperty("User-Agent", "LobitoAI/2.0")
                if (resumeFrom > 0) setRequestProperty("Range", "bytes=$resumeFrom-")
                connect()
            }

            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                emit(DownloadState.Error("Servidor respondió HTTP $code"))
                connection.disconnect()
                return@flow
            }

            // Tamaño total real (ya descargado + pendiente)
            val contentLength = connection.contentLengthLong
            val totalBytes    = if (resumeFrom > 0) contentLength + resumeFrom else contentLength

            val inputStream  = connection.inputStream
            val outputStream = FileOutputStream(tempFile, resumeFrom > 0)
            val buffer       = ByteArray(BUFFER_SIZE)
            var downloaded   = resumeFrom
            var bytesRead: Int

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                downloaded += bytesRead

                if (totalBytes > 0) {
                    val pct = ((downloaded.toFloat() / totalBytes) * 100).toInt().coerceIn(0, 99)
                    emit(DownloadState.Downloading(
                        progress     = pct,
                        downloadedMB = downloaded / 1_048_576f,
                        totalMB      = totalBytes / 1_048_576f
                    ))
                }
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()
            connection.disconnect()

            // Verificación de tamaño
            emit(DownloadState.Verifying)
            if (tempFile.length() < MIN_VALID_SIZE) {
                emit(DownloadState.Error("Archivo incompleto: \${tempFile.length() / 1_048_576} MB"))
                return@flow
            }

            // Verificación SHA256
            if (MODEL_SHA256.isNotBlank() && !MODEL_SHA256.startsWith("TODO")) {
                Log.i(TAG, "Verificando SHA256...")
                val actualHash = sha256(tempFile)
                if (actualHash != MODEL_SHA256) {
                    tempFile.delete()
                    emit(DownloadState.Error("SHA256 inválido. Esperado: $MODEL_SHA256 | Obtenido: $actualHash"))
                    return@flow
                }
                Log.i(TAG, "SHA256 verificado ✅")
            } else {
                Log.w(TAG, "SHA256 no configurado — solo verificación de tamaño activa")
            }

            // Mover .tmp → archivo final
            if (tempFile.renameTo(modelFile)) {
                Log.i(TAG, "Modelo guardado en: ${modelFile.absolutePath}")
                emit(DownloadState.Success)
            } else {
                emit(DownloadState.Error("No se pudo renombrar el archivo temporal"))
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error durante la descarga: ${e.message}", e)
            emit(DownloadState.Error(e.message ?: "Error desconocido"))
        }

    }.flowOn(Dispatchers.IO)
}
