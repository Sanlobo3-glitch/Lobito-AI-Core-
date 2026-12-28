package com.lobito.feature.chat

import android.content.Intent
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import com.lobito.core.utils.LocaleHelper

class ChatDrawerController(
    private val activity: AppCompatActivity,
    private val drawerLayout: DrawerLayout,
    private val welcomeContainer: View,
    private val historyAdapter: ChatHistoryAdapter,
    private val onNewSession: () -> Unit
) {
    private lateinit var projectAdapter: ProjectAdapter
    private var projectsExpanded = true

    fun setupAll() {
        val nav = activity.findViewById<NavigationView>(R.id.nav_view) ?: return
        setupConversationSearch(nav)
        setupProjectsSection(nav)
        setupHistoryDrawer(nav)
        setupThemeInDrawer(nav)
        setupLanguageInDrawer(nav)
    }

    private fun setupConversationSearch(nav: NavigationView) {
        val hdr      = nav.getHeaderView(0) ?: return
        val etSearch = hdr.findViewById<EditText>(R.id.et_search_conversations) ?: return
        val btnClear = hdr.findViewById<View>(R.id.btn_clear_search) ?: return

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnClear.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                historyAdapter.filter(query)
            }
        })
        btnClear.setOnClickListener { etSearch.setText(""); etSearch.clearFocus() }
    }

    private fun setupProjectsSection(nav: NavigationView) {
        val hdr            = nav.getHeaderView(0) ?: return
        val headerProjects = hdr.findViewById<View>(R.id.header_projects) ?: return
        val rvProjects     = hdr.findViewById<RecyclerView>(R.id.rv_projects) ?: return
        val chevron        = hdr.findViewById<android.widget.ImageView>(R.id.ic_projects_chevron) ?: return
        val btnAdd         = hdr.findViewById<View>(R.id.btn_add_project) ?: return
        val tvEmpty        = hdr.findViewById<TextView>(R.id.tv_no_projects) ?: return

        projectAdapter = ProjectAdapter(mutableListOf(),
            onClick = { project ->
                historyAdapter.filter(project.name)
                hdr.findViewById<EditText>(R.id.et_search_conversations)?.setText(project.name)
                drawerLayout.closeDrawer(GravityCompat.START)
                LobitoOverlayManager.showTimedMessage(activity, "📁 ${project.name}", 1800)
            },
            onDelete = { project ->
                AlertDialog.Builder(activity)
                    .setTitle("Eliminar proyecto")
                    .setMessage("¿Eliminar \"${project.name}\"?")
                    .setPositiveButton("Eliminar") { _, _ ->
                        ProjectStore.delete(activity, project.id)
                        refreshProjects(rvProjects, tvEmpty)
                    }.setNegativeButton("Cancelar", null).show()
            }
        )
        rvProjects.layoutManager = LinearLayoutManager(activity)
        rvProjects.adapter = projectAdapter
        refreshProjects(rvProjects, tvEmpty)

        headerProjects.setOnClickListener {
            projectsExpanded = !projectsExpanded
            val to = if (projectsExpanded) 0f else -90f
            chevron.animate().rotation(to).setDuration(200).start()
            rvProjects.visibility = if (projectsExpanded) View.VISIBLE else View.GONE
            tvEmpty.visibility    = if (projectsExpanded && projectAdapter.itemCount == 0) View.VISIBLE else View.GONE
        }

        btnAdd.setOnClickListener {
            val input = EditText(activity).apply { hint = "Nombre del proyecto"; setTextColor(Color.WHITE) }
            AlertDialog.Builder(activity).setTitle("📁 Nuevo Proyecto").setView(input)
                .setPositiveButton("Crear") { _, _ ->
                    val name = input.text.toString().trim()
                    if (name.isNotEmpty()) {
                        ProjectStore.save(activity, name)
                        refreshProjects(rvProjects, tvEmpty)
                    }
                }.show()
        }
    }

    fun refreshProjects() {
        val nav     = activity.findViewById<NavigationView>(R.id.nav_view) ?: return
        val hdr     = nav.getHeaderView(0) ?: return
        val rv      = hdr.findViewById<RecyclerView>(R.id.rv_projects) ?: return
        val tvEmpty = hdr.findViewById<TextView>(R.id.tv_no_projects) ?: return
        refreshProjects(rv, tvEmpty)
    }

    private fun refreshProjects(rv: RecyclerView, tvEmpty: TextView) {
        val list = ProjectStore.getAll(activity)
        if (::projectAdapter.isInitialized) projectAdapter.update(list)
        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        rv.visibility      = if (list.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun setupHistoryDrawer(nav: NavigationView) {
        val hdr = nav.getHeaderView(0) ?: return
        hdr.findViewById<View>(R.id.btn_reset_ai_chat)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onNewSession()
            welcomeContainer.visibility = View.VISIBLE
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        hdr.findViewById<TextView>(R.id.tv_model_badge_drawer)?.text = "Adaptativo"
        hdr.findViewById<View>(R.id.btn_edit_profile_drawer)?.setOnClickListener {
            activity.startActivity(
                Intent().setClassName(activity.packageName, "com.lobito.core.ui.SettingsActivity")
            )
        }
        val rv = hdr.findViewById<RecyclerView>(R.id.history_recyclerview) ?: return
        rv.layoutManager = LinearLayoutManager(activity)
        rv.adapter = historyAdapter
    }

    private fun setupThemeInDrawer(nav: NavigationView) {
        val hdr = nav.getHeaderView(0) ?: return
        hdr.findViewById<ImageButton>(R.id.btn_theme_light)?.setOnClickListener {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
        hdr.findViewById<ImageButton>(R.id.btn_theme_dark)?.setOnClickListener {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }

    private fun setupLanguageInDrawer(nav: NavigationView) {
        val hdr         = nav.getHeaderView(0) ?: return
        val currentCode = LocaleHelper.getLanguage(activity)
        hdr.findViewById<TextView>(R.id.txt_current_language_drawer)?.text = currentCode.uppercase()
        hdr.findViewById<View>(R.id.btn_language_drawer)?.setOnClickListener {
            val langs = LocaleHelper.SUPPORTED_LANGUAGES
            val items = langs.map { it.nativeName }.toTypedArray()
            AlertDialog.Builder(activity).setItems(items) { _, w ->
                LocaleHelper.setLocale(activity, langs[w].code)
                activity.finish()
                activity.startActivity(activity.intent)
            }.show()
        }
    }
}
