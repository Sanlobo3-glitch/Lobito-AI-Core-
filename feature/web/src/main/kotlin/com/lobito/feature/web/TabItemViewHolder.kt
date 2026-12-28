package com.lobito.feature.web

import android.graphics.BitmapFactory
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.lobito.feature.web.R
import android.util.Log
import kotlinx.coroutines.* // Importación para Corutinas

class TabItemViewHolder(
    itemView: View,
    private val onTabClick: (TabState) -> Unit,
    private val onCloseClick: (TabState) -> Unit
) : RecyclerView.ViewHolder(itemView) {
    
    // Objeto Job para gestionar y cancelar la tarea de decodificación
    private var job: Job? = null
    
    private val thumbnailImage: ImageView? = itemView.findViewById(R.id.image_screenshot)
    private val titleText: TextView? = itemView.findViewById(R.id.text_tab_title)
    private val closeButton: ImageView? = itemView.findViewById(R.id.icon_close_tab)
    private val incognitoIcon: ImageView? = itemView.findViewById(R.id.icon_incognito_overlay)

    private val colorActive: Int = ContextCompat.getColor(itemView.context, R.color.colorAccent)
    private val colorInactive: Int = ContextCompat.getColor(itemView.context, R.color.gray)

    fun bind(tab: TabState, isActive: Boolean) {
        // ⭐ CRÍTICO: Cancelar trabajo anterior al reutilizar el ViewHolder (RecyclerView)
        job?.cancel()
        
        titleText?.text = tab.title
        
        // Mostrar placeholder antes de iniciar la decodificación asíncrona
        thumbnailImage?.setImageResource(R.drawable.placeholder_tab_thumbnail)

        // 🖼️ LÓGICA CLAVE: Iniciar la decodificación en un hilo de trabajo
        tab.screenshotByteArray?.let { bytes ->
            // Usamos CoroutineScope con Dispatchers.Main para iniciar el Job
            job = CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
                try {
                    // 1. Mover la operación pesada (decodeByteArray) al hilo de I/O
                    val bitmap = withContext(Dispatchers.IO) {
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                    
                    // 2. Volver al Hilo Principal para actualizar la ImageView
                    // Se verifica si el trabajo fue cancelado
                    if (isActive) {
                        thumbnailImage?.setImageBitmap(bitmap)
                    }

                } catch (e: Exception) {
                    // Manejar excepción sin bloquear la UI
                    Log.e("TabItemViewHolder", "Error decodificando miniatura en IO: ${e.message}")
                    // El placeholder ya está visible
                }
            }
        }

        // Manejo del estado e iconos (operaciones rápidas en Hilo Principal)
        val bgRes = if (tab.isIncognito) R.drawable.bg_dark else R.drawable.rounded_bg
        itemView.setBackgroundResource(bgRes)
        incognitoIcon?.visibility = if (tab.isIncognito) View.VISIBLE else View.GONE
        
        // Listeners
        itemView.setOnClickListener { onTabClick(tab) }
        closeButton?.setOnClickListener { onCloseClick(tab) }
    }
}
