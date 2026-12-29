package com.lobito.feature.chat
import com.lobito.core.ui.R as CoreR

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class SelectedFileAdapter(
    private var files: MutableList<Uri>,
    private val onRemove: (Uri) -> Unit
) : RecyclerView.Adapter<SelectedFileAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgSelected: ImageView     = view.findViewById(R.id.img_selected)
        val containerDoc: LinearLayout = view.findViewById(R.id.container_doc_preview)
        val txtDocEmoji: TextView      = view.findViewById(R.id.txt_doc_emoji)
        val txtDocExt: TextView        = view.findViewById(R.id.txt_doc_ext)
        val btnRemove: ImageButton     = view.findViewById(R.id.btn_remove_file)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_selected_file, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val uri  = files[position]
        val ctx  = holder.itemView.context

        // Obtener nombre real y extensión
        var fileName = ""
        ctx.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && idx >= 0) fileName = cursor.getString(idx) ?: ""
        }
        if (fileName.isEmpty()) fileName = uri.lastPathSegment ?: ""
        val ext  = fileName.substringAfterLast(".", "").lowercase()
        val mime = ctx.contentResolver.getType(uri) ?: ""

        val isImage = mime.startsWith("image") || ext in listOf("jpg","jpeg","png","gif","webp","bmp")

        if (isImage) {
            holder.imgSelected.visibility  = View.VISIBLE
            holder.containerDoc.visibility = View.GONE
            Glide.with(ctx).load(uri).centerCrop()
                .placeholder(CoreR.drawable.ic_attach_file).into(holder.imgSelected)
        } else {
            holder.imgSelected.visibility  = View.GONE
            holder.containerDoc.visibility = View.VISIBLE

            val (emoji, label) = when {
                ext == "pdf" || mime.contains("pdf")                          -> "📄" to "PDF"
                ext in listOf("doc","docx") || mime.contains("word")          -> "📝" to "WORD"
                ext in listOf("xls","xlsx") || mime.contains("excel") ||
                    mime.contains("spreadsheet")                               -> "📊" to "EXCEL"
                ext in listOf("ppt","pptx") || mime.contains("powerpoint") ||
                    mime.contains("presentation")                              -> "📊" to "PPT"
                ext in listOf("txt","csv","log") || mime.startsWith("text")   -> "📃" to ext.uppercase().ifEmpty { "TXT" }
                ext in listOf("mp3","aac","ogg","flac","wav","m4a") ||
                    mime.startsWith("audio")                                   -> "🎵" to ext.uppercase().ifEmpty { "AUDIO" }
                ext in listOf("mp4","mkv","avi","mov","webm") ||
                    mime.startsWith("video")                                   -> "🎬" to ext.uppercase().ifEmpty { "VIDEO" }
                ext in listOf("zip","rar","7z","tar","gz") ||
                    mime.contains("zip") || mime.contains("compressed")        -> "🗜️" to ext.uppercase().ifEmpty { "ZIP" }
                ext in listOf("apk") || mime.contains("android")              -> "📱" to "APK"
                ext in listOf("json","xml","html","htm","css","js","kt","py") -> "💻" to ext.uppercase()
                else -> "📎" to ext.uppercase().ifEmpty { "FILE" }
            }
            holder.txtDocEmoji.text = emoji
            holder.txtDocExt.text   = label
        }

        holder.btnRemove.setOnClickListener { onRemove(uri) }
    }

    override fun getItemCount() = files.size

    fun updateFiles(newFiles: List<Uri>) {
        files = newFiles.toMutableList()
        notifyDataSetChanged()
    }
}
