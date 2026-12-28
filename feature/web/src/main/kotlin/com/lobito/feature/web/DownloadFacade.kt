package com.lobito.feature.web

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

data class DownloadItem(
    val url: String,
    val title: String,
    val mimeType: String? = null,
    val size: Long = 0L
)

object DownloadFacade {
    private val downloads = mutableListOf<DownloadItem>()
    fun add(item: DownloadItem) { downloads.add(0, item) }
    fun getAll(): List<DownloadItem> = downloads.toList()
    fun start(context: Context, url: String, userAgent: String = "",
              contentDisposition: String = "", mimeType: String = "",
              contentLength: Long = 0L) {
        try {
            val fn = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fn)
                setDescription("Lobito AI")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fn)
                if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            add(DownloadItem(url, fn, mimeType, contentLength))
        } catch (e: Exception) { android.util.Log.e("DownloadFacade", e.message ?: "") }
    }
}
