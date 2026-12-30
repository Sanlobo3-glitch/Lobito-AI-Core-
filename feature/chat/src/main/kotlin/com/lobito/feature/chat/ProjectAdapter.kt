@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.lobito.feature.chat

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.ui.theme.LobitoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ProjectAdapter(
    private var projects: MutableList<ProjectStore.Project>,
    private val onClick: (ProjectStore.Project) -> Unit,
    private val onDelete: (ProjectStore.Project) -> Unit
) : RecyclerView.Adapter<ProjectAdapter.VH>() {

    inner class VH(val compose: ComposeView) : RecyclerView.ViewHolder(compose) {
        var project by mutableStateOf<ProjectStore.Project?>(null)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val compose = ComposeView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }
        val holder = VH(compose)
        compose.setContent {
            LobitoTheme {
                val p = holder.project ?: return@LobitoTheme
                var mostrarBorrar by remember(p) { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                Row(Modifier.fillMaxWidth().height(48.dp).combinedClickable(
                    onClick = { onClick(p) },
                    onLongClick = {
                        mostrarBorrar = true
                        scope.launch { delay(2500); mostrarBorrar = false }
                    }
                ).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(3.dp, 26.dp).background(Color(0xFFA070FF), RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(10.dp))
                    Text("📁", fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(p.name, color = Color(0xFFDDFFFFFF), fontSize = 13.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (p.sessionCount > 0)
                        Text("${p.sessionCount} chats", color = Color(0xFF44FFFFFF), fontSize = 10.sp)
                    if (mostrarBorrar) IconButton(onClick = { onDelete(p) }, Modifier.size(32.dp)) {
                        Icon(painterResource(android.R.drawable.ic_menu_delete), null,
                            tint = Color(0xFFFF6666), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        return holder
    }

    override fun getItemCount() = projects.size
    override fun onBindViewHolder(h: VH, pos: Int) { h.project = projects[pos] }
    fun update(list: List<ProjectStore.Project>) {
        projects.clear(); projects.addAll(list); notifyDataSetChanged()
    }
}
