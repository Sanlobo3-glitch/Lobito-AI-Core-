package com.lobito.feature.web
import android.content.Context
import java.io.File
object FileRepository {
    fun getCacheDir(context: Context): File = context.cacheDir
    fun getDownloadsDir(context: Context): File =
        android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
    fun saveToCache(context: Context, name: String, data: ByteArray): File {
        val f = File(context.cacheDir, name)
        f.writeBytes(data)
        return f
    }
    fun add(downloadId: Long, filename: String) {}
}
