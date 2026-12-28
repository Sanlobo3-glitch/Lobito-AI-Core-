package com.lobito.app.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.lobito.core.ai.AIModelService
import com.lobito.core.database.LobitoTelemetryManager
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

class VisionRequestBuilder(
    private val context:   Context,
    private val model:     String,
    private val telemetry: LobitoTelemetryManager,
    private val onResult:  (String) -> Unit,
    private val onError:   (String) -> Unit
) {
    companion object { private const val TAG = "VisionRequestBuilder" }

    suspend fun process(query: String, imageUri: Uri?) {
        try {
            val base64   = imageUri?.let { uriToOptimizedBase64(it) }
            val prompt   = getCurrentTimeContext() + query
            val response = if (base64 != null)
                AIModelService(context).generateWithImage(prompt, base64, model)
            else
                AIModelService(context).generate(prompt, model = model)
            val clean = response.replace(Regex("[*#_]"), "")
            telemetry.logBuffered("vision", "image_analysis_success", "model=$model")
            onResult(clean)
        } catch (e: Exception) {
            Log.e(TAG, "Error: ${e.message}", e)
            telemetry.logBuffered("vision", "image_analysis_error", e.message ?: "Unknown")
            onError(e.message ?: "Error desconocido")
        }
    }

    private fun uriToOptimizedBase64(uri: Uri): String? {
        return try {
            val stream   = context.contentResolver.openInputStream(uri)
            val original = BitmapFactory.decodeStream(stream)
            stream?.close()
            val maxWidth = 2048
            val ratio    = maxWidth.toFloat() / original.width
            val scaled   = Bitmap.createScaledBitmap(original, maxWidth, (original.height * ratio).toInt(), true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) { null }
    }

    private fun getCurrentTimeContext(): String {
        val sdf = SimpleDateFormat("EEEE, dd 'de' MMMM 'de' yyyy hh:mm a", Locale("es", "ES"))
        return "[CONTEXTO TEMPORAL]: ${sdf.format(Date())}\n"
    }
}
