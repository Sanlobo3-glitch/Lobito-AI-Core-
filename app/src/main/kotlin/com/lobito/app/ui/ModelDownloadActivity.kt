package com.lobito.app.ui

import android.app.Activity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultLauncher
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.lobito.app.MainActivity
import com.lobito.core.ai.ModelDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ModelDownloadActivity : AppCompatActivity() {

    private var status by mutableStateOf("")
    private var info by mutableStateOf("")
    private var progressText by mutableStateOf("")
    private var progressPct by mutableIntStateOf(0)
    private var showProgress by mutableStateOf(false)
    private var showProgressText by mutableStateOf(false)
    private var showInfo by mutableStateOf(true)
    private var showKaggle by mutableStateOf(true)
    private var showSelect by mutableStateOf(true)
    private var showAction by mutableStateOf(false)
    private var actionText by mutableStateOf("Descarga automática")
    private var onOpenKaggle: () -> Unit = {}
    private var onSelectFile: () -> Unit = {}
    private var onAction: () -> Unit = {}

    private lateinit var downloadManager: ModelDownloadManager
    private var downloadJob: Job? = null

    companion object {
    }


    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            importModelFile(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        downloadManager = ModelDownloadManager(this)

        if (downloadManager.modelExists()) {
            goToMain()
            return
        }

        showSetupScreen()

        setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0D1117))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🐺", fontSize = 72.sp)
                Spacer(Modifier.height(16.dp))
                Text("Lobito AI", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                if (showInfo) {
                    Text(info, color = Color(0xFF8B949E), fontSize = 13.sp,
                        textAlign = TextAlign.Center, lineHeight = 17.sp)
                    Spacer(Modifier.height(24.dp))
                }
                if (showProgress) {
                    LinearProgressIndicator(
                        progress = { progressPct / 100f },
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                        color = Color(0xFF2EA043),
                        trackColor = Color(0xFF21262D)
                    )
                    Spacer(Modifier.height(12.dp))
                }
                Text(status, color = Color(0xFFC9D1D9), fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                if (showProgressText) {
                    Text(progressText, color = Color(0xFF8B949E), fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace)
                }
                Spacer(Modifier.height(28.dp))
                if (showKaggle) {
                    Button(onClick = { onOpenKaggle() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EA043))) {
                        Text("📥  Descargar desde Kaggle", color = Color.White, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (showSelect) {
                    Button(onClick = { onSelectFile() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F6FEB))) {
                        Text("📂  Seleccionar archivo .bin", color = Color.White, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (showAction) {
                    Button(onClick = { onAction() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF21262D))) {
                        Text(actionText, color = Color(0xFF8B949E), fontSize = 13.sp)
                    }
                }
            }
        }

        // Abrir Kaggle en el navegador
        onOpenKaggle = {
            val url = "https://www.kaggle.com/models/google/gemma/tfLite/gemma-2b-it-gpu-int4"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // Seleccionar archivo .bin descargado
        onSelectFile = {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            filePickerLauncher.launch(intent)
        }

        // Cancelar / reintentar descarga automática
        onAction = {
            if (downloadJob?.isActive == true) {
                downloadJob?.cancel()
                showSetupScreen()
            } else {
                startAutoDownload()
            }
        }
    }

    private fun showSetupScreen() {
        showProgress = false
        showProgressText = false
        showAction = false

        showInfo = true
        status = "Modelo de IA Local"
        info =
            "Para usar Lobito sin conexión necesitas el modelo Gemma 2B (~900 MB).\n\n" +
            "Opción 1: Descárgalo desde Kaggle (cuenta gratuita) y selecciónalo.\n" +
            "Opción 2: Descarga automática (puede fallar según la región)."

        showKaggle = true
        showSelect = true
    }

    private fun startAutoDownload() {
        showKaggle = false
        showSelect = false
        showProgress = true
        showProgressText = true
        showAction = true
        actionText = "Cancelar"
        status  = "Conectando..."
        showInfo = false

        downloadJob = lifecycleScope.launch {
            downloadManager.download().collect { state ->
                when (state) {
                    is ModelDownloadManager.DownloadState.Downloading -> {
                        progressPct = state.progress
                        status = "Descargando modelo..."
                        progressText = "%.1f MB / %.1f MB  (%d%%)".format(
                            state.downloadedMB, state.totalMB, state.progress
                        )
                    }
                    is ModelDownloadManager.DownloadState.Verifying -> {
                        progressPct = 99
                        status  = "Verificando archivo..."
                        progressText = ""
                    }
                    is ModelDownloadManager.DownloadState.Success -> {
                        progressPct = 100
                        status  = "✓ Modelo listo"
                        progressText = "Iniciando Lobito..."
                        showAction = false
                        delay(1200)
                        goToMain()
                    }
                    is ModelDownloadManager.DownloadState.AlreadyExists -> goToMain()
                    is ModelDownloadManager.DownloadState.Error -> {
                        status   = "Error: ${state.message}"
                        actionText  = "Reintentar"
                        progressPct = 0
                        progressText = ""
                        // Volver a mostrar opciones manuales
                        showKaggle = true
                        showSelect = true
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun importModelFile(uri: Uri) {
        showKaggle = false
        showSelect = false
        showProgress = true
        showProgressText = true
        showAction = false
        status = "Importando modelo..."
        showInfo = false

        lifecycleScope.launch {
            try {
                val modelDir = File(filesDir, "models").also { if (!it.exists()) it.mkdirs() }
                val destFile = File(modelDir, ModelDownloadManager.MODEL_FILENAME)
                val tempFile = File(modelDir, "${ModelDownloadManager.MODEL_FILENAME}.tmp")

                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        // Obtener tamaño total
                        val totalSize = getFileSize(uri)
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(8192)
                            var copied = 0L
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                copied += read
                                if (totalSize > 0) {
                                    val pct = ((copied.toFloat() / totalSize) * 100).toInt()
                                    withContext(Dispatchers.Main) {
                                        progressPct = pct
                                        progressText = "%.1f MB  (%d%%)".format(
                                            copied / 1_048_576f, pct
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Verificar tamaño mínimo (~800MB)
                if (tempFile.length() < 100_000_000L) {
                    tempFile.delete()
                    status = "Archivo inválido o muy pequeño"
                    showSetupScreen()
                    return@launch
                }

                tempFile.renameTo(destFile)
                progressPct = 100
                status  = "✓ Modelo importado"
                progressText = "Iniciando Lobito..."
                delay(1000)
                goToMain()

            } catch (e: Exception) {
                status = "Error al importar: ${e.message}"
                showSetupScreen()
            }
        }
    }

    private fun getFileSize(uri: Uri): Long {
        return try {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                cursor.moveToFirst()
                if (idx >= 0) cursor.getLong(idx) else -1L
            } ?: -1L
        } catch (e: Exception) { -1L }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        downloadJob?.cancel()
    }
}
