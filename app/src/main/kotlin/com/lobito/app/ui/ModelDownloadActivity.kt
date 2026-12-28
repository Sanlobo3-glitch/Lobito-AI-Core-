package com.lobito.app.ui

import android.app.Activity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultLauncher
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.lobito.app.MainActivity
import com.lobito.app.R
import com.lobito.core.ai.ModelDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ModelDownloadActivity : AppCompatActivity() {

    private lateinit var progressBar: ProgressBar
    private lateinit var tvTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvInfo: TextView
    private lateinit var btnAction: Button
    private lateinit var btnSelectFile: Button
    private lateinit var btnOpenKaggle: Button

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
        setContentView(R.layout.activity_model_download)

        progressBar   = findViewById(R.id.progressBarDownload)
        tvTitle       = findViewById(R.id.tvDownloadTitle)
        tvStatus      = findViewById(R.id.tvDownloadStatus)
        tvProgress    = findViewById(R.id.tvDownloadProgress)
        tvInfo        = findViewById(R.id.tvDownloadInfo)
        btnAction     = findViewById(R.id.btnDownloadAction)
        btnSelectFile = findViewById(R.id.btnSelectFile)
        btnOpenKaggle = findViewById(R.id.btnOpenKaggle)

        downloadManager = ModelDownloadManager(this)

        if (downloadManager.modelExists()) {
            goToMain()
            return
        }

        showSetupScreen()

        // Abrir Kaggle en el navegador
        btnOpenKaggle.setOnClickListener {
            val url = "https://www.kaggle.com/models/google/gemma/tfLite/gemma-2b-it-gpu-int4"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // Seleccionar archivo .bin descargado
        btnSelectFile.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            filePickerLauncher.launch(intent)
        }

        // Cancelar / reintentar descarga automática
        btnAction.setOnClickListener {
            if (downloadJob?.isActive == true) {
                downloadJob?.cancel()
                showSetupScreen()
            } else {
                startAutoDownload()
            }
        }
    }

    private fun showSetupScreen() {
        progressBar.visibility   = View.GONE
        tvProgress.visibility    = View.GONE
        btnAction.visibility     = View.GONE

        tvStatus.text = "Modelo de IA Local"
        tvInfo.text =
            "Para usar Lobito sin conexión necesitas el modelo Gemma 2B (~900 MB).\n\n" +
            "Opción 1: Descárgalo desde Kaggle (cuenta gratuita) y selecciónalo.\n" +
            "Opción 2: Descarga automática (puede fallar según la región)."

        btnOpenKaggle.visibility = View.VISIBLE
        btnSelectFile.visibility = View.VISIBLE
    }

    private fun startAutoDownload() {
        btnOpenKaggle.visibility = View.GONE
        btnSelectFile.visibility = View.GONE
        progressBar.visibility   = View.VISIBLE
        tvProgress.visibility    = View.VISIBLE
        btnAction.visibility     = View.VISIBLE
        btnAction.text = "Cancelar"
        tvStatus.text  = "Conectando..."
        tvInfo.visibility = View.GONE

        downloadJob = lifecycleScope.launch {
            downloadManager.download().collect { state ->
                when (state) {
                    is ModelDownloadManager.DownloadState.Downloading -> {
                        progressBar.progress = state.progress
                        tvStatus.text = "Descargando modelo..."
                        tvProgress.text = "%.1f MB / %.1f MB  (%d%%)".format(
                            state.downloadedMB, state.totalMB, state.progress
                        )
                    }
                    is ModelDownloadManager.DownloadState.Verifying -> {
                        progressBar.progress = 99
                        tvStatus.text  = "Verificando archivo..."
                        tvProgress.text = ""
                    }
                    is ModelDownloadManager.DownloadState.Success -> {
                        progressBar.progress = 100
                        tvStatus.text  = "✓ Modelo listo"
                        tvProgress.text = "Iniciando Lobito..."
                        btnAction.visibility = View.GONE
                        delay(1200)
                        goToMain()
                    }
                    is ModelDownloadManager.DownloadState.AlreadyExists -> goToMain()
                    is ModelDownloadManager.DownloadState.Error -> {
                        tvStatus.text   = "Error: ${state.message}"
                        btnAction.text  = "Reintentar"
                        progressBar.progress = 0
                        tvProgress.text = ""
                        // Volver a mostrar opciones manuales
                        btnOpenKaggle.visibility = View.VISIBLE
                        btnSelectFile.visibility = View.VISIBLE
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun importModelFile(uri: Uri) {
        btnOpenKaggle.visibility = View.GONE
        btnSelectFile.visibility = View.GONE
        progressBar.visibility   = View.VISIBLE
        tvProgress.visibility    = View.VISIBLE
        btnAction.visibility     = View.GONE
        tvStatus.text = "Importando modelo..."
        tvInfo.visibility = View.GONE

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
                                        progressBar.progress = pct
                                        tvProgress.text = "%.1f MB  (%d%%)".format(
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
                    tvStatus.text = "Archivo inválido o muy pequeño"
                    showSetupScreen()
                    return@launch
                }

                tempFile.renameTo(destFile)
                progressBar.progress = 100
                tvStatus.text  = "✓ Modelo importado"
                tvProgress.text = "Iniciando Lobito..."
                delay(1000)
                goToMain()

            } catch (e: Exception) {
                tvStatus.text = "Error al importar: ${e.message}"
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
