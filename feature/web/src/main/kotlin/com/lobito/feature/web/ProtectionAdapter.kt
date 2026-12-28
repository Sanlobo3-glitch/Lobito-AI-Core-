package com.lobito.feature.web

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.database.BlockedDomainEntity

class ProtectionAdapter(
    private var domains: List<BlockedDomainEntity>,
    private val onDeleteClick: (BlockedDomainEntity) -> Unit
) : RecyclerView.Adapter<ProtectionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDomain: TextView     = view.findViewById(R.id.tv_domain_name)
        val tvCount: TextView      = view.findViewById(R.id.tv_block_count)
        val btnDelete: ImageButton = view.findViewById(R.id.btn_remove_domain)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_blocked_domain, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = domains[position]
        holder.tvDomain.text = item.domain
        holder.tvCount.text  = "Bloqueado ${item.blockCount} veces"
        holder.btnDelete.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount() = domains.size

    fun updateData(newList: List<BlockedDomainEntity>) {
        domains = newList
        notifyDataSetChanged()
    }
}
