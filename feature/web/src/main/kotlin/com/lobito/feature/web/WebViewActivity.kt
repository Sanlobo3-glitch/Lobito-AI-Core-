package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import android.view.*
import android.view.animation.AccelerateInterpolator
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.drawerlayout.widget.DrawerLayout
import androidx.activity.viewModels
import androidx.lifecycle.ViewModelProvider
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.database.BlockedDomainDao
import com.lobito.core.database.BlockedDomainEntity
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.LobitoTelemetryManager
import com.lobito.feature.chat.VoiceCallActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

@AndroidEntryPoint
class WebViewActivity : BaseActivity(), WebHandler {

    companion object {
        const val EXTRA_URL            = "EXTRA_URL"
        const val EXTRA_INCOGNITO      = "EXTRA_INCOGNITO"
        const val EXTRA_TAB_ID         = "EXTRA_TAB_ID"
        const val EXTRA_SILENT_MODE    = "EXTRA_SILENT_MODE"
        const val EXTRA_ORIGINAL_QUERY = "EXTRA_ORIGINAL_QUERY"
        const val TAG                  = "WebViewActivity"
        const val THEME_DAY            = 0
        const val THEME_NIGHT          = 1
        const val THEME_DEFAULT        = 2
        const val LOBITO_HOME_URL      = "file:///android_asset/pages/home.html"
    }

    private val tabViewModel: TabManagerViewModel by viewModels()

    // ── Controllers ──────────────────────────────────────
    private lateinit var actionController:   WebActionController
    private lateinit var profileController:  WebProfileController
    private lateinit var securityController: WebSecurityController
    private lateinit var tabController: WebTabController
    private lateinit var pageLoadController: WebPageLoadController
    private val currentWebView: WebView? get() = tabController.currentWebView

    private var isIncognito       = false
    private var currentThemeMode  = THEME_DEFAULT
    private var isSilentMode      = false
    private var originalQuery: String? = null
    private var lastFailedUrl: String? = null
    private var isFullScreen      = false
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private lateinit var drawerLayout:        DrawerLayout
    private lateinit var webViewContainer:    FrameLayout
    private lateinit var addressBar:          EditText
    private lateinit var progressContainer:   View
    private lateinit var progressFill:        View
    private lateinit var progressShield:      ImageView
    private lateinit var bottomNav:           BottomNavigationView
    private lateinit var bottomContainer:     View
    private lateinit var systemNavSpacer:     View
    private lateinit var navigationView:      NavigationView
    private lateinit var fabDownloadContainer: FrameLayout
    private lateinit var fabDownloadButton:   FloatingActionButton
    private lateinit var fabProgressBar:      CircularProgressIndicator
    private var swipeRefresh: SwipeRefreshLayout? = null

    private lateinit var adBlocker:            AdBlocker
    private lateinit var offlineManager:       OfflineManager
    private lateinit var contextExtractor:     WebContextExtractor
    private lateinit var accessibilityEnhancer: AccessibilityEnhancer
    private lateinit var telemetry:            LobitoTelemetryManager

    private var tvBlockedCount: TextView? = null
    private var containerProtection: View? = null
    private var blockedCount = 0
    private val blockedDomainsList = mutableListOf<String>()
    private var isBarsVisible = true
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var photoUri: Uri? = null
    private var isSelectingForProfile = false

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data: Intent? = result.data
            val results = when {
                data?.clipData != null    -> Array(data.clipData!!.itemCount) { i -> data.clipData!!.getItemAt(i).uri }
                data?.data != null        -> arrayOf(data.data!!)
                data?.dataString != null  -> arrayOf(Uri.parse(data.dataString))
                else                      -> null
            }
            filePathCallback?.onReceiveValue(results)
            LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "file_picker", "success")
        } else {
            filePathCallback?.onReceiveValue(null)
        }
        filePathCallback = null
    }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { handleProfileImage(it) }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            photoUri?.let { handleProfileImage(it) }
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        Log.d(TAG, "Permisos actualizados: $it")
    }

    private lateinit var connectivityManager: ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread {
                val url = currentWebView?.url
                if (url != null && url.contains("error_404.html") && lastFailedUrl != null) {
                    currentWebView?.loadUrl(lastFailedUrl!!)
                    LobitoOverlayManager.showTimedMessage(
                        this@WebViewActivity, getString(CoreR.string.protection_conn_restored)
                    )
                }
                LobitoSensorManagerWeb.track(
                    LobitoSensorManagerWeb.EventType.NETWORK_SECURITY, "network_status", "available"
                )
            }
        }
        override fun onLost(network: Network) {
            LobitoSensorManagerWeb.track(
                LobitoSensorManagerWeb.EventType.NETWORK_SECURITY, "network_status", "lost"
            )
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        isIncognito     = intent.getBooleanExtra(EXTRA_INCOGNITO, false)
        isSilentMode    = intent.getBooleanExtra(EXTRA_SILENT_MODE, false)
        originalQuery   = intent.getStringExtra(EXTRA_ORIGINAL_QUERY)
        val prefs       = PreferenceManager.getDefaultSharedPreferences(this)
        currentThemeMode = prefs.getInt("pref_lobito_theme", THEME_DEFAULT)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_web_view)

        if (isSilentMode) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            )
            window.attributes.alpha = 0.0f
        }

        telemetry            = LobitoTelemetryManager(this)
        adBlocker            = AdBlocker(this)
        offlineManager       = OfflineManager(this)
        contextExtractor     = WebContextExtractor()
        accessibilityEnhancer = AccessibilityEnhancer(this)
        connectivityManager  = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        // ViewModel inyectado por Hilt
        initViews()
        tabController = WebTabController(
            activity              = this,
            container             = webViewContainer,
            tabViewModel          = tabViewModel,
            adBlocker             = adBlocker,
            offlineManager        = offlineManager,
            contextExtractor      = contextExtractor,
            accessibilityEnhancer = accessibilityEnhancer,
            isIncognito           = { isIncognito },
            getSwipeRefresh       = { swipeRefresh },
            toggleBars            = { show -> toggleBars(show) },
            applyTheme            = { wv -> applyThemeToWebView(wv) },
        )
        pageLoadController = WebPageLoadController(
            activity            = this,
            telemetry           = telemetry,
            tabViewModel        = tabViewModel,
            progressContainer   = progressContainer,
            progressFill        = progressFill,
            progressShield      = progressShield,
            addressBar          = addressBar,
            isIncognito         = { isIncognito },
            isSilentMode        = isSilentMode,
            homeUrl             = LOBITO_HOME_URL,
            onCaptureScreenshot = { wv -> tabController.captureScreenshot(wv) }
        )
        actionController  = WebActionController(this, drawerLayout) { currentWebView }
        profileController = WebProfileController(this) { currentWebView?.reload() }
        securityController = WebSecurityController(this,
            { tvBlockedCount }) { count -> blockedCount = count }
        contextMenuController  = WebContextMenuController(this, tabViewModel) { isIncognito }
        downloadFabController  = WebDownloadFabController(this, fabDownloadContainer, fabDownloadButton, fabProgressBar)
        intelligenceController = WebIntelligenceController(this) { query ->
            runOnUiThread { navigateToUrl(query); addressBar.setText(query) }
        }
        setupBottomNavigation()
        setupDrawer()
        downloadFabController.setup()
        tabController.observe()
        handleIntent(intent)
        registerNetworkMonitoring()

        LobitoSensorManagerWeb.track(
            LobitoSensorManagerWeb.EventType.UI_INTERACTION, "lifecycle", "WebViewActivity_Created"
        )

        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    override fun onResume() {
        super.onResume()
        val name = ProfileBridge.getUserFirstName(this) ?: getString(CoreR.string.user_default)
        addressBar.hint = getString(CoreR.string.address_bar_hint, name)
        if (currentWebView?.url == LOBITO_HOME_URL) currentWebView?.reload()
        LobitoSensorManagerWeb.track(
            LobitoSensorManagerWeb.EventType.UI_INTERACTION, "lifecycle", "WebViewActivity_Resumed"
        )
    }

    override fun onPause() {
        super.onPause()
        tabViewModel.saveTabsState()
    }

    override fun onDestroy() {
        tabViewModel.saveTabsState()
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {
            Log.w(TAG, "networkCallback error: ${e.message}")
        }
        tabController.allWebViews().forEach { it.stopLoading(); it.destroy() }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    // ─────────────────────────────────────────────────────────────
    // INIT VIEWS
    // ─────────────────────────────────────────────────────────────
    private fun initViews() {
        bindViews()
    }

    private fun bindViews() {
        drawerLayout        = findViewById(R.id.drawer_layout)
        webViewContainer    = findViewById(R.id.web_view_container)
        addressBar          = findViewById(R.id.et_url)
        progressContainer   = findViewById(R.id.lobito_progress_container)
        progressFill        = findViewById(R.id.lobito_progress_fill)
        progressShield      = findViewById(R.id.lobito_running_icon)
        bottomNav           = findViewById(R.id.bottom_nav_web)
        bottomContainer     = findViewById(R.id.bottom_container_web)
        systemNavSpacer     = findViewById(R.id.system_nav_spacer_web)
        navigationView      = findViewById(R.id.nav_view)
        fabDownloadContainer = findViewById(R.id.layout_fab_progress_container)
        fabDownloadButton   = findViewById(R.id.fab_downloads)
        fabProgressBar      = findViewById(R.id.fab_progress_bar)
        tvBlockedCount      = findViewById(R.id.tv_blocked_count)
        containerProtection = findViewById(R.id.container_protection)

        ViewCompat.setOnApplyWindowInsetsListener(bottomContainer) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            systemNavSpacer.updateLayoutParams { height = systemBars.bottom }
            insets
        }

        addressBar.apply {
            isLongClickable = true
            setTextIsSelectable(true)
            setSelectAllOnFocus(true)
            setOnClickListener { openIntelligenceSearch() }
            setOnFocusChangeListener { _, hasFocus -> if (hasFocus) openIntelligenceSearch() }
            hint = getString(CoreR.string.address_bar_hint,
                ProfileBridge.getUserFirstName(this@WebViewActivity) ?: getString(CoreR.string.user_default))
        }

        addressBar.setOnEditorActionListener { _, actionId, event ->
            val isGo = actionId == EditorInfo.IME_ACTION_GO ||
                       actionId == EditorInfo.IME_ACTION_SEARCH ||
                       actionId == EditorInfo.IME_ACTION_DONE ||
                       (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isGo) { processUrlInput(); true } else false
        }

        findViewById<View>(R.id.btn_new_tab)?.setOnClickListener {
            currentWebView?.loadUrl(LOBITO_HOME_URL)
            addressBar.setText("")
            addressBar.clearFocus()
            hideSoftKeyboard()
        }

        findViewById<View>(R.id.btn_home)?.setOnClickListener {
            startActivity(
                Intent().setClassName(packageName, "${packageName}.MainActivity").apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
        }

        swipeRefresh = SwipeRefreshLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            setColorSchemeColors(Color.CYAN)
            setOnRefreshListener {
                currentWebView?.reload()
                isRefreshing = false
                LobitoSensorManagerWeb.track(
                    LobitoSensorManagerWeb.EventType.UI_INTERACTION, "swipe_refresh", "triggered"
                )
            }
        }

        val parent = webViewContainer.parent as ViewGroup
        val index  = parent.indexOfChild(webViewContainer)
        parent.removeView(webViewContainer)
        swipeRefresh?.addView(webViewContainer)
        parent.addView(swipeRefresh, index)

        bottomNav.elevation        = 0f
        bottomNav.itemIconTintList = ColorStateList.valueOf(Color.WHITE)
        bottomNav.itemTextColor    = ColorStateList.valueOf(Color.WHITE)

        if (isSilentMode) bottomContainer.visibility = View.GONE

        containerProtection?.setOnClickListener {
            // Leer siempre de la DB — blockedCount y blockedDomainsList pueden estar desactualizados
            lifecycleScope.launch(Dispatchers.IO) {
                val dao      = LobitoDatabase.getDatabase(this@WebViewActivity).blockedDomainDao()
                val entities = dao.getAll()
                val domains  = ArrayList(entities.map { it.domain })
                val count    = entities.size
                withContext(Dispatchers.Main) {
                            ProtectionMenuBottomSheet(
                                blockedCount   = count,
                                blockedDomains = domains,
                                onReset = {
                                    blockedCount = 0
                                    blockedDomainsList.clear()
                                    updateBlockedBadge()
                                    currentWebView?.reload()
                                },
                                onViewAll = {
                                    startActivity(
                                        android.content.Intent().apply {
                                            setClassName(packageName, "com.lobito.feature.web.ProtectionManagerActivity")
                                        }
                                    )
                                }
                            ).show(supportFragmentManager, "protection_menu")
                    LobitoSensorManagerWeb.track(
                        LobitoSensorManagerWeb.EventType.UI_INTERACTION, "protection_menu_open", count
                    )
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // INTELLIGENCE SEARCH OVERLAY
    // ─────────────────────────────────────────────────────────────
    private fun openIntelligenceSearch() {
        intelligenceController.open()
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "intelligence_search", "opened")
    }

    private fun closeIntelligenceSearch() = intelligenceController.close()

    // ─────────────────────────────────────────────────────────────
    // DRAWER
    // ─────────────────────────────────────────────────────────────
    private fun setupDrawer() {
        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(
                        Intent().setClassName("com.lobito.app", "com.lobito.app.MainActivity").apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                    )
                    finish()
                }
                R.id.nav_new_tab      -> tabViewModel.addNewTab(LOBITO_HOME_URL, isIncognito)
                R.id.nav_incognito    -> tabViewModel.addNewTab("file:///android_asset/pages/incognito.html", true)
                R.id.nav_add_bookmark -> addCurrentToBookmarks()
                R.id.nav_bookmarks    -> startActivity(
                    Intent(this, BookmarkActivity::class.java).apply { putExtra("EXTRA_LIST_TYPE", "favorites") }
                )
                R.id.nav_history   -> startActivity(Intent(this, HistoryActivity::class.java))
                R.id.nav_downloads -> startActivity(Intent(this, DownloadActivity::class.java))
                R.id.nav_share        -> shareUrl()
                R.id.nav_print        -> printPage()
                R.id.nav_reader_mode  -> injectReader()
                R.id.nav_desktop_site -> toggleDesktop(item)
                R.id.nav_pip_mode     -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    android.os.Handler(android.os.Looper.getMainLooper())
                        .postDelayed({ enterPipMode() }, 450)
                }
                R.id.theme_day     -> updateThemeSelection(THEME_DAY)
                R.id.theme_night   -> updateThemeSelection(THEME_NIGHT)
                R.id.theme_default -> updateThemeSelection(THEME_DEFAULT)
                R.id.nav_settings  -> {
                    try {
                        startActivity(
                            Intent().setClassName(packageName, "com.lobito.core.ui.SettingsActivity")
                        )
                    } catch (e: Exception) {
                        Toast.makeText(this, "⚠️ Ajustes no disponibles", Toast.LENGTH_SHORT).show()
                    }
                }
                R.id.nav_panic_mode -> lifecycleScope.launch { PanicMode.executeFullWipe(this@WebViewActivity) }
                R.id.nav_ai_chat    -> openAiChat()
                R.id.nav_voice_call -> openVoiceCall()
            }
            val keepOpen = setOf(
                R.id.theme_day, R.id.theme_night, R.id.theme_default,
                R.id.nav_desktop_site, R.id.nav_add_bookmark
            )
            if (item.itemId !in keepOpen) drawerLayout.closeDrawer(GravityCompat.START)
            LobitoSensorManagerWeb.track(
                LobitoSensorManagerWeb.EventType.UI_INTERACTION, "drawer_item_click", item.title.toString()
            )
            true
        }
    }

    // ─────────────────────────────────────────────────────────────
    // INTENT / NAVIGATION
    // ─────────────────────────────────────────────────────────────
    private fun handleIntent(intent: Intent) {
        val tabId       = intent.getStringExtra(EXTRA_TAB_ID)
        val incomingUrl = intent.getStringExtra(EXTRA_URL)
        when {
            incomingUrl == "LOAD_LAST_SESSION" -> {
                val lastTab = tabViewModel.activeTab.value
                if (lastTab != null) tabController.switchToTab(lastTab)
                else tabViewModel.addNewTab(LOBITO_HOME_URL, isIncognito)
            }
            tabId != null               -> tabViewModel.setActiveTab(tabId)
            !incomingUrl.isNullOrEmpty()-> tabViewModel.addNewTab(incomingUrl, isIncognito)
            tabViewModel.activeTab.value == null -> {
                val startUrl = if (isIncognito) "file:///android_asset/pages/incognito.html" else LOBITO_HOME_URL
                tabViewModel.addNewTab(startUrl, isIncognito)
            }
        }
    }

    private fun navigateToUrl(input: String) {
        val url = UrlUtils.formatUrl(input, this)
        currentWebView?.loadUrl(url)
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "url_navigation", url)
    }

    private fun processUrlInput() {
        val input = addressBar.text.toString()
        if (input.isNotBlank()) {
            navigateToUrl(input)
            addressBar.clearFocus()
            hideSoftKeyboard()
        }
    }

    // ─────────────────────────────────────────────────────────────
    // WEBVIEW CREATION / TAB MANAGEMENT
    // ─────────────────────────────────────────────────────────────






    fun evictTabFromCache(tabId: String) = tabController.evict(tabId)

    // ─────────────────────────────────────────────────────────────
    // UI HELPERS
    // ─────────────────────────────────────────────────────────────
    private fun toggleBars(show: Boolean) {
        if (isBarsVisible == show || isInPictureInPictureMode || isFullScreen || isSilentMode) return
        isBarsVisible = show
        val translation = if (show) 0f else bottomContainer.height.toFloat()
        bottomContainer.animate().translationY(translation)
            .setInterpolator(if (show) DecelerateInterpolator() else AccelerateInterpolator())
            .setDuration(300).start()
    }

    private fun setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_back    -> { if (currentWebView?.canGoBack()    == true) currentWebView?.goBack();    true }
                R.id.nav_forward -> { if (currentWebView?.canGoForward() == true) currentWebView?.goForward(); true }
                R.id.nav_ai_chat -> { showControlCenter(); true }
                R.id.nav_tabs    -> { openTabManager(); true }
                R.id.nav_menu    -> { drawerLayout.openDrawer(GravityCompat.START); true }
                else             -> false
            }
        }
    }

    internal fun applyIncognitoUI(enabled: Boolean) {
        if (isSilentMode) return
        val color = if (enabled) Color.parseColor("#2B2B2B") else Color.parseColor("#00122e")
        bottomContainer.setBackgroundColor(color)
        window.statusBarColor   = color
        window.navigationBarColor = color
        addressBar.setTextColor(Color.WHITE)
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "incognito_ui", enabled)
    }

    private fun updateThemeSelection(mode: Int) {
        currentThemeMode = mode
        PreferenceManager.getDefaultSharedPreferences(this).edit().putInt("pref_lobito_theme", mode).apply()
        when (mode) {
            THEME_DAY     -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            THEME_NIGHT   -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            THEME_DEFAULT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
        tabController.allWebViews().forEach { applyThemeToWebView(it) }
        currentWebView?.reload()
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "theme_change", mode)
    }

    private fun applyThemeToWebView(webView: WebView) {
        DarkModeInjector.applyTheme(webView, currentThemeMode)
    }

    private fun registerNetworkMonitoring() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        connectivityManager.registerNetworkCallback(request, networkCallback)
    }

    // ─────────────────────────────────────────────────────────────
    // DOWNLOAD FAB
    // ─────────────────────────────────────────────────────────────
    private lateinit var contextMenuController: WebContextMenuController
    private lateinit var downloadFabController: WebDownloadFabController
    private lateinit var intelligenceController: WebIntelligenceController





    // ─────────────────────────────────────────────────────────────
    // BOOKMARKS
    // ─────────────────────────────────────────────────────────────
    private fun addCurrentToBookmarks() {
        val url   = currentWebView?.url ?: return
        val title = currentWebView?.title ?: url
        if (url.startsWith("file:///")) return
        lifecycleScope.launch(Dispatchers.IO) {
            val repo = BookmarkRepository(this@WebViewActivity)
            if (repo.isBookmarked(url)) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WebViewActivity, getString(CoreR.string.bookmark_already_exists), Toast.LENGTH_SHORT).show()
                }
            } else {
                repo.addBookmark(url, title)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WebViewActivity, getString(CoreR.string.bookmark_saved), Toast.LENGTH_SHORT).show()
                }
                LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "bookmark_added", url)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // WebHandler OVERRIDES
    // ─────────────────────────────────────────────────────────────
    override fun handlePageLoadStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        pageLoadController.onPageLoadStarted(view, url)
        setLoadingProgress(true)
        updateUrlBar(url ?: "")
        if (!isSilentMode && url != null && url != LOBITO_HOME_URL) {
            LobitoOverlayManager.startStreaming(
                this, getString(CoreR.string.overlay_navigating_to, Uri.parse(url).host ?: "")
            )
        }
        if (!isIncognito && url != null && !url.startsWith("file:///") && !url.contains("error_404.html")) {
            val title = view?.title ?: url
            lifecycleScope.launch(Dispatchers.IO) {
                HistoryRepository(this@WebViewActivity).addToHistory(url, title, isIncognito)
            }
        }
        LobitoSensorManagerWeb.track(
            LobitoSensorManagerWeb.EventType.NETWORK_SECURITY, "page_load_started", url ?: "unknown"
        )
    }

    override fun handlePageLoadFinished(view: WebView?, url: String?) =
        pageLoadController.onPageLoadFinished(view, url)

    override fun updateUrlBar(url: String) = pageLoadController.updateUrlBar(url)

    override fun setLoadingProgress(isLoading: Boolean) = pageLoadController.setLoadingProgress(isLoading)

    override fun onProgressChanged(p: Int) = pageLoadController.onProgressChanged(p)

    override fun updateCurrentTabTitle(t: String) =
        pageLoadController.onUpdateCurrentTabTitle(t, currentWebView?.url ?: "")

    override fun updateCurrentTabFavicon(f: Bitmap?) =
        pageLoadController.onUpdateCurrentTabFavicon(f, currentWebView?.url ?: "", currentWebView?.tag as? String)

    override fun openAiPanel(c: String) {
        AiAssistantWeb.showIntelligencePanel(this, c)
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.AI_PERFORMANCE, "web_analysis", "panel_opened")
    }

    override fun onBlockedCountChanged(count: Int, domains: List<String>) {
        runOnUiThread {
            blockedCount = count
            blockedDomainsList.clear()
            blockedDomainsList.addAll(domains)
            updateBlockedBadge()
        }
    }

    override fun handleBackPress(): Boolean =
        currentWebView?.canGoBack()?.also { currentWebView?.goBack() } ?: false

    override fun shouldOverrideUrl(u: String): Boolean {
        val host = try {
            java.net.URI(u).host?.lowercase()?.removePrefix("www.") ?: ""
        } catch (e: Exception) { "" }
        if (host.isEmpty()) return false
        lifecycleScope.launch(Dispatchers.IO) {
            val isBlocked = try {
                LobitoDatabase.getDatabase(this@WebViewActivity)
                    .blockedDomainDao().getByDomain(host) != null
            } catch (e: Exception) { false }
            if (isBlocked) {
                withContext(Dispatchers.Main) {
                    currentWebView?.stopLoading()
                    currentWebView?.loadUrl("file:///android_asset/errors/error_404.html")
                    Toast.makeText(this@WebViewActivity, "🚫 Bloqueado: $host", Toast.LENGTH_SHORT).show()
                }
            }
        }
        return false
    }

    override fun stopRefreshing() { currentWebView?.stopLoading() }
    override fun requestPermissions(r: PermissionRequest) { r.grant(r.resources) }
    override fun requestGeolocationPermission(o: String, c: GeolocationPermissions.Callback) {
        c.invoke(o, true, false)
    }

    override fun openFileChooser(callback: ValueCallback<Array<Uri>>?) {
        filePathCallback = callback
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        fileChooserLauncher.launch(Intent.createChooser(intent, getString(CoreR.string.file_chooser_title)))
    }

    override fun handleFullScreenEnter(view: View, callback: WebChromeClient.CustomViewCallback) {
        isFullScreen        = true
        customView          = view
        customViewCallback  = callback
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "fullscreen", "entered")
    }

    override fun handleFullScreenExit() {
        isFullScreen = false
        customViewCallback?.onCustomViewHidden()
        customView = null
    }

    // ─────────────────────────────────────────────────────────────
    // AD BLOCKING
    // ─────────────────────────────────────────────────────────────
    fun updateBlockedBadge() { securityController.updateBlockedBadge() }

    fun addBlockedDomain(host: String) { securityController.addBlockedDomain(host) }

    private fun learnAndSaveBlockedDomain(host: String) { /* delegado a WebSecurityController */ }




    // ─────────────────────────────────────────────────────────────
    // CONTROL CENTER / AI PANEL
    // ─────────────────────────────────────────────────────────────
    private fun showControlCenter() {
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val view   = layoutInflater.inflate(R.layout.dialog_control_center, null)
        // Siempre leer de la DB — blockedCount puede estar desactualizado
        val tvCount = view.findViewById<TextView>(R.id.tv_blocked_count)
        lifecycleScope.launch(Dispatchers.IO) {
            val realCount = com.lobito.core.database.LobitoDatabase
                .getDatabase(this@WebViewActivity).blockedDomainDao().getAll().size
            withContext(Dispatchers.Main) {
                tvCount?.text       = if (realCount > 99) "99+" else realCount.toString()
                tvCount?.visibility = if (realCount > 0) View.VISIBLE else View.GONE
                blockedCount = realCount // mantener sincronizado
            }
        }
        view.findViewById<LinearLayout>(R.id.btn_open_chat).setOnClickListener  { openAiChat();    dialog.dismiss() }
        view.findViewById<LinearLayout>(R.id.btn_voice_call).setOnClickListener { openVoiceCall(); dialog.dismiss() }
        view.findViewById<LinearLayout>(R.id.btn_lai_analysis).setOnClickListener {
            dialog.dismiss()
            LobitoOverlayManager.showTimedMessage(this, getString(CoreR.string.ai_analyzing_page), 2000)
            currentWebView?.evaluateJavascript("(function(){ return document.body.innerText || ''; })();") { result ->
                val pageText = result?.trim('"')?.replace("\\n", " ")?.take(4000) ?: ""
                val content  = "Página: ${currentWebView?.title ?: ""}\nURL: ${currentWebView?.url ?: ""}\n\n$pageText"
                AiAssistantDialog(this@WebViewActivity, content).show()
            }
        }
        dialog.setContentView(view)
        dialog.show()
        LobitoSensorManagerWeb.track(LobitoSensorManagerWeb.EventType.UI_INTERACTION, "control_center", "opened")
    }

    // ─────────────────────────────────────────────────────────────
    // DESKTOP / SHARE / PRINT ✅ / READER / PiP ✅
    // ─────────────────────────────────────────────────────────────
    private fun toggleDesktop(item: MenuItem) {
        currentWebView?.settings?.apply {
            val isDesktop = userAgentString?.contains("Windows NT") == true
            userAgentString = if (isDesktop) null
                else "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36"
            item.title = if (isDesktop) getString(CoreR.string.menu_desktop_mode) else getString(CoreR.string.menu_mobile_mode)
            currentWebView?.reload()
        }
    }

    private fun shareUrl() { actionController.shareUrl() }

    private fun printPage() { actionController.printPage() }


    private fun injectReader() { actionController.injectReader() }

    private fun enterPipMode() { actionController.enterPipMode() }

    // ─────────────────────────────────────────────────────────────
    // CONTEXT MENU (long-press)
    // ─────────────────────────────────────────────────────────────
    override fun onCreateContextMenu(
        menu: android.view.ContextMenu?, v: View?,
        menuInfo: android.view.ContextMenu.ContextMenuInfo?
    ) {
        super.onCreateContextMenu(menu, v, menuInfo)
        contextMenuController.handleContextMenu(v)
    }





    // ─────────────────────────────────────────────────────────────
    // BACK / PiP LIFECYCLE
    // ─────────────────────────────────────────────────────────────
    override fun onBackPressed() {
        when {
            intelligenceController.isOpen()                     -> closeIntelligenceSearch()
            isFullScreen                                        -> handleFullScreenExit()
            drawerLayout.isDrawerOpen(GravityCompat.START)     -> drawerLayout.closeDrawer(GravityCompat.START)
            currentWebView?.canGoBack() == true                 -> currentWebView?.goBack()
            else                                                -> super.onBackPressed()
        }
    }

    override fun onUserLeaveHint() {
        if (!isFullScreen) {
            try { enterPipMode() } catch (e: Exception) {
                Log.w(TAG, "PiP not supported: ${e.message}")
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPip: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPip, newConfig)
        bottomContainer.visibility = if (isInPip) View.GONE else View.VISIBLE
    }

    // ─────────────────────────────────────────────────────────────
    // PROFILE
    // ─────────────────────────────────────────────────────────────
    fun showEditNameDialog() { profileController.showEditNameDialog() }

    fun showProfileImageOptions() { profileController.showProfileImageOptions(pickImageLauncher, takePictureLauncher) }


    private fun handleProfileImage(uri: Uri) { profileController.handleProfileImage(uri) }


    private fun openLobitoCamera() { profileController.openCamera(takePictureLauncher) }


    // ─────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────
    private fun openAiChat()    { startActivity(Intent().setClassName("com.lobito.app", "com.lobito.feature.chat.AIChatActivity")) }
    private fun openVoiceCall() { startActivity(Intent(this, VoiceCallActivity::class.java)) }
    private fun openTabManager(){ startActivity(Intent(this, TabManagerActivity::class.java)) }
    private fun hideSoftKeyboard() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(addressBar.windowToken, 0)
    }
    private fun downloadImage(url: String) { actionController.downloadImage(url) }
}
