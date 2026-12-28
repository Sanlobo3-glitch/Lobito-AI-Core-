package com.lobito.feature.web

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lobito.feature.web.R
import com.lobito.feature.web.WebEntry
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

class WebEntryAdapter(
    private var entries: List<WebEntry>,
    private val onItemClicked: (String) -> Unit,
    private val onOptionsClicked: (WebEntry) -> Unit
) : RecyclerView.Adapter<WebEntryAdapter.WebEntryViewHolder>() {

    class WebEntryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleTextView: TextView = itemView.findViewById(R.id.text_view_title)
        val urlTextView: TextView = itemView.findViewById(R.id.text_view_url)
        val faviconImageView: ImageView = itemView.findViewById(R.id.image_view_favicon)
        val optionsIcon: ImageView = itemView.findViewById(R.id.icon_options)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WebEntryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_bookmark, parent, false)
        return WebEntryViewHolder(view)
    }

    override fun onBindViewHolder(holder: WebEntryViewHolder, position: Int) {
        val entry = entries[position]
        holder.titleTextView.text = if (entry.title.isNullOrBlank()) entry.url else entry.title
        holder.urlTextView.text = entry.url
        loadCircularImageWithGlide(holder.faviconImageView, entry.faviconByteArray)
        holder.itemView.setOnClickListener { onItemClicked(entry.url) }
        holder.optionsIcon.setOnClickListener { onOptionsClicked(entry) }
    }

    private fun loadCircularImageWithGlide(imageView: ImageView, faviconBytes: ByteArray?) {
        if (faviconBytes == null || faviconBytes.isEmpty()) {
            imageView.setImageResource(R.drawable.ic_default_favicon)
            return
        }
        Glide.with(imageView.context)
            .asBitmap()
            .load(faviconBytes)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.ic_default_favicon)
            .error(R.drawable.ic_default_favicon)
            .circleCrop()
            .into(imageView)
    }

    override fun getItemCount(): Int = entries.size

    fun updateList(newList: List<WebEntry>) {
        entries = newList
        notifyDataSetChanged()
    }
}

// Extension — cargar favicon desde ByteArray con Glide
private fun loadCircularImageWithGlide(imageView: android.widget.ImageView, data: ByteArray?) {
    if (data != null && data.isNotEmpty()) {
        com.bumptech.glide.Glide.with(imageView.context)
            .load(data)
            .circleCrop()
            .into(imageView)
    } else {
        imageView.setImageResource(R.drawable.ic_default_favicon)
    }
}
