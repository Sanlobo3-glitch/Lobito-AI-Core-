package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.util.ArrayList

class ProtectionMenuBottomSheet(
    private val blockedCount: Int,
    private val blockedDomains: ArrayList<String>,
    private val onReset: () -> Unit,
    private val onViewAll: (() -> Unit)? = null
) : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.dialog_protection_menu, container, false)

        val tvStatus = view.findViewById<TextView>(R.id.tv_protection_status)
        val tvStats = view.findViewById<TextView>(R.id.tv_blocked_stats)
        val tvList = view.findViewById<TextView>(R.id.tv_blocked_list)
        val btnReset = view.findViewById<Button>(R.id.btn_reset_protection)
        val btnClose = view.findViewById<Button>(R.id.btn_close_protection)
        val shield = view.findViewById<ImageView>(R.id.img_protection_shield_animated)

        // Animación de pulso técnica
        val pulseAnim = AnimationUtils.loadAnimation(requireContext(), CoreR.anim.pulse)
        shield?.startAnimation(pulseAnim)

        // Sincronización de conteo real vs lista
        val realCount = if (blockedDomains.size > blockedCount) blockedDomains.size else blockedCount

        tvStatus.text = if (realCount > 0) "ESCUDO BLINDADO ACTIVO" else "SISTEMA EN VIGILANCIA"
        tvStats.text = "Neutralizadas $realCount amenazas de rastreo."

        if (blockedDomains.isEmpty()) {
            tvList.text = "Tráfico limpio. No se detectan intrusiones."
            tvList.alpha = 0.5f
        } else {
            // Formateo estilo terminal para Richard
            val formattedList = blockedDomains.distinct().joinToString("\n") { "[-] $it" }
            tvList.text = formattedList
            tvList.alpha = 1.0f
        }

        btnReset.setOnClickListener {
            onReset()
            dismiss()
        }

        btnClose.setOnClickListener {
            dismiss()
        }

        view.findViewById<Button?>(R.id.btn_view_all_blocked)?.setOnClickListener {
            onViewAll?.invoke()
            dismiss()
        }

        return view
    }

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme
}
