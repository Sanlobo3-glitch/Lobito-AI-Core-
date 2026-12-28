package com.lobito.feature.web

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import android.content.ContentValues
import android.os.Environment
import java.io.File
import com.lobito.feature.web.DownloadStatus

private const val DATABASE_VERSION = 6
private const val DATABASE_NAME = "DownloadHistory.db"
private const val TABLE_NAME = "history"
private const val COLUMN_ID = "id"
private const val COLUMN_URL = "url"
private const val COLUMN_TITLE = "title"
private const val COLUMN_STATUS = "status"
private const val COLUMN_SIZE = "size"
private const val COLUMN_TOTAL_SIZE = "totalSize"
private const val COLUMN_TIMESTAMP = "timestamp"
private const val COLUMN_IS_REVIEWED = "isReviewed"

data class DownloadEntry(
    val id: Long,
    val url: String,
    val title: String,
    val status: DownloadStatus,
    val size: Long,
    val totalSize: Long,
    val timestamp: Long,
    val isReviewed: Boolean
) {
    val progress: Int
        get() = if (totalSize > 0) ((size.toDouble() / totalSize.toDouble()) * 100).toInt() else 0
}

object DownloadHistory {

    interface DownloadStatusListener {
        fun onStatusChanged()
    }

    private val listeners = mutableListOf<DownloadStatusListener>()

    fun registerListener(listener: DownloadStatusListener) {
        if (listener !in listeners) {
            listeners.add(listener)
        }
        notifyStatusChange()
    }

    fun unregisterListener(listener: DownloadStatusListener) {
        listeners.remove(listener)
    }

    fun notifyStatusChange() {
        listeners.forEach { it.onStatusChanged() }
    }

    private class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            val createTable = """
                CREATE TABLE $TABLE_NAME (
                    $COLUMN_ID INTEGER PRIMARY KEY,
                    $COLUMN_URL TEXT,
                    $COLUMN_TITLE TEXT,
                    $COLUMN_STATUS TEXT,
                    $COLUMN_SIZE INTEGER DEFAULT 0,
                    $COLUMN_TOTAL_SIZE INTEGER DEFAULT 0,
                    $COLUMN_TIMESTAMP INTEGER,
                    $COLUMN_IS_REVIEWED INTEGER DEFAULT 0
                )
            """.trimIndent()
            db.execSQL(createTable)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 6) {
                db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
                onCreate(db)
            }
        }
    }

    private lateinit var dbHelper: DatabaseHelper

    fun init(context: Context) {
        if (!this::dbHelper.isInitialized) {
            dbHelper = DatabaseHelper(context.applicationContext)
        }
    }

    fun addEntry(context: Context, id: Long, url: String, title: String) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_ID, id)
            put(COLUMN_URL, url)
            put(COLUMN_TITLE, title)
            put(COLUMN_STATUS, DownloadStatus.PENDING.name)
            put(COLUMN_SIZE, 0L)
            put(COLUMN_TOTAL_SIZE, 0L)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis())
            put(COLUMN_IS_REVIEWED, 0)
        }
        db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        notifyStatusChange()
    }

    fun updateEntry(context: Context, downloadId: Long, bytesDownloaded: Long, totalSizeBytes: Long, newStatus: DownloadStatus) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_STATUS, newStatus.name)
            put(COLUMN_SIZE, bytesDownloaded)
            put(COLUMN_TOTAL_SIZE, totalSizeBytes)
            if (newStatus == DownloadStatus.SUCCESSFUL || newStatus == DownloadStatus.FAILED) {
                put(COLUMN_IS_REVIEWED, 0)
            }
        }
        db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(downloadId.toString()))
        notifyStatusChange()
    }

    fun removeEntry(context: Context, downloadId: Long, fileName: String, deleteFile: Boolean = true) {
        val db = dbHelper.writableDatabase
        db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(downloadId.toString()))

        try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
            dm.remove(downloadId)
        } catch (e: Exception) {
            Log.e("DownloadHistory", "Error removed ID: $downloadId")
        }

        if (deleteFile) {
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Lobito/$fileName")
            if (file.exists()) file.delete()
        }
        notifyStatusChange()
    }

    fun clearAll(context: Context) {
        val db = dbHelper.writableDatabase
        db.delete(TABLE_NAME, null, null)
        try {
            val lobitoDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Lobito")
            if (lobitoDir.exists()) lobitoDir.deleteRecursively()
        } catch (e: Exception) {
            Log.e("DownloadHistory", "Error clearing folder")
        }
        notifyStatusChange()
    }

    fun getAll(): List<DownloadEntry> {
        val entries = mutableListOf<DownloadEntry>()
        val db = try { dbHelper.readableDatabase } catch (e: Exception) { return entries }
        val cursor = db.query(TABLE_NAME, null, null, null, null, null, "$COLUMN_TIMESTAMP DESC")

        if (cursor.moveToFirst()) {
            do {
                val entry = DownloadEntry(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                    url = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_URL)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                    status = try { DownloadStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS))) } catch (e: Exception) { DownloadStatus.UNKNOWN },
                    size = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SIZE)),
                    totalSize = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_SIZE)),
                    timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                    isReviewed = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_REVIEWED)) == 1
                )
                entries.add(entry)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return entries
    }

    fun hasActiveDownloadsOrUnreviewed(): Boolean {
        return getAll().any {
            it.status == DownloadStatus.RUNNING ||
            it.status == DownloadStatus.PENDING ||
            it.status == DownloadStatus.PAUSED ||
            (it.status == DownloadStatus.SUCCESSFUL && !it.isReviewed)
        }
    }

    fun markAsReviewed(context: Context) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply { put(COLUMN_IS_REVIEWED, 1) }
        db.update(TABLE_NAME, values, "$COLUMN_IS_REVIEWED = 0", null)
        notifyStatusChange()
    }

    fun getEntryById(context: Context, id: Long): DownloadEntry? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(TABLE_NAME, null, "$COLUMN_ID = ?", arrayOf(id.toString()), null, null, null)
        var entry: DownloadEntry? = null
        if (cursor.moveToFirst()) {
            entry = DownloadEntry(
                id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                url = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_URL)),
                title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                status = try { DownloadStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS))) } catch (e: Exception) { DownloadStatus.UNKNOWN },
                size = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SIZE)),
                totalSize = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_SIZE)),
                timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                isReviewed = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_REVIEWED)) == 1
            )
        }
        cursor.close()
        return entry
    }
}
