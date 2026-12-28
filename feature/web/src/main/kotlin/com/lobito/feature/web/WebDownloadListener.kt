package com.lobito.feature.web

import android.content.Context
import android.net.Uri
import android.webkit.DownloadListener
import android.webkit.MimeTypeMap
import androidx.core.content.getSystemService
import com.lobito.feature.web.FileRepository

class WebDownloadListener(
    private val context: Context,
    private val fileRepository: FileRepository
) : DownloadListener {

    private val downloadManager = context.getSystemService<android.app.DownloadManager>()

    override fun onDownloadStart(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
        contentLength: Long
    ) {
        val request = android.app.DownloadManager.Request(Uri.parse(url))
            .setTitle(getFileName(url, contentDisposition, mimeType))
            .setDescription("Descargando archivo...")
            .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setMimeType(mimeType)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            
        // Si el archivo es APK, debemos forzar el tipo MIME correcto si es genérico,
        // ya que algunos servidores lo envían como 'application/octet-stream' (binario).
        if (mimeType.contains("application/octet-stream") || mimeType.contains("application/vnd.android.package-archive")) {
            val extension = MimeTypeMap.getFileExtensionFromUrl(url)
            if (extension.equals("apk", ignoreCase = true)) {
                 request.setMimeType("application/vnd.android.package-archive")
            } else {
                 // Intentar inferir un tipo MIME más específico si es posible
                 val inferredMimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                 if (inferredMimeType != null) {
                     request.setMimeType(inferredMimeType)
                 }
            }
        }

        // Obtener el nombre de archivo final e intentar añadir la extensión correcta
        val suggestedFileName = getFileName(url, contentDisposition, mimeType)
        request.setDestinationInExternalPublicDir(
            android.os.Environment.DIRECTORY_DOWNLOADS,
            suggestedFileName
        )

        val downloadId = downloadManager?.enqueue(request)

        if (downloadId != null) {
            fileRepository.add(downloadId, suggestedFileName)
        }
    }

    private fun getFileName(url: String, contentDisposition: String, mimeType: String): String {
        var filename = ""
        
        // 1. Intentar obtener el nombre del Content-Disposition (el método más confiable)
        val dispositionRegex = "filename\\*=utf-8''([^;]+)|filename=\"([^\"]+)\"".toRegex(RegexOption.IGNORE_CASE)
        val match = dispositionRegex.find(contentDisposition)
        if (match != null) {
            filename = match.groupValues.get(1).takeIf { it.isNotEmpty() } ?: match.groupValues.get(2)
            // Decodificar si es UTF-8
            filename = Uri.decode(filename)
        }

        // 2. Si no se encontró en Content-Disposition, usar la URL
        if (filename.isEmpty()) {
            filename = url.substringAfterLast('/')
        }
        
        // 3. Si el nombre aún no tiene extensión, intentar añadirla basándose en el tipo MIME
        if (!filename.contains(".") && mimeType.isNotEmpty()) {
            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            if (extension != null && extension.isNotEmpty()) {
                filename += ".$extension"
            }
        }
        
        // Corregir la extensión si es APK y se envió como algo genérico
        if (mimeType.contains("application/vnd.android.package-archive") || (mimeType.contains("application/octet-stream") && filename.endsWith(".bin", ignoreCase = true))) {
             // Si termina en .bin y es una descarga binaria genérica, intentar cambiar la extensión si la URL sugiere un APK
             val urlExtension = MimeTypeMap.getFileExtensionFromUrl(url)
             if (urlExtension.equals("apk", ignoreCase = true)) {
                 filename = filename.substringBeforeLast(".") + ".apk"
             }
        }

        // Nombre predeterminado si falla todo
        return filename.takeIf { it.isNotEmpty() } ?: "downloaded_file"
    }
}
