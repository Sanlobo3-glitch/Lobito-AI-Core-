package com.lobito.feature.web

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.webkit.MimeTypeMap
import android.webkit.WebView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.lobito.core.ui.LobitoOverlayManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WebContextMenuController(
    private val activity: AppCompatActivity,
    private val tabViewModel: TabManagerViewModel,
    private val isIncognito: () -> Boolean
) {
    fun handleContextMenu(v: android.view.View?) {
        val webView = v as? WebView ?: return
        val result  = webView.hitTestResult
        val ua      = webView.settings.userAgentString
        when (result.type) {
            WebView.HitTestResult.IMAGE_TYPE,
            WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE ->
                showImageActionSheet(result.extra ?: return, ua)
            WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                val linkUrl = result.extra ?: return
                val ext = MimeTypeMap.getFileExtensionFromUrl(linkUrl).lowercase()
                val dlExts = listOf("mp3","mp4","wav","ogg","flac","aac","zip","rar","7z",
                    "tar","gz","pdf","apk","exe","dmg","jpg","jpeg","png","gif","webp","svg","bmp")
                if (ext in dlExts || linkUrl.contains("download", ignoreCase = true))
                    showLinkActionSheet(linkUrl, ua)
            }
            else -> {}
        }
    }

    fun showImageActionSheet(imageUrl: String, userAgent: String) {
        val dialog = BottomSheetDialog(activity, R.style.BottomSheetDialogTheme)
        val root   = buildRoot("🖼️ Imagen detectada")
        addOption(root, "⬇️", "Descargar imagen") {
            LobitoOverlayManager.showTimedMessage(activity, "⬇️ Descargando imagen...", 2000)
            activity.lifecycleScope.launch {
                val r = LobitoImageDownloader.downloadImage(activity, imageUrl, userAgent)
                withContext(Dispatchers.Main) {
                    if (r.success) {
                        LobitoOverlayManager.showTimedMessage(activity, "✅ Imagen guardada en Descargas/Lobito", 3000)
                        DownloadHistory.notifyStatusChange()
                    } else DownloadFacade.start(activity, imageUrl, userAgent, "", "image/*")
                }
            }
        }
        addOption(root, "↗️", "Compartir imagen") {
            activity.lifecycleScope.launch {
                val r = LobitoImageDownloader.downloadImage(activity, imageUrl, userAgent)
                withContext(Dispatchers.Main) {
                    if (r.success && r.file != null) {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            activity, "${activity.packageName}.provider", r.file)
                        val mime = MimeTypeMap.getSingleton()
                            .getMimeTypeFromExtension(r.file.extension) ?: "image/*"
                        activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_STREAM, uri); type = mime
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }, "Compartir imagen"))
                    } else activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, imageUrl); type = "text/plain"
                    }, "Compartir enlace"))
                }
            }
        }
        addOption(root, "🔗", "Abrir en nueva pestaña")  { tabViewModel.addNewTab(imageUrl, isIncognito()) }
        addOption(root, "🧠", "Analizar con Lobito IA") {
            activity.startActivity(Intent().setClassName("com.lobito.app",
                "com.lobito.feature.chat.AIChatActivity").apply {
                putExtra("PREFILL_MESSAGE", "Analiza esta imagen: $imageUrl") })
        }
        addOption(root, "📋", "Copiar enlace de imagen") {
            clip().setPrimaryClip(ClipData.newPlainText("URL imagen", imageUrl))
            LobitoOverlayManager.showTimedMessage(activity, "📋 Enlace copiado", 1500)
        }
        dialog.setContentView(root); dialog.show()
    }

    fun showLinkActionSheet(linkUrl: String, userAgent: String) {
        val dialog = BottomSheetDialog(activity, R.style.BottomSheetDialogTheme)
        val root   = buildRoot("📥 ${linkUrl.substringAfterLast("/").substringBefore("?").take(40)}")
        addOption(root, "⬇️", "Descargar archivo")      { DownloadFacade.start(activity, linkUrl, userAgent, "", "") }
        addOption(root, "🔗", "Abrir en nueva pestaña") { tabViewModel.addNewTab(linkUrl, isIncognito()) }
        addOption(root, "↗️", "Compartir enlace") {
            activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, linkUrl); type = "text/plain" }, "Compartir"))
        }
        addOption(root, "📋", "Copiar enlace") {
            clip().setPrimaryClip(ClipData.newPlainText("URL", linkUrl))
            LobitoOverlayManager.showTimedMessage(activity, "📋 Enlace copiado", 1500)
        }
        dialog.setContentView(root); dialog.show()
    }

    private fun buildRoot(header: String) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL; setPadding(0, 24, 0, 40)
        setBackgroundColor(Color.parseColor("#1A1A2E"))
        addView(TextView(activity).apply {
            text = header; textSize = 14f
            setTextColor(Color.parseColor("#A070FF"))
            setPadding(64, 8, 64, 24)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
    }

    private fun addOption(root: LinearLayout, emoji: String, label: String, action: () -> Unit) {
        root.addView(LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(64, 20, 64, 20)
            isClickable = true; isFocusable = true
            background = android.util.TypedValue().also {
                activity.theme.resolveAttribute(android.R.attr.selectableItemBackground, it, true)
            }.resourceId.let { id -> if (id != 0) activity.getDrawable(id) else null }
            addView(TextView(activity).apply {
                text = "$emoji  $label"; textSize = 15f; setTextColor(Color.WHITE) })
            setOnClickListener { action() }
        })
    }

    private fun clip() = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
}
