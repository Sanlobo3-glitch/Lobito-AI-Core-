package com.lobito.feature.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsetsController
import android.webkit.WebView
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.lobito.core.utils.LocaleHelper
import com.lobito.core.utils.ProfileManager
import com.lobito.core.utils.IntelligenceParser
import com.lobito.core.database.ChatMessage
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.image.glide.GlideImagesPlugin
import kotlinx.coroutines.flow.collectLatest
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File

@AndroidEntryPoint
class AIChatActivity : com.lobito.core.ui.BaseActivity(), android.speech.tts.TextToSpeech.OnInitListener {

    private val viewModel: AIChatViewModel by viewModels()
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var selectedFileAdapter: SelectedFileAdapter
    private lateinit var historyAdapter: ChatHistoryAdapter
    private lateinit var markwon: Markwon
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var inputEditText: EditText
    private lateinit var extraActionsContainer: View
    private lateinit var rvSelectedFiles: RecyclerView
    private lateinit var welcomeContainer: View
    private lateinit var ghostWebView: WebView
    private lateinit var cardGhostMonitor: MaterialCardView
    private lateinit var btnModelSelector: Button

    // ── Controllers ──────────────────────────────────────
    private lateinit var animController:  ChatAnimationController
    private lateinit var voiceController: ChatVoiceController
    private lateinit var ghostController:  ChatGhostController
    private lateinit var drawerController: ChatDrawerController
    private lateinit var profileController: ChatProfileController

    private var isGemini3Active    = false
    private var isGemini3Pending   = false
    private var isWebSearchPending = false
    private var pendingUserText    = ""





    private var photoFile: File? = null
    
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            photoFile?.let { f ->
                if (f.exists() && f.length() > 0) {
                    val uri = FileProvider.getUriForFile(this, "$packageName.provider", f)
                    viewModel.addSelectedFile(uri)
                }
            }
        }
    }
    
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris?.take(10)?.forEach { uri ->
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            viewModel.addSelectedFile(uri)
        }
    }
    
    private val docLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            val uris = mutableListOf<Uri>()
            data.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
            } ?: data.data?.let { uris.add(it) }
            uris.forEach { uri ->
                runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                viewModel.addSelectedFile(uri)
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_chat)
        runCatching { LobitoSensorManager.init(this) }
        setupSystemBars()

        markwon = Markwon.builder(this)
            .usePlugin(TablePlugin.create(this))
            .usePlugin(GlideImagesPlugin.create(this))
            .usePlugin(LobitoCodePlugin(this))
            .build()

        drawerLayout          = findViewById(R.id.drawer_layout)
        inputEditText         = findViewById(R.id.chat_input)
        extraActionsContainer = findViewById(R.id.extra_actions_container)
        rvSelectedFiles       = findViewById(R.id.rv_selected_files)
        welcomeContainer      = findViewById(R.id.welcome_container)
        ghostWebView          = findViewById(R.id.ghost_webview)
        cardGhostMonitor      = findViewById(R.id.card_ghost_monitor)
        btnModelSelector      = findViewById(R.id.btn_model_selector)

        initAdapters()
        // ViewModel inyectado por Hilt
        observeViewModel()

        // ── Inicializar Controllers ───────────────────────
        val magicAura  = findViewById<android.widget.ImageView>(R.id.magic_aura)
        val lobitoLogo = findViewById<android.widget.ImageView>(R.id.lobito_chat_logo)
        animController  = ChatAnimationController(lobitoLogo, magicAura, welcomeContainer, inputEditText)
        voiceController = ChatVoiceController(this, inputEditText)
        voiceController.init()
        ghostController = ChatGhostController(
            activity              = this,
            ghostWebView          = ghostWebView,
            cardGhostMonitor      = cardGhostMonitor,
            welcomeContainer      = welcomeContainer,
            drawerLayout          = drawerLayout,
            onGhostModeChanged    = { _ -> viewModel.createNewSession() },
            onWebContentReady     = { content -> handleWebContent(content) },
            showOverlay           = { msg, dur -> LobitoOverlayManager.showTimedMessage(this, msg, dur.toLong()) },
            onProcessScrapedData  = { data -> viewModel.processScrapedData(data) },
            onSearchStateChanged  = { searching -> isWebSearchPending = searching }
        )
        drawerController = ChatDrawerController(
            activity         = this,
            drawerLayout     = drawerLayout,
            welcomeContainer = welcomeContainer,
            historyAdapter   = historyAdapter,
            onNewSession     = { viewModel.createNewSession() }
        )
        profileController = ChatProfileController(
            activity          = this,
            onProfileUpdated  = { uri ->
                if (::chatAdapter.isInitialized) chatAdapter.updateUserProfileUri(uri)
            }
        )
        setupUI()
        ghostController.setupGhostWebView()
        syncProfileData()
        setupSuggestions()
        drawerController.setupAll()
        ghostController.setupGhostChatMode()
        checkPermissions()

        startLogoLife()
        startMagicCycle()
        startDynamicHints()
        setupInputFocusListener()
    }








    private fun startLogoLife() { animController.startLogoLife() }

    private fun startMagicCycle() { animController.startMagicCycle() }

    private fun triggerMagicEffect() { animController.triggerMagicEffect() }

    private fun startDynamicHints() {
        val tvHint = findViewById<TextView>(R.id.tv_dynamic_hint) ?: return
        animController.startDynamicHints(tvHint)
    }

    private fun setupInputFocusListener() {
        val tvHint = findViewById<TextView>(R.id.tv_dynamic_hint) ?: return
        animController.setupInputFocusListener(tvHint)
    }

    private fun typewriterEffect(tv: TextView, text: String, onDone: () -> Unit) { animController.typewriterEffect(tv, text, onDone) }

    private fun setupSuggestions() {
        Log.d("LOBITO_DEBUG", "Sugerencias omitidas para optimizar espacio")
    }

    private fun initAdapters() {
        val profileUri = ProfileManager.getUserPhoto(this)
        chatAdapter = ChatAdapter(markwon, null, userProfileUri = profileUri,
            onRetry = { viewModel.retryLastMessage() },
            onLongClick = { msg, _ -> showChatOptions(msg) })
        selectedFileAdapter = SelectedFileAdapter(mutableListOf()) { uri -> viewModel.removeFile(uri) }
        historyAdapter = ChatHistoryAdapter(emptyList(),
            onSessionClick = { session -> viewModel.switchSession(session.id); welcomeContainer.visibility = View.GONE; drawerLayout.closeDrawer(GravityCompat.START) },
            onDeleteClick = { session -> AlertDialog.Builder(this).setTitle("Eliminar sesión").setPositiveButton("Eliminar") { _, _ -> viewModel.deleteSession(session.id) }.show() }
        )
        findViewById<RecyclerView>(R.id.chat_recyclerview).apply { layoutManager = LinearLayoutManager(this@AIChatActivity).apply { stackFromEnd = true }; adapter = chatAdapter }
        rvSelectedFiles.apply { layoutManager = LinearLayoutManager(this@AIChatActivity, LinearLayoutManager.HORIZONTAL, false); adapter = selectedFileAdapter }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.messages.collectLatest { messages ->
                val visible = messages.filter { !it.isHidden }
                
                if (visible.isEmpty()) {
                    welcomeContainer.visibility = View.VISIBLE
                } else {
                    welcomeContainer.visibility = View.GONE
                }

                chatAdapter.submitList(visible) {
                    val rv = findViewById<RecyclerView>(R.id.chat_recyclerview)
                    if (visible.isNotEmpty() && chatAdapter.itemCount > 0) {
                        rv.post {
                            rv.scrollToPosition(chatAdapter.itemCount - 1)
                        }
                    }
                }
            }
        }
        lifecycleScope.launch { viewModel.selectedFiles.collectLatest { uris -> selectedFileAdapter.updateFiles(uris); rvSelectedFiles.visibility = if (uris.isEmpty()) View.GONE else View.VISIBLE }}
        lifecycleScope.launch { viewModel.sessions.collectLatest { historyAdapter.updateSessions(it) } }
        lifecycleScope.launch { viewModel.overlayStatus.collectLatest { status -> if (status != null) LobitoOverlayManager.showMessage(this@AIChatActivity, status) else LobitoOverlayManager.hide(this@AIChatActivity) }}
    }

    private fun setupUI() {
        val firstName = ProfileManager.getUserFirstName(this) ?: "Richard"
        findViewById<TextView>(R.id.txt_welcome_title)?.text = "Hola, $firstName"
        profileController.loadProfileIntoNavHeader()
        btnModelSelector.text = "Adaptativo"
        btnModelSelector.setOnClickListener {
            isGemini3Active = !isGemini3Active
            btnModelSelector.backgroundTintList = android.content.res.ColorStateList.valueOf(if (isGemini3Active) Color.parseColor("#FF6D00") else Color.parseColor("#A070FF"))
        }
        findViewById<ImageButton>(R.id.btn_send).setOnClickListener { sendMessage() }
        val btnMic = findViewById<ImageButton>(R.id.btn_mic)
        btnMic?.setOnClickListener { toggleVoiceInput(btnMic) }
        findViewById<android.widget.ImageView>(R.id.btn_menu_chat).setOnClickListener { drawerLayout.openDrawer(GravityCompat.START) }
        findViewById<ImageButton>(R.id.btn_toggle_extra).setOnClickListener { extraActionsContainer.visibility = if (extraActionsContainer.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        findViewById<ImageButton>(R.id.btn_camera).setOnClickListener { extraActionsContainer.visibility = View.GONE; openCamera() }
        findViewById<ImageButton>(R.id.btn_gallery).setOnClickListener { extraActionsContainer.visibility = View.GONE; galleryLauncher.launch("image/*") }
        findViewById<ImageButton>(R.id.btn_attach_file).setOnClickListener {
            extraActionsContainer.visibility = View.GONE
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"; putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true) }
            docLauncher.launch(intent)
        }
    }

    private fun openCamera() { photoFile = profileController.openCamera(cameraLauncher) }



    private fun sendMessage() {
        val raw = inputEditText.text.toString().trim(); if (raw.isEmpty() && viewModel.selectedFiles.value.isEmpty()) return
        welcomeContainer.visibility = View.GONE; inputEditText.text.clear(); extraActionsContainer.visibility = View.GONE
        dispatchMessage(if (raw.isEmpty()) "Analiza esto" else raw, forceGemini3 = isGemini3Active)
    }

    private fun dispatchMessage(rawText: String, forceGemini3: Boolean = false) {
        val (text, flagG3, _) = IntelligenceParser.extractFlags(rawText)
        val useG3 = forceGemini3 || flagG3
        val cmd = IntelligenceParser.parseCommand(text)

        if (cmd?.startsWith("action_web_search:") == true) {
            val query = cmd.substringAfter("action_web_search:").trim()
            isGemini3Pending = useG3; isWebSearchPending = true; pendingUserText = text
            viewModel.saveUserMessageOnly(text)
            
            runOnUiThread {
                cardGhostMonitor.visibility = View.VISIBLE
                findViewById<View>(R.id.web_loading_overlay)?.visibility = View.VISIBLE
                Log.d("LOBITO_DEBUG", "Iniciando monitor web para: $query")
            }
            
            ghostController.webSearchHandler.postDelayed(ghostController.webSearchTimeout, 45000L)
            ghostController.startGhostScraping(SearchProviderChain().buildPrimaryUrl(query), pendingUserText)
        } else {
            viewModel.sendMessage(text, isGemini3 = useG3, isHidden = ghostController.isGhostChatMode)
        }
    }


    private fun setupSystemBars() { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) { window.statusBarColor = Color.TRANSPARENT; window.insetsController?.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS) } }
    
    

    private fun syncProfileData() { profileController.syncProfileData() }


    private fun checkPermissions() { profileController.checkPermissions() }

    private fun showChatOptions(msg: ChatMessage) {
        AlertDialog.Builder(this).setItems(arrayOf("Copiar", "Eliminar")) { _, w -> if (w == 0) (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Chat", msg.text)) else viewModel.deleteMessage(msg) }.show()
    }                                             
    
    override fun onResume() { super.onResume(); syncProfileData() }
    
    private fun handleWebContent(webContent: String) {
        val prompt = pendingUserText.ifBlank { "Analiza esto" }
        val msg = prompt + "\n\n[Contexto web]:\n" + webContent.take(2000)
        dispatchMessage(msg, forceGemini3 = isGemini3Pending)
        isWebSearchPending = false
        isGemini3Pending   = false
        pendingUserText    = ""
    }

    private fun stopTTS() { voiceController.stopTTS() }

    override fun onDestroy() {
        ghostController.cancelSearch()
        animController.destroy()
        if (isFinishing) voiceController.destroy()
        super.onDestroy()
    }
    
    override fun onInit(status: Int) { voiceController.onInit(status) }

    private fun toggleVoiceInput(btn: ImageButton) { voiceController.toggleVoiceInput(btn) }
}
