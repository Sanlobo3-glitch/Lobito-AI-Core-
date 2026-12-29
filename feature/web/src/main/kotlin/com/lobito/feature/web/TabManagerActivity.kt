package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import com.lobito.core.ui.BaseActivity

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.activity.viewModels
import androidx.lifecycle.ViewModelProvider
import dagger.hilt.android.AndroidEntryPoint
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.lobito.feature.web.WebConstants.EXTRA_URL
import com.lobito.feature.web.WebConstants.EXTRA_TAB_ID
import com.lobito.feature.web.WebConstants.EXTRA_INCOGNITO
import com.lobito.core.utils.LocaleHelper

@AndroidEntryPoint
class TabManagerActivity : BaseActivity() {
    private val tabManagerViewModel: TabManagerViewModel by viewModels()
    private lateinit var tabAdapter: TabGridAdapter
    private lateinit var tabCountTextView: TextView
    private lateinit var healthBar: ProgressBar
    private lateinit var healthStatusText: TextView
    private lateinit var healthPercentageText: TextView
    private var isIncognitoMode = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Richard: Sincronización de tema según ajustes de Lobito
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val themeMode = prefs.getInt("pref_lobito_theme", 2) // 2 es THEME_DEFAULT

        when(themeMode) {
            0 -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            1 -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }

        // Richard: Inmersión total de color adaptable
        val isNight = themeMode == 1 || (themeMode == 2 && (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES))

        val purpleColor = if (isNight) Color.parseColor("#BB86FC") else Color.parseColor("#673AB7")
        val navBgColor = if (isNight) Color.parseColor("#000000") else Color.parseColor("#00122e")

        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = purpleColor
        window.navigationBarColor = navBgColor

        isIncognitoMode = intent.getBooleanExtra(EXTRA_INCOGNITO, false)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tab_manager)

        val toolbar: Toolbar = findViewById(R.id.toolbar_tab_manager)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        findViewById<TextView>(R.id.toolbar_title).text = getString(CoreR.string.tab_manager_title)

        tabCountTextView = findViewById(R.id.tab_count_label)
        healthBar = findViewById(R.id.progress_memory_health)
        healthStatusText = findViewById(R.id.text_health_status)
        healthPercentageText = findViewById(R.id.text_health_percentage)

        // ViewModel inyectado por Hilt

        val recyclerView: RecyclerView = findViewById(R.id.recycler_view_tabs)
        recyclerView.layoutManager = GridLayoutManager(this, 2)

        tabAdapter = TabGridAdapter(
            onTabClick = { tabId ->
                val intent = Intent(this, WebViewActivity::class.java).apply {
                    putExtra(EXTRA_TAB_ID, tabId)
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(intent)
                finish()
            },
            onCloseClick = { tabId -> tabManagerViewModel.removeTab(tabId) },
            onAiClick = { /* Richard: Función desactivada por funcionalidad */ }
        )
        recyclerView.adapter = tabAdapter

        setupInteractions()

        tabManagerViewModel.liveTabs.observe(this) { tabs ->
            val filteredTabs = tabs.filter { it.isIncognito == isIncognitoMode }
            val count = filteredTabs.size
            tabCountTextView.text = "$count ${getString(CoreR.string.tabs_count_label)}"
            updateMemoryHealth(count)

            val query = findViewById<EditText>(R.id.search_tabs_bar).text.toString().trim().lowercase()
            if (query.isEmpty()) {
                tabAdapter.submitList(filteredTabs)
            } else {
                tabAdapter.submitList(filteredTabs.filter { it.title.lowercase().contains(query) })
            }
        }
    }

    private fun updateMemoryHealth(tabCount: Int) {
        val health = (100 - (tabCount - 1) * 3).coerceIn(5, 100)
        healthBar.progress = health
        healthPercentageText.text = "$health%"
        val statusLabel = getString(CoreR.string.memory_health_label)
        val statusValue = if (health > 60) getString(CoreR.string.health_optimal) else getString(CoreR.string.health_critical)
        healthStatusText.text = "$statusLabel: $statusValue"
    }

    private fun setupInteractions() {
        val searchBar = findViewById<EditText>(R.id.search_tabs_bar)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim().lowercase()
                val currentTabs = tabManagerViewModel.liveTabs.value?.filter { it.isIncognito == isIncognitoMode } ?: emptyList()
                tabAdapter.submitList(if (query.isEmpty()) currentTabs else currentTabs.filter { it.title.lowercase().contains(query) })
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        findViewById<FloatingActionButton>(R.id.fab_add_tab).setOnClickListener {
            val intent = Intent(this, WebViewActivity::class.java).apply {
                putExtra("extra_new_tab", true)
                putExtra(EXTRA_INCOGNITO, isIncognitoMode)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        findViewById<ImageView>(R.id.icon_close).setOnClickListener {
            finish()
        }
    }
}
