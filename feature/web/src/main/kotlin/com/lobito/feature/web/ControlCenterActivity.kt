package com.lobito.feature.web
import com.lobito.feature.chat.VoiceCallActivity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.BlockedDomainEntity
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ControlCenterActivity : BaseActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_control_center)
        supportActionBar?.hide()
        loadSystemStatus()
        setupListeners()
    }

    private fun loadSystemStatus() {
        // Estado del Cortex vía Reflexión (manteniendo tu lógica)
        val isActive = try {
            val c = Class.forName("com.lobito.core.ai.LobitoCortex")
            c.getMethod("isActive").invoke(null) as? Boolean ?: false
        } catch (e: Exception) { false }
        
        findViewById<TextView>(R.id.tv_cortex_status)?.text = if (isActive) "● ACTIVO" else "● INACTIVO"

        // Carga Asíncrona de la Base de Datos para evitar el error de compilación
        lifecycleScope.launch(Dispatchers.IO) {
            val blockedList = try {
                LobitoDatabase.getDatabase(this@ControlCenterActivity).blockedDomainDao().getAll()
            } catch (e: Exception) { emptyList() }
            
            val count = blockedList.size
            
            withContext(Dispatchers.Main) {
                findViewById<TextView>(R.id.tv_blocked_count)?.text = "$count dominios bloqueados"
                findViewById<TextView>(R.id.tv_cycle_count)?.text = "0"
                findViewById<TextView>(R.id.tv_pages_count)?.text = "0"
                findViewById<TextView>(R.id.tv_decisions_count)?.text = "0"
                findViewById<TextView>(R.id.tv_memory_summary)?.text = "Sistema activo"
            }
        }
    }

    private fun setupListeners() {
        findViewById<View>(R.id.btn_lai_analysis)?.setOnClickListener { finish() }
        
        findViewById<View>(R.id.btn_open_chat)?.setOnClickListener {
            val intent = Intent().setClassName(packageName, "com.lobito.feature.chat.AIChatActivity")
            startActivity(intent)
            finish()
        }

        findViewById<View>(R.id.btn_voice_call)?.setOnClickListener {
            startActivity(Intent(this, VoiceCallActivity::class.java))
            finish()
        }

        findViewById<View>(R.id.btn_security)?.setOnClickListener {
            startActivity(Intent(this, ProtectionManagerActivity::class.java))
            finish()
        }

        findViewById<View>(R.id.btn_memory)?.setOnClickListener { showMemoryDialog() }
        
        findViewById<View>(R.id.btn_cortex_report)?.setOnClickListener { showCortexReport() }
    }

    private fun showMemoryDialog() {
        lifecycleScope.launch(Dispatchers.IO) {
            val blocked = try {
                LobitoDatabase.getDatabase(this@ControlCenterActivity).blockedDomainDao().getAll()
            } catch (e: Exception) { emptyList() }
            
            val report = if (blocked.isEmpty()) "Sin dominios bloqueados aún" 
                         else blocked.joinToString(", ") { it.domain }
            
            withContext(Dispatchers.Main) {
                AlertDialog.Builder(this@ControlCenterActivity)
                    .setTitle("Memoria")
                    .setMessage(report)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }

    private fun showCortexReport() {
        val report = try {
            val c = Class.forName("com.lobito.core.ai.LobitoCortex")
            c.getMethod("getSystemStatus").invoke(null) as? String ?: "Sistema activo"
        } catch (e: Exception) { "Sistema activo" }
        
        AlertDialog.Builder(this).setTitle("Reporte").setMessage(report).setPositiveButton("OK", null).show()
    }
}