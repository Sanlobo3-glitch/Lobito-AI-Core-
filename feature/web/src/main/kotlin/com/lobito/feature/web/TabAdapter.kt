package com.lobito.feature.web

import android.content.Context
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView

class TabAdapter(
    private val context: Context, 
    private val onTabClicked: (String) -> Unit, 
    private val onCloseClicked: (String) -> Unit
) : ListAdapter<TabState, TabAdapter.TabViewHolder>(TabDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TabViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_tab, parent, false)
        return TabViewHolder(view)
    }

    override fun onBindViewHolder(holder: TabViewHolder, position: Int) {
        val tab = getItem(position)
        holder.bind(tab, onTabClicked, onCloseClicked)
    }

    class TabViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tabTitle: TextView = itemView.findViewById(R.id.text_tab_title)
        private val tabClose: ImageView = itemView.findViewById(R.id.icon_close_tab)
        private val tabScreenshot: ImageView = itemView.findViewById(R.id.image_screenshot)
        // En item_tab.xml no hay favicon separado, usamos el overlay de incógnito si es necesario
        private val incognitoOverlay: ImageView = itemView.findViewById(R.id.icon_incognito_overlay)
        private val cardContainer: MaterialCardView? = itemView as? MaterialCardView

        fun bind(tab: TabState, onTabClicked: (String) -> Unit, onCloseClicked: (String) -> Unit) {
            val context = itemView.context
            tabTitle.text = if (tab.title.isNullOrBlank()) "Nueva Pestaña" else tab.title
            
            itemView.setOnClickListener { onTabClicked(tab.id) }
            tabClose.setOnClickListener { onCloseClicked(tab.id) }

            // ⭐ Agrupación Visual: Usando purple_500 de tu colors.xml
            if (tab.groupTag != null) {
                cardContainer?.strokeColor = ContextCompat.getColor(context, R.color.purple_500)
                cardContainer?.strokeWidth = 4
            } else {
                cardContainer?.strokeWidth = 0
            }

            // Gestión de Incógnito según tu layout
            incognitoOverlay.visibility = if (tab.isIncognito) View.VISIBLE else View.GONE

            // Gestión de Miniatura (Screenshot)
            if (tab.screenshotByteArray != null && tab.screenshotByteArray!!.isNotEmpty()) {
                Glide.with(context)
                    .asBitmap()
                    .load(tab.screenshotByteArray)
                    .centerCrop()
                    .into(tabScreenshot)
            } else {
                // Usando color de fondo de tu colors.xml para evitar errores de drawable
                tabScreenshot.setImageBitmap(null)
                tabScreenshot.setBackgroundColor(ContextCompat.getColor(context, R.color.bg_light))
            }
        }
    }
}

class TabDiffCallback : DiffUtil.ItemCallback<TabState>() {
    override fun areItemsTheSame(oldItem: TabState, newItem: TabState) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: TabState, newItem: TabState) = oldItem == newItem
}
