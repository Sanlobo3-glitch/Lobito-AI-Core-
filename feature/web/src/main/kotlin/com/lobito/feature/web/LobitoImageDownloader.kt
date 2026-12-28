package com.lobito.feature.web
import android.content.Context
import java.io.File
object LobitoImageDownloader {
    data class DownloadResult(val success: Boolean, val file: File? = null)

    suspend fun downloadImage(context: Context, url: String, userAgent: String = ""): DownloadResult {
        return try {
            DownloadFacade.start(context, url, userAgent)
            DownloadResult(success = true)
        } catch (e: Exception) {
            DownloadResult(success = false)
        }
    }

    fun download(context: Context, url: String, onSuccess: () -> Unit = {}, onError: () -> Unit = {}) {
        try {
            DownloadFacade.start(context, url)
            onSuccess()
        } catch (e: Exception) {
            onError()
        }
    }
}
