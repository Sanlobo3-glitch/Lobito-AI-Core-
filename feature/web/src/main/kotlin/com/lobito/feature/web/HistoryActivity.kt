package com.lobito.feature.web

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.widget.Toolbar
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class HistoryActivity : AppCompatActivity() {
    private lateinit var adapter: GroupedHistoryAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: View
    private lateinit var btnClearAll: MaterialButton
    @Inject lateinit var repo: HistoryRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history_web)
        // repo inyectado por Hilt
        setupToolbar()
        setupRecyclerView()
        setupClearAllButton()
        setupSwipeToDelete()
        loadHistory()
    }

    private fun setupToolbar() {
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = "Historial"
            setDisplayHomeAsUpEnabled(true)
        }
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_history)
        emptyView    = findViewById(R.id.empty_view)
        adapter = GroupedHistoryAdapter(
            onItemClick = { entry ->
                val i = Intent(this, WebViewActivity::class.java)
                i.putExtra("EXTRA_URL", entry.url)
                i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                startActivity(i); finish()
            },
            onItemLongClick = {}
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupClearAllButton() {
        btnClearAll = findViewById(R.id.button_clear_all_history)
        btnClearAll.setOnClickListener {
            lifecycleScope.launch(Dispatchers.IO) {
                repo.clearAll()
                withContext(Dispatchers.Main) {
                    adapter.updateList(emptyList())
                    emptyView.visibility = View.VISIBLE
                    btnClearAll.visibility = View.GONE
                    Snackbar.make(recyclerView, "Historial limpio", Snackbar.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupSwipeToDelete() {
        val swipeHandler = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val entry = adapter.getWebEntryAt(viewHolder.adapterPosition) ?: return
                lifecycleScope.launch(Dispatchers.IO) {
                    repo.deleteByUrl(entry.url)
                    withContext(Dispatchers.Main) { loadHistory() }
                }
                Snackbar.make(recyclerView, "Entrada eliminada", Snackbar.LENGTH_SHORT).show()
            }
        }
        ItemTouchHelper(swipeHandler).attachToRecyclerView(recyclerView)
    }

    private fun loadHistory() {
        lifecycleScope.launch(Dispatchers.IO) {
            val items = repo.getRecentHistory(200)
            val entries = items.map { WebEntry(it.url, it.title, it.timestamp, it.faviconBytes) }
            withContext(Dispatchers.Main) {
                adapter.updateList(entries)
                emptyView.visibility   = if (entries.isEmpty()) View.VISIBLE else View.GONE
                btnClearAll.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }
}
