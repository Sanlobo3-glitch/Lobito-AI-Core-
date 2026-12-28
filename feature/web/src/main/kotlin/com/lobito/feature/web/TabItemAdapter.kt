package com.lobito.feature.web

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat 
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.lobito.feature.web.R

class TabItemAdapter(private val listener: TabOldActionListener) : 
    ListAdapter<TabState, TabItemAdapter.TabViewHolder>(TabDiffCallback()) {

    private val VIEW_TYPE_TAB = 1
    private val VIEW_TYPE_ADD = 2

    override fun getItemViewType(position: Int): Int {
        return if (position == itemCount - 1) VIEW_TYPE_ADD else VIEW_TYPE_TAB
    }

    override fun getItemCount(): Int {
        return super.getItemCount() + 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TabViewHolder {
        return if (viewType == VIEW_TYPE_TAB) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_tab, parent, false)
            TabViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_add_tab_button, parent, false)
            AddTabViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: TabViewHolder, position: Int) {
        if (holder.itemViewType == VIEW_TYPE_TAB) {
            val tab = getItem(position)
            (holder as TabViewHolder).bind(tab, listener)
        } else {
            (holder as AddTabViewHolder).bind(listener)
        }
    }

    open class TabViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.text_tab_title)
        private val closeIcon: ImageView = itemView.findViewById(R.id.icon_close_tab)
        private val screenshotImageView: ImageView = itemView.findViewById(R.id.image_screenshot)
        private val emptyTextView: TextView = itemView.findViewById(R.id.text_empty_tab)
        private val incognitoOverlay: ImageView = itemView.findViewById(R.id.icon_incognito_overlay)
        private val container: ConstraintLayout = itemView.findViewById(R.id.tab_container)

        fun bind(tab: TabState, listener: TabOldActionListener) {
            titleTextView.text = tab.title
            val context = screenshotImageView.context
            
            val screenshotData = tab.screenshotByteArray 
            
            if (screenshotData != null && screenshotData.isNotEmpty()) {
                emptyTextView.visibility = View.GONE
                screenshotImageView.visibility = View.VISIBLE
                
                Glide.with(context)
                    .load(screenshotData)
                    .transform(CircleCrop())
                    .error(R.drawable.ic_default_favicon)
                    .into(screenshotImageView)
            } else {
                screenshotImageView.visibility = View.VISIBLE
                emptyTextView.visibility = View.VISIBLE
                
                Glide.with(context)
                    .load(R.drawable.ic_default_favicon) 
                    .transform(CircleCrop())
                    .into(screenshotImageView)
            }

            if (tab.isIncognito) {
                incognitoOverlay.visibility = View.VISIBLE
                container.setBackgroundColor(ContextCompat.getColor(context, R.color.bg_dark_incognito))
            } else {
                incognitoOverlay.visibility = View.GONE
                container.setBackgroundColor(ContextCompat.getColor(context, android.R.color.transparent))
            }

            itemView.setOnClickListener { listener.onTabClicked(tab.id) }
            closeIcon.setOnClickListener { listener.onCloseClicked(tab.id) }
        }
    }

    class AddTabViewHolder(itemView: View) : TabViewHolder(itemView) {
        private val addButton: ImageView = itemView.findViewById(R.id.icon_add_tab)

        fun bind(listener: TabOldActionListener) {
            itemView.setOnClickListener { listener.onAddNewTabClicked() }
            addButton.setOnClickListener { listener.onAddNewTabClicked() }
        }
    }
}
