package com.lobito.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader

object FileUtil {
    private const val THUMBNAIL_DIR = "thumbnails"

    fun extractTextFromUri(context: Context, uri: Uri): String {
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri)

        return try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                if (mimeType == "application/pdf") {
                    // PDFBox removido para liberar 389MB de RAM y espacio.
                    Log.w("LobitoAI", "Intento de lectura de PDF: Módulo optimizado/desactivado.")
                    "Lectura de PDF desactivada temporalmente para optimizar el cerebro local."
                } else {
                    // Mantenemos la capacidad para archivos de texto plano (TXT, LOG, etc.)
                    BufferedReader(InputStreamReader(inputStream)).use { reader ->
                        reader.readLines().joinToString("\n")
                    }
                }
            } ?: "Archivo vacío o inaccesible."
        } catch (e: Exception) {
            Log.e("FileUtil", "Error de Alta Capacidad: ${e.message}")
            "Error al leer el documento: ${e.localizedMessage}"
        }
    }

    fun saveThumbnail(context: Context, bitmap: Bitmap, uniqueName: String): String? {
        val thumbnailDir = File(context.filesDir, THUMBNAIL_DIR)
        if (!thumbnailDir.exists()) thumbnailDir.mkdirs()
        val thumbnailFile = File(thumbnailDir, "$uniqueName.jpg")
        return try {
            FileOutputStream(thumbnailFile).use { 
                bitmap.compress(Bitmap.CompressFormat.JPEG, 70, it) 
            }
            thumbnailFile.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
