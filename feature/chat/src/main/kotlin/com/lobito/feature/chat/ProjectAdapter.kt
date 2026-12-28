package com.lobito.feature.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ProjectAdapter(
    private var projects: MutableList<ProjectStore.Project>,
    private val onClick: (ProjectStore.Project) -> Unit,
    private val onDelete: (ProjectStore.Project) -> Unit
) : RecyclerView.Adapter<ProjectAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name:   TextView  = v.findViewById(R.id.tv_project_name)
        val count:  TextView  = v.findViewById(R.id.tv_project_count)
        val delete: ImageView = v.findViewById(R.id.btn_delete_project)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_project, parent, false))

    override fun getItemCount() = projects.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val p = projects[pos]
        h.name.text  = p.name
        h.count.text = if (p.sessionCount > 0) "${p.sessionCount} chats" else ""
        h.delete.visibility = View.GONE

        h.itemView.setOnClickListener { onClick(p) }

        // Long press → muestra ícono eliminar 2s
        h.itemView.setOnLongClickListener {
            h.delete.visibility = View.VISIBLE
            it.postDelayed({ h.delete.visibility = View.GONE }, 2500L)
            true
        }
        h.delete.setOnClickListener { onDelete(p) }
    }

    fun update(list: List<ProjectStore.Project>) {
        projects.clear()
        projects.addAll(list)
        notifyDataSetChanged()
    }
}
