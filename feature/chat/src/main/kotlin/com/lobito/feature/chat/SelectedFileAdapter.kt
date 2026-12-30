@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.lobito.feature.chat

import android.net.Uri
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.lobito.core.ui.R as CoreR
import com.lobito.core.ui.theme.LobitoTheme

class SelectedFileAdapter(
    private var files: MutableList<Uri>,
    private val onRemove: (Uri) -> Unit
) : RecyclerView.Adapter<SelectedFileAdapter.ViewHolder>() {

    class ViewHolder(val compose: ComposeView) : RecyclerView.ViewHolder(compose) {
        var uri by mutableStateOf<Uri?>(null)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val compose = ComposeView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }
        val holder = ViewHolder(compose)
        compose.setContent {
            LobitoTheme {
                val uri = holder.uri ?: return@LobitoTheme
                val ctx = LocalContext.current
                val (isImage, emoji, label) = remember(uri) {
                    var fileName = ""
                    ctx.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (cursor.moveToFirst() && idx >= 0) fileName = cursor.getString(idx) ?: ""
                    }
                    if (fileName.isEmpty()) fileName = uri.lastPathSegment ?: ""
                    val ext = fileName.substringAfterLast(".", "").lowercase()
                    val mime = ctx.contentResolver.getType(uri) ?: ""
                    val img = mime.startsWith("image") || ext in listOf("jpg","jpeg","png","gif","webp","bmp")
                    val par = when {
                        ext == "pdf" || mime.contains("pdf") -> "📄" to "PDF"
                        ext in listOf("doc","docx") || mime.contains("word") -> "📝" to "WORD"
                        ext in listOf("xls","xlsx") || mime.contains("excel") || mime.contains("spreadsheet") -> "📊" to "EXCEL"
                        ext in listOf("ppt","pptx") || mime.contains("powerpoint") || mime.contains("presentation") -> "📊" to "PPT"
                        ext in listOf("txt","csv","log") || mime.startsWith("text") -> "📃" to ext.uppercase().ifEmpty { "TXT" }
                        ext in listOf("mp3","aac","ogg","flac","wav","m4a") || mime.startsWith("audio") -> "🎵" to ext.uppercase().ifEmpty { "AUDIO" }
                        ext in listOf("mp4","mkv","avi","mov","webm") || mime.startsWith("video") -> "🎬" to ext.uppercase().ifEmpty { "VIDEO" }
                        ext in listOf("zip","rar","7z","tar","gz") || mime.contains("zip") || mime.contains("compressed") -> "🗜️" to ext.uppercase().ifEmpty { "ZIP" }
                        ext in listOf("apk") || mime.contains("android") -> "📱" to "APK"
                        ext in listOf("json","xml","html","htm","css","js","kt","py") -> "💻" to ext.uppercase()
                        else -> "📎" to ext.uppercase().ifEmpty { "FILE" }
                    }
                    Triple(img, par.first, par.second)
                }
                Box(Modifier.padding(4.dp)) {
                    if (isImage) {
                        AndroidView(factory = { c -> ImageView(c).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                            update = { Glide.with(it.context).load(uri).centerCrop().placeholder(CoreR.drawable.ic_attach_file).into(it) },
                            modifier = Modifier.size(70.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2A3E)))
                    } else {
                        Column(Modifier.size(70.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2A3E)),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(emoji, fontSize = 26.sp)
                            Text(label, color = Color(0xFFAAAAAA), fontSize = 9.sp)
                        }
                    }
                    Box(Modifier.size(20.dp).align(Alignment.TopEnd).clip(CircleShape)
                        .background(Color(0xFFCC0000)).clickable { onRemove(uri) },
                        contentAlignment = Alignment.Center) {
                        Icon(painterResource(android.R.drawable.ic_menu_close_clear_cancel), null,
                            tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        return holder
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) { holder.uri = files[position] }
    override fun getItemCount() = files.size
    fun updateFiles(newFiles: List<Uri>) { files = newFiles.toMutableList(); notifyDataSetChanged() }
}
