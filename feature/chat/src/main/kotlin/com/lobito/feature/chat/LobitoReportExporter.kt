package com.lobito.feature.chat

import android.app.ActivityManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.lobito.core.utils.ProfileManager
import com.lobito.core.database.LobitoTelemetryManager
import com.lobito.core.database.LobitoUsageMonitor
import com.lobito.feature.chat.LobitoProjectIndexer
import java.text.SimpleDateFormat
import java.util.*

object LobitoReportExporter {
    private val techLog = mutableListOf<String>()

    fun recordTechEvent(tag: String, action: String, latency: Long, info: String = "OK") {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val logEntry = "[$time] $tag | $action\n   > Latencia: ${latency}ms | Status: $info"
        if (techLog.size > 100) techLog.removeAt(0)
        techLog.add(logEntry)
    }

    fun generateFullAudit(context: Context): String {
        val userName = ProfileManager.getUserName(context) ?: "[ Sin configurar ]"
        val timeStamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val ramInfo = getRamSensor(context)
        val diskInfo = getDiskSensor()
        val batteryInfo = getBatterySensor(context)

        val telemetry = LobitoTelemetryManager(context)
        val usageMonitor = LobitoUsageMonitor(context)
        val behaviorReport = LobitoTelemetryManager.getDetailedReport(usageMonitor)

        val projectADN = try {
            LobitoProjectIndexer.getFullProjectADN(context)
        } catch (e: Exception) {
            "⚠️ Error cargando ADN: ${e.message}"
        }

        return """
            🐺 --- LOBITO CORTEX: AUDITORÍA DE CONCIENCIA TOTAL ---
            INGENIERO: $userName
            FECHA: $timeStamp

            --- 📟 SENSORES DE HARDWARE ---
            [RAM]: $ramInfo
            [ALMACENAMIENTO]: $diskInfo
            [ENERGÍA]: $batteryInfo

            --- 🧠 COMPORTAMIENTO Y CONTEXTO ---
            $behaviorReport

            --- 🧬 ADN DEL PROYECTO (SOURCE CODE) ---
            $projectADN

            --- 📊 HISTORIAL TÉCNICO ---
            ${if (techLog.isEmpty()) "SIN DATOS RECIENTES" else techLog.reversed().joinToString("\n----------------\n")}

            --- 🏁 FIN DEL REPORTE ---
        """.trimIndent()
    }

    private fun getRamSensor(context: Context): String {
        val mi = ActivityManager.MemoryInfo()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        activityManager.getMemoryInfo(mi)
        val total = mi.totalMem / (1024 * 1024)
        val avail = mi.availMem / (1024 * 1024)
        val used = total - avail
        val percent = (used.toDouble() / total * 100).toInt()
        return "$used MB usados / $total MB totales ($percent%) - Low RAM: ${mi.lowMemory}"
    }

    private fun getDiskSensor(): String {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        val blockSize = stat.blockSizeLong
        val availableBlocks = stat.availableBlocksLong
        val totalBlocks = stat.blockCountLong
        val freeGB = (availableBlocks * blockSize) / (1024 * 1024 * 1024)
        val totalGB = (totalBlocks * blockSize) / (1024 * 1024 * 1024)
        return "$freeGB GB libres de $totalGB GB totales"
    }

    private fun getBatterySensor(context: Context): String {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = context.registerReceiver(null, filter)
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return "$level% | Cargando: $isCharging"
    }

    fun saveReportToPublicDownloads(context: Context): String {
        val fileName = "LOBITO_AUDIT_REALITY_${System.currentTimeMillis()}.txt"
        val reportContent = generateFullAudit(context)
        return try {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Lobito_Reports")
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            uri?.let {
                resolver.openOutputStream(it)?.use { stream ->
                    stream.write(reportContent.toByteArray())
                }
                "✅ AUDITORÍA DE REALIDAD GENERADA"
            } ?: "⚠️ Error de URI"
        } catch (e: Exception) { "⚠️ ${e.message}" }
    }
}
