package com.lobito.feature.chat

import android.app.ActivityManager
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.ui.BaseActivity
import com.lobito.feature.chat.databinding.ActivityAiEngineerBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AIEngineerActivity : BaseActivity() {

    private lateinit var binding: ActivityAiEngineerBinding
    private val viewModel: AIEngineerViewModel by viewModels()
    private val terminalAdapter = TerminalAdapter()
    private val ramHandler = Handler(Looper.getMainLooper())
    private val ramRunnable = object : Runnable {
        override fun run() {
            updateSystemStats()
            ramHandler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiEngineerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecycler()
        setupButtons()
        setupInput()
        observeViewModel()

        terminalAdapter.add(">>> LOBITO CORTEX INICIADO", TerminalAdapter.TYPE_SYSTEM)
        terminalAdapter.add(">>> Gemini Pro activo · RAG habilitado · DNA listo", TerminalAdapter.TYPE_SYSTEM)
    }

    private fun setupRecycler() {
        val llm = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.chatRecycler.layoutManager = llm
        binding.chatRecycler.adapter = terminalAdapter
    }

    private fun setupButtons() {
        binding.btnSend.setOnClickListener { sendCommand() }

        binding.btnPasteTermux.setOnClickListener {
            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = cb.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
            if (text.isNotEmpty()) {
                binding.commandInput.setText(text)
                binding.commandInput.setSelection(text.length)
            } else {
                Toast.makeText(this, "Portapapeles vacío", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnExportPatch.setOnClickListener {
            terminalAdapter.add(">>> Exportando reporte DNA...", TerminalAdapter.TYPE_SYSTEM)
            lifecycleScope.launch {
                try {
                    val report = LobitoReportExporter.generateFullAudit(application)
                    LobitoReportExporter.saveReportToPublicDownloads(applicationContext)
                    terminalAdapter.add(">>> Reporte exportado a /storage/emulated/0/Lobito/", TerminalAdapter.TYPE_SYSTEM)
                    scrollToBottom()
                } catch (e: Exception) {
                    terminalAdapter.add(">>> ERROR exportando: ${e.message}", TerminalAdapter.TYPE_ERROR)
                    scrollToBottom()
                }
            }
        }

        binding.btnClearTerminal.setOnClickListener {
            terminalAdapter.clear()
            terminalAdapter.add(">>> Terminal limpiada", TerminalAdapter.TYPE_SYSTEM)
        }

        binding.btnVoiceToggle.setOnClickListener {
            viewModel.toggleMute()
        }
    }

    private fun setupInput() {
        binding.commandInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCommand(); true
            } else false
        }
    }

    private fun sendCommand() {
        val text = binding.commandInput.text?.toString()?.trim() ?: return
        if (text.isEmpty()) return
        binding.commandInput.text?.clear()
        terminalAdapter.add("$ $text", TerminalAdapter.TYPE_USER)
        scrollToBottom()

        viewModel.executeEngineeringCommand(
            text = text,
            onUpdate = { partial ->
                runOnUiThread {
                    terminalAdapter.updateLast(partial)
                    scrollToBottom()
                }
            },
            onComplete = { full ->
                runOnUiThread {
                    terminalAdapter.updateLast(full)
                    scrollToBottom()
                }
            }
        )
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.isIndexing.collect { indexing ->
                if (indexing) {
                    terminalAdapter.addStreaming(">>> Procesando")
                    scrollToBottom()
                }
                binding.btnSend.isEnabled = !indexing
            }
        }
        lifecycleScope.launch {
            viewModel.isMuted.collect { muted ->
                binding.btnVoiceToggle.alpha = if (muted) 0.4f else 1.0f
            }
        }
    }

    private fun updateSystemStats() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val usedMb = (info.totalMem - info.availMem) / 1048576
        val totalMb = info.totalMem / 1048576
        val ramPct = ((usedMb.toFloat() / totalMb) * 100).toInt()
        binding.ramProgress.progress = ramPct.toFloat()
        binding.ramValue.text = "${usedMb / 1024}GB"
        // CPU aproximado via /proc/stat
        try {
            val stat = java.io.File("/proc/stat").readLines().firstOrNull() ?: ""
            val parts = stat.trim().split(" +"        .toRegex()).drop(1).take(7).map { it.toLong() }
            val idle = parts[3]; val total = parts.sum()
            val cpuPct = if (total > 0) (100 - (idle * 100 / total)).toInt() else 0
            binding.cpuProgress.progress = cpuPct.coerceIn(0, 100).toFloat()
            binding.cpuValue.text = "$cpuPct%"
        } catch (_: Exception) { android.util.Log.w("Lobito", "Error no critico") }
    }

    private fun scrollToBottom() {
        val count = terminalAdapter.itemCount
        if (count > 0) binding.chatRecycler.smoothScrollToPosition(count - 1)
    }

    override fun onResume() {
        super.onResume()
        ramHandler.post(ramRunnable)
    }

    override fun onPause() {
        super.onPause()
        ramHandler.removeCallbacks(ramRunnable)
    }

    // ── Adapter terminal ──────────────────────────────────────────
    class TerminalAdapter : RecyclerView.Adapter<TerminalAdapter.VH>() {
        companion object {
            const val TYPE_USER   = 0
            const val TYPE_BOT    = 1
            const val TYPE_SYSTEM = 2
            const val TYPE_ERROR  = 3
        }
        data class Line(val text: String, val type: Int)
        private val lines = mutableListOf<Line>()

        fun add(text: String, type: Int) {
            lines.add(Line(text, type))
            notifyItemInserted(lines.size - 1)
        }

        fun addStreaming(text: String) { add(text, TYPE_BOT) }

        fun updateLast(text: String) {
            val lastBot = lines.indexOfLast { it.type == TYPE_BOT }
            if (lastBot >= 0) {
                lines[lastBot] = Line(text, TYPE_BOT)
                notifyItemChanged(lastBot)
            } else {
                add(text, TYPE_BOT)
            }
        }

        fun clear() { lines.clear(); notifyDataSetChanged() }

        override fun getItemCount() = lines.size
        override fun getItemViewType(pos: Int) = lines[pos].type

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                typeface = android.graphics.Typeface.MONOSPACE
                textSize = 13f
                setPadding(24, 4, 24, 4)
                setTextIsSelectable(true)
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val line = lines[position]
            holder.tv.text = line.text
            holder.tv.setTextColor(when (line.type) {
                TYPE_USER   -> 0xFF00BBFF.toInt()
                TYPE_BOT    -> 0xFFE0E0E0.toInt()
                TYPE_SYSTEM -> 0xFF00FF88.toInt()
                TYPE_ERROR  -> 0xFFFF4444.toInt()
                else        -> 0xFFFFFFFF.toInt()
            })
        }

        class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)
    }
}
