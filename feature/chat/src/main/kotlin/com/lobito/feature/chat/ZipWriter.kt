package com.lobito.feature.chat
import android.app.Application
import android.content.ContentValues
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
object ZipWriter {
    fun saveFromResponse(app: Application, resp: String): String? {
        val blocks = Regex("```archivo:([^\\s`]+)\\s*\\n(.*?)```", RegexOption.DOT_MATCHES_ALL).findAll(resp).toList()
        if (blocks.isEmpty()) return null
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z -> blocks.forEach { m ->
            z.putNextEntry(ZipEntry(m.groupValues[1].trim()))
            z.write(m.groupValues[2].toByteArray()); z.closeEntry() } }
        val name = "lobito_" + System.currentTimeMillis() + ".zip"
        val v = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, name); put(MediaStore.Downloads.MIME_TYPE, "application/zip") }
        val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return null
        app.contentResolver.openOutputStream(uri)?.use { it.write(bos.toByteArray()) }
        return name + " (" + blocks.size + " archivos)"
    }
}
