package com.lobito.feature.web

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView

class TabGridAdapter(
    var activeTabId: String? = null,
    private val onTabClick: (String) -> Unit,
    private val onCloseClick: (String) -> Unit,
    private val onAiClick: (TabState) -> Unit
) : ListAdapter<TabState, TabGridAdapter.VH>(TabDiffCallback()) {

    fun getTabIdAt(position: Int): String = getItem(position).id

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tab_grid, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val tab = getItem(position)
        holder.bind(tab, tab.id == activeTabId)
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val card: MaterialCardView = view.findViewById(R.id.tab_card)
        private val screenshot: ImageView = view.findViewById(R.id.tab_screenshot)
        private val title: TextView = view.findViewById(R.id.tab_title)
        private val close: ImageView = view.findViewById(R.id.tab_close)
        private val placeholder: ImageView = view.findViewById(R.id.placeholder_icon)
        // Richard: El botón btn_ai_summary ya no se vincula para mejorar la visibilidad

        fun bind(tab: TabState, isActive: Boolean) {
            val context = itemView.context
            title.text = if (tab.title.isNullOrBlank()) tab.url else tab.title

            if (tab.screenshotByteArray != null && tab.screenshotByteArray!!.isNotEmpty()) {
                try {
                    val bmp = BitmapFactory.decodeByteArray(tab.screenshotByteArray, 0, tab.screenshotByteArray!!.size)
                    screenshot.setImageBitmap(bmp)
                    placeholder.visibility = View.GONE
                } catch (e: Exception) {
                    showPlaceholder()
                }
            } else {
                showPlaceholder()
            }

            if (tab.isIncognito) {
                card.setCardBackgroundColor(ContextCompat.getColor(context, android.R.color.black))
                title.setTextColor(ContextCompat.getColor(context, android.R.color.white))
                screenshot.alpha = 0.7f
                close.setColorFilter(ContextCompat.getColor(context, android.R.color.white))
            } else {
                card.setCardBackgroundColor(ContextCompat.getColor(context, android.R.color.white))
                title.setTextColor(ContextCompat.getColor(context, android.R.color.black))
                screenshot.alpha = 1.0f
                close.setColorFilter(null)
            }

            when {
                isActive -> {
                    card.strokeWidth = 6
                    card.strokeColor = ContextCompat.getColor(context, R.color.purple_main)
                }
                tab.isIncognito -> {
                    card.strokeWidth = 4
                    card.strokeColor = ContextCompat.getColor(context, android.R.color.darker_gray)
                }
                else -> {
                    card.strokeWidth = 0
                }
            }

            card.setOnClickListener { onTabClick(tab.id) }
            close.setOnClickListener { onCloseClick(tab.id) }
        }

        private fun showPlaceholder() {
            placeholder.visibility = View.VISIBLE
            screenshot.setImageResource(android.R.color.transparent)
            val bgColor = if (card.cardBackgroundColor.defaultColor == 0xFF000000.toInt())
                android.R.color.black else R.color.bg_light
            screenshot.setBackgroundColor(ContextCompat.getColor(itemView.context, bgColor))
        }
    }

    private class TabDiffCallback : DiffUtil.ItemCallback<TabState>() {
        override fun areItemsTheSame(oldItem: TabState, newItem: TabState) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: TabState, newItem: TabState) = oldItem == newItem
    }
}
