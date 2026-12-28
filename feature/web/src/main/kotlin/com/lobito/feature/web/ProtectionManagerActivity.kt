package com.lobito.feature.web

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.database.BlockedDomainEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ProtectionManagerActivity : BaseActivity() {

    private lateinit var rvDomains: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var tvProtectionCount: TextView
    private var adapter: ProtectionAdapter? = null

    // ViewModel inyectado por Hilt — sin DB directa en la Activity
    private val viewModel: ProtectionManagerViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_protection_manager)
        supportActionBar?.hide()

        rvDomains          = findViewById(R.id.rv_blocked_domains)
        tvEmpty            = findViewById(R.id.tv_empty_protection)
        tvProtectionCount  = findViewById(R.id.tv_protection_count)

        rvDomains.layoutManager = LinearLayoutManager(this)

        findViewById<View>(R.id.btn_back_protection).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_delete_all).setOnClickListener {
            viewModel.clearAll()
            Toast.makeText(this, "Memoria de protección purgada", Toast.LENGTH_SHORT).show()
        }

        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        // Solo refresca — la carga inicial ya ocurrió en el ViewModel.init
        viewModel.loadDomains()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observar lista de dominios bloqueados
                launch {
                    viewModel.domains.collect { domains ->
                        if (domains.isEmpty()) {
                            tvEmpty.visibility  = View.VISIBLE
                            rvDomains.visibility = View.GONE
                        } else {
                            tvEmpty.visibility  = View.GONE
                            rvDomains.visibility = View.VISIBLE
                            setupOrUpdateAdapter(domains)
                        }
                    }
                }
                // Observar contador de amenazas neutralizadas
                launch {
                    viewModel.preyCount.collect { count ->
                        tvProtectionCount.text = count.toString()
                        if (count > 0) {
                            tvEmpty.text = "$count amenazas neutralizadas.\nEl historial local está vacío."
                        } else {
                            tvEmpty.text = "Historial local vacío.\nLa telemetría global sigue activa."
                        }
                    }
                }
            }
        }
    }

    private fun setupOrUpdateAdapter(list: List<BlockedDomainEntity>) {
        if (adapter == null) {
            adapter = ProtectionAdapter(list) { entity -> viewModel.deleteDomain(entity.domain) }
            rvDomains.adapter = adapter
        } else {
            adapter?.updateData(list)
        }
    }
}
