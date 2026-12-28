package com.lobito.app

import com.lobito.core.ui.BaseActivity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.WindowInsetsController
import android.view.WindowInsets
import android.os.Build
import android.net.Uri                            
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View                          
import android.view.WindowManager
import android.view.animation.AlphaAnimation      
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts                                    
import androidx.appcompat.app.AppCompatActivity
import com.lobito.core.utils.ProfileManager
import com.lobito.core.utils.LocaleHelper                                                           

class WelcomeActivity : BaseActivity() {

    private var selectedPhotoUri: Uri? = null
    private lateinit var imgProfile: ImageView
    private val mainHandler = Handler(Looper.getMainLooper())                                           
    private val typeHandler = Handler(Looper.getMainLooper())                                       
    
    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {                                            
            selectedPhotoUri = it
            imgProfile.setImageURI(it)                        
            imgProfile.startAnimation(AnimationUtils.loadAnimation(this, R.anim.scale_in))                      
            try {
                contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)                                                           
            } catch (e: Exception) {}
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.apply {
            clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

            statusBarColor     = Color.TRANSPARENT            
            navigationBarColor = Color.TRANSPARENT
        }                                                 
        setContentView(R.layout.activity_welcome)
        // Ocultar barras del sistema — después de setContentView para evitar NPE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        }

        supportActionBar?.hide()                  
        
        val layoutSplash   = findViewById<View>(R.id.layout_splash)
        val layoutRegister = findViewById<View>(R.id.layout_register)

        if (ProfileManager.isProfileComplete(this)) {
            layoutSplash.visibility   = View.VISIBLE
            layoutRegister.visibility = View.GONE
            runSplashExperience()
        } else {
            layoutSplash.visibility   = View.GONE
            layoutRegister.visibility = View.VISIBLE                                                            
            runRegisterExperience()
        }
    }

    private fun runSplashExperience() {
        val logo   = findViewById<View>(R.id.welcome_logo)
        val title  = findViewById<TextView>(R.id.tv_welcome_title)
        val slogan = findViewById<TextView>(R.id.tv_welcome_slogan)
        val syncTv = findViewById<TextView>(R.id.sync_text)

        logo.visibility = View.VISIBLE
        logo.startAnimation(AnimationUtils.loadAnimation(this, R.anim.scale_in))

        mainHandler.postDelayed({
            logo.startAnimation(AnimationUtils.loadAnimation(this, R.anim.shimmer_pulse))
        }, 900L)
                                                          
        mainHandler.postDelayed({
            title.visibility = View.VISIBLE                   
            title.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_up))
        }, 600L)                                  
        
        mainHandler.postDelayed({
            slogan.visibility = View.VISIBLE
            slogan.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_up))                       
        }, 1100L)

        mainHandler.postDelayed({
            syncTv.visibility = View.VISIBLE                  
            typewriterEffect(syncTv, getString(R.string.sync_message)) {
                syncTv.startAnimation(AnimationUtils.loadAnimation(this, R.anim.text_blink))
            }                                             
        }, 2200L)

        mainHandler.postDelayed({ goToMain() }, 5200L)
    }                                             
    
    private fun runRegisterExperience() {                 
        imgProfile = findViewById(R.id.img_setup_profile)
        val etName        = findViewById<EditText>(R.id.et_setup_name)
        val btnSave       = findViewById<Button>(R.id.btn_save_profile)
        val tvRegTitle    = findViewById<TextView>(R.id.tv_register_title)
        val tvRegSubtitle = findViewById<TextView>(R.id.tv_register_subtitle)                               
        val tvPhotoHint   = findViewById<TextView>(R.id.tv_photo_hint)                                      
        val logoReg       = findViewById<View>(R.id.register_logo)                                          
        val formGroup     = findViewById<View>(R.id.register_form_group)                                    
        val ringReg       = findViewById<View>(R.id.register_golden_ring)                           
        
        val btnLang  = findViewById<View>(R.id.btn_lang_register)
        val txtLang  = findViewById<TextView>(R.id.txt_lang_selected)

        fun refreshLangLabel() {
            val code = LocaleHelper.getLanguage(this)
            val info = LocaleHelper.getSupportedLanguage(code)                                                  
            txtLang.text = "${info?.flag ?: "🌐"} ${info?.nativeName ?: code}"
        }
        refreshLangLabel()
                                                          
        btnLang.setOnClickListener {
            val langs  = LocaleHelper.SUPPORTED_LANGUAGES
            val items  = langs.map { "${it.flag}  ${it.nativeName}  (${it.englishName})" }.toTypedArray()
            val current = langs.indexOfFirst { it.code == LocaleHelper.getLanguage(this) }
                                                              
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("🌍 ${getString(R.string.language_select_title)}")
                .setSingleChoiceItems(items, current) { dialog, which ->
                    val selectedCode = langs[which].code
                    LocaleHelper.setLocale(this, selectedCode)                                                          
                    dialog.dismiss()                                  
                    val intent = Intent(this, WelcomeActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK                     
                    startActivity(intent)
                    finish()                                      
                }
                .show()
        }

        logoReg.visibility = View.VISIBLE                 
        ringReg.visibility = View.VISIBLE                 
        logoReg.startAnimation(AnimationUtils.loadAnimation(this, R.anim.scale_in))

        mainHandler.postDelayed({
            tvRegTitle.visibility = View.VISIBLE
            tvRegTitle.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_up))
        }, 500L)                                  
        
        mainHandler.postDelayed({                             
            tvRegSubtitle.visibility = View.VISIBLE
            typewriterEffect(tvRegSubtitle, getString(R.string.adventure_start)) {}
        }, 900L)                                  
        
        mainHandler.postDelayed({                             
            formGroup.visibility = View.VISIBLE               
            formGroup.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_up))
        }, 2000L)
                                                          
        mainHandler.postDelayed({
            btnSave.visibility = View.VISIBLE
            btnSave.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_up))                      
        }, 2400L)
                                                          
        imgProfile.setOnClickListener {
            it.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            tvPhotoHint.text = getString(R.string.changing_photo)
            getContent.launch("image/*")                  
        }                                         
        
        btnSave.setOnClickListener {                          
            val name = etName.text.toString().trim()                                                            
            when {
                name.isEmpty() -> {
                    etName.error = getString(R.string.error_name_empty)
                    etName.requestFocus()
                    shakeView(etName)
                }
                name.length < 2 -> {
                    etName.error = getString(R.string.error_name_short)
                    etName.requestFocus()                         
                }
                else -> {                                             
                    ProfileManager.saveProfile(this, name, null, selectedPhotoUri?.toString())                          
                    btnSave.text = "${getString(R.string.welcome_prefix)}, ${name.split(" ").first()}! 🐺"
                    btnSave.isEnabled = false                         
                    mainHandler.postDelayed({ goToMain() }, 900L)
                }
            }
        }
    }

    private fun shakeView(view: View) {
        val shake = android.view.animation.TranslateAnimation(-12f, 12f, 0f, 0f).apply {
            duration    = 60
            repeatCount = 4
            repeatMode  = android.view.animation.Animation.REVERSE                                          
        }
        view.startAnimation(shake)                    
    }                                             
    
    private fun typewriterEffect(tv: TextView, text: String, onDone: () -> Unit) {
        tv.text = ""
        tv.startAnimation(AlphaAnimation(0f, 1f).apply { duration = 300 })
        var index = 0
        val typeRunnable = object : Runnable {                
            override fun run() {
                if (index <= text.length) {                           
                    tv.text = text.substring(0, index)
                    index++
                    typeHandler.postDelayed(this, 55L)
                } else {
                    onDone()
                }                                             
            }
        }
        typeHandler.post(typeRunnable)
    }

    private fun goToMain() {
        if (!ProfileManager.hasGeminiApiKey(this)) {
            showApiKeyDialog()
        } else {
            startActivity(Intent(this, MainActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }                                             
    
    private fun showApiKeyDialog() {
        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setTitle("🔑 Configuración de IA")
        builder.setMessage("Para activar los motores cognitivos de LobitoAI, por favor introduce tu Gemini API Key:")
        builder.setCancelable(false)

        val density = resources.displayMetrics.density
        val padding = (19 * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }

        val input = EditText(this).apply {
            hint = "AIzaSy..."
            maxLines = 1
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        
        // Enlace optimizado para abrir en el navegador del sistema con autorellenado de cuenta
        val tvGetLink = TextView(this).apply {
            text = "¿No tienes una clave? Consíguela gratis aquí 🌐"
            setTextColor(Color.parseColor("#1A73E8")) 
            paintFlags = paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
            setPadding(0, (12 * density).toInt(), 0, 0)
            setOnClickListener {
                it.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                try {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey?hl=es-419"))
                    startActivity(browserIntent)
                } catch (e: Exception) {
                    Toast.makeText(context, "No se pudo abrir el navegador", Toast.LENGTH_SHORT).show()
                }
            }
        }

        container.addView(input)
        container.addView(tvGetLink)
        builder.setView(container)

        builder.setPositiveButton("Activar 🐺") { dialog, _ ->
            val key = input.text.toString().trim()
            if (key.isEmpty() || key.length < 20) {
                Toast.makeText(this, "API Key inválida o muy corta", Toast.LENGTH_LONG).show()
                showApiKeyDialog()
            } else {
                ProfileManager.saveGeminiApiKey(this, key)
                Toast.makeText(this, "¡Motor LobitoCortex Vinculado!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                goToMain()
            }
        }

        builder.setNegativeButton("Salir") { _, _ ->
            finishAffinity()
        }

        val dialog = builder.create()
        dialog.show()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        typeHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
