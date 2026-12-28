package com.lobito.feature.web

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import kotlinx.coroutines.*

class IntelligenceOverlay(
    private val context: Context,
    private val onUrlSelected: (String) -> Unit,
    private val onDismiss: () -> Unit
) {
    private val view: View = LayoutInflater.from(context)
        .inflate(R.layout.layout_intelligence_overlay, null)
    private val editText: EditText = view.findViewById(R.id.et_intelligence_search)
    private val listView: ListView = view.findViewById(R.id.lv_search_suggestions)
    private val historyRepo = HistoryRepository(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var allHistory: List<HistoryRepository.HistoryRow> = emptyList()

    init {
        view.findViewById<View>(R.id.tv_cancel_search)
            .setOnClickListener { onDismiss() }

        // Hint personalizado
        val userName = ProfileBridge.getUserFirstName(context) ?: "Usuario"
        editText.hint = "¿A dónde vamos, $userName?"

        // Enter = navegar
        editText.setOnEditorActionListener { _, actionId, event ->
            val isGo = actionId == EditorInfo.IME_ACTION_GO ||
                       actionId == EditorInfo.IME_ACTION_SEARCH ||
                       actionId == EditorInfo.IME_ACTION_DONE ||
                       (event?.keyCode == KeyEvent.KEYCODE_ENTER &&
                        event.action == KeyEvent.ACTION_DOWN)
            if (isGo) {
                val query = editText.text.toString()
                if (query.isNotBlank()) onUrlSelected(query)
                true
            } else false
        }

        // Filtro en tiempo real
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterHistory(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Cargar historial inicial
        scope.launch(Dispatchers.IO) {
            allHistory = historyRepo.getRecentHistory(50)
            withContext(Dispatchers.Main) { filterHistory("") }
        }
    }

    private fun filterHistory(query: String) {
        val filtered = if (query.isBlank()) {
            allHistory.take(20)
        } else {
            allHistory.filter {
                it.url.contains(query, ignoreCase = true) ||
                it.title.contains(query, ignoreCase = true)
            }.take(20)
        }

        val adapter = object : ArrayAdapter<HistoryRepository.HistoryRow>(
            context, R.layout.item_intelligence_history, filtered
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_intelligence_history, parent, false)
                val item = getItem(position)
                row.findViewById<TextView>(R.id.tv_history_title)?.text =
                    item?.title?.ifBlank { item.url } ?: ""
                row.findViewById<TextView>(R.id.tv_history_url)?.text = item?.url ?: ""
                return row
            }
        }

        listView.adapter = adapter
        listView.setOnItemClickListener { _, _, position, _ ->
            onUrlSelected(filtered[position].url)
        }
    }

    fun getView(): View = view
}
