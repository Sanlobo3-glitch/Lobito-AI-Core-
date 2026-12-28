package com.lobito.feature.web
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import java.text.SimpleDateFormat
import java.util.*

sealed class HistoryDataItem {
    data class Header(val dateText: String) : HistoryDataItem()
    data class Entry(val webEntry: WebEntry) : HistoryDataItem()
}

class GroupedHistoryAdapter(
    private val onItemClick: (WebEntry) -> Unit,
    private val onItemLongClick: (WebEntry) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val groupedItems = mutableListOf<HistoryDataItem>()
    private val TYPE_HEADER = 0
    private val TYPE_ENTRY = 1
    private val headerDateFormat = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())

    fun updateList(newEntries: List<WebEntry>) {
        val newGroupedItems = mutableListOf<HistoryDataItem>()
        var lastHeader: String? = null
        val sorted = newEntries.sortedByDescending { it.timestamp }
        for (entry in sorted) {
            val header = getDisplayDate(Date(entry.timestamp))
            if (header != lastHeader) { newGroupedItems.add(HistoryDataItem.Header(header)); lastHeader = header }
            newGroupedItems.add(HistoryDataItem.Entry(entry))
        }
        groupedItems.clear(); groupedItems.addAll(newGroupedItems); notifyDataSetChanged()
    }

    private fun getDisplayDate(date: Date): String {
        val cal1 = Calendar.getInstance(); val cal2 = Calendar.getInstance(); cal2.time = date
        if (cal1.get(Calendar.YEAR)==cal2.get(Calendar.YEAR) && cal1.get(Calendar.DAY_OF_YEAR)==cal2.get(Calendar.DAY_OF_YEAR)) return "Hoy"
        cal1.add(Calendar.DAY_OF_YEAR,-1)
        if (cal1.get(Calendar.YEAR)==cal2.get(Calendar.YEAR) && cal1.get(Calendar.DAY_OF_YEAR)==cal2.get(Calendar.DAY_OF_YEAR)) return "Ayer"
        return headerDateFormat.format(date)
    }

    fun getWebEntryAt(position: Int): WebEntry? = (groupedItems.getOrNull(position) as? HistoryDataItem.Entry)?.webEntry
    override fun getItemViewType(position: Int) = if (groupedItems[position] is HistoryDataItem.Header) TYPE_HEADER else TYPE_ENTRY
    override fun getItemCount() = groupedItems.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) HeaderVH(inf.inflate(R.layout.item_history_header_web, parent, false))
        else EntryVH(inf.inflate(R.layout.item_history_web, parent, false), onItemClick, onItemLongClick)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, pos: Int) {
        when (val item = groupedItems[pos]) {
            is HistoryDataItem.Header -> (holder as HeaderVH).bind(item.dateText)
            is HistoryDataItem.Entry  -> (holder as EntryVH).bind(item.webEntry)
        }
    }

    class EntryVH(view: View, private val onClick: (WebEntry)->Unit, private val onLongClick: (WebEntry)->Unit) : RecyclerView.ViewHolder(view) {
        val favicon: ImageView = view.findViewById(R.id.history_favicon)
        val title: TextView    = view.findViewById(R.id.history_title)
        val url: TextView      = view.findViewById(R.id.history_url)
        val time: TextView     = view.findViewById(R.id.history_time)
        fun bind(entry: WebEntry) {
            itemView.setOnClickListener { onClick(entry) }
            itemView.setOnLongClickListener { onLongClick(entry); true }
            title.text = entry.title.ifBlank { entry.url }
            url.text   = entry.url
            time.text  = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(entry.timestamp))
            if (entry.faviconByteArray != null && entry.faviconByteArray.isNotEmpty()) {
                Glide.with(itemView.context)
                    .load(entry.faviconByteArray)
                    .circleCrop()
                    .into(favicon)
            } else {
                // Fallback: Google S2 favicon service
                val faviconUrl = try {
                    val host = java.net.URL(entry.url).host
                    "https://www.google.com/s2/favicons?domain=$host&sz=64"
                } catch (e: Exception) { "" }
                if (faviconUrl.isNotEmpty()) {
                    Glide.with(itemView.context)
                        .load(faviconUrl)
                        .circleCrop()
                        .placeholder(android.R.drawable.ic_menu_compass)
                        .into(favicon)
                } else {
                    favicon.setImageResource(android.R.drawable.ic_menu_compass)
                }
            }
        }
    }
    class HeaderVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tv: TextView = view.findViewById(R.id.tv_date)
        fun bind(text: String) { tv.text = text }
    }
}
