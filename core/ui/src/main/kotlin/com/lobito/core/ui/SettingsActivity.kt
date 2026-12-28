package com.lobito.core.ui

import com.lobito.core.ui.BaseActivity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.cardview.widget.CardView
import com.lobito.core.utils.ProfileManager
import com.lobito.core.utils.LobitoPrefs
import com.lobito.core.utils.LocaleHelper

class SettingsActivity : BaseActivity() {

    private lateinit var imgProfile: ImageView
    private lateinit var editName: EditText
    private lateinit var editBio: EditText
    private var selectedPhotoUri: String? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            selectedPhotoUri = it.toString()
            imgProfile.setImageURI(it)
            ProfileManager.saveUserPhoto(this, it.toString())
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        supportActionBar?.hide()

        setupUI()
        loadCurrentProfile()
        updateSearchEngineText()
        setupLanguageSetting()
    }

    override fun onResume() {
        super.onResume()
        loadCurrentProfile()
    }

    private fun setupUI() {
        imgProfile = findViewById(R.id.img_profile_settings)
        editName = findViewById(R.id.edit_user_name)
        editBio = findViewById(R.id.edit_user_bio)

        // Intent explícito dinámico usando reflexión para evitar dependencias circulares hacia feature:chat
        findViewById<CardView>(R.id.btn_cortex_console_direct)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            try {
                val intent = Intent(this, Class.forName("com.lobito.feature.chat.AIEngineerActivity"))
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "⚠️ Consola no disponible", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<SwitchCompat>(R.id.switch_dark_mode)?.setOnCheckedChangeListener { _, isChecked ->
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        findViewById<View>(R.id.btn_select_model)?.setOnClickListener {
            Toast.makeText(this, "Motor: Gemini 2.5 Flash Activo", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_export_cortex)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            try {
                val exporterClass = Class.forName("com.lobito.feature.chat.LobitoReportExporter")
                val method = exporterClass.getMethod("saveReportToPublicDownloads", Context::class.java)
                val result = method.invoke(null, this) as String
                Toast.makeText(this, result, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "⚠️ Exportador no disponible", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.btn_clear_logs)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            Toast.makeText(this, "🗑️ Registros de rendimiento borrados", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_change_search_engine)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            showSearchEngineDialog()
        }

        val switchAdBlock = findViewById<SwitchCompat>(R.id.switch_adblock)
        switchAdBlock?.let { switch ->
            switch.isChecked = LobitoPrefs.getBoolean(this, "adblock_enabled", true, LobitoPrefs.SETTINGS)
            switch.setOnCheckedChangeListener { _, isChecked ->
                LobitoPrefs.saveBoolean(this, "adblock_enabled", isChecked, LobitoPrefs.SETTINGS)
                Toast.makeText(this, if (isChecked) "Activado" else "Desactivado", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.btn_clear_cache)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            WebView(this).clearCache(true)
            WebStorage.getInstance().deleteAllData()
            Toast.makeText(this, "🧹 Datos purgados", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_blocked_history)?.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            try {
                val intent = Intent().setClassName(packageName, "com.lobito.feature.web.ProtectionManagerActivity")
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "⚠️ No disponible", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btn_save_profile)?.setOnClickListener {
            ProfileManager.saveProfile(this, editName.text.toString(), editBio.text.toString(), ProfileManager.getUserPhoto(this))
            it.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            Toast.makeText(this, "✅ Sincronizado", Toast.LENGTH_SHORT).show()
            finish()
        }

        findViewById<View>(R.id.fab_edit_photo)?.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
    }

    private fun setupLanguageSetting() {
        val btnLang = findViewById<View>(R.id.setting_language)
        val txtLang = findViewById<TextView>(R.id.tv_current_language_settings)
        
        val currentCode = LocaleHelper.getLanguage(this)
        val langInfo = LocaleHelper.getSupportedLanguage(currentCode)
        txtLang?.text = "${langInfo?.flag ?: "🌐"} ${langInfo?.nativeName ?: currentCode}"
        
        btnLang?.setOnClickListener {
            val langs = LocaleHelper.SUPPORTED_LANGUAGES
            val items = langs.map { "${it.flag}  ${it.nativeName}" }.toTypedArray()
            val current = langs.indexOfFirst { it.code == currentCode }

            AlertDialog.Builder(this)
                .setTitle("🌍 Selector de Idioma")
                .setSingleChoiceItems(items, current) { dialog, which ->
                    val selectedCode = langs[which].code
                    LocaleHelper.setLocale(this, selectedCode)
                    dialog.dismiss()

                    try {
                        val restartIntent = Intent()
                        restartIntent.setClassName(packageName, "$packageName.MainActivity")
                        restartIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        startActivity(restartIntent)
                        finish()
                        Runtime.getRuntime().exit(0)
                    } catch (e: Exception) {
                        finish()
                    }
                }
                .show()
        }
    }

    private fun showSearchEngineDialog() {
        val engines = arrayOf("Google", "DuckDuckGo", "Bing", "Yahoo")
        AlertDialog.Builder(this)
            .setTitle("Buscador Predeterminado")
            .setItems(engines) { _, which ->
                LobitoPrefs.saveString(this, "search_engine", engines[which], LobitoPrefs.SETTINGS)
                updateSearchEngineText()
            }.show()
    }

    private fun updateSearchEngineText() {
        findViewById<TextView>(R.id.tv_current_search_engine)?.text = 
            LobitoPrefs.getString(this, "search_engine", "Google", LobitoPrefs.SETTINGS)
    }

    private fun loadCurrentProfile() {
        editName.setText(ProfileManager.getUserName(this))
        editBio.setText(ProfileManager.getUserBio(this))
        val photo = ProfileManager.getUserPhoto(this)
        if (!photo.isNullOrEmpty()) {
            try {
                imgProfile.setImageURI(null)
                imgProfile.setImageURI(Uri.parse(photo))
            } catch (e: Exception) {
                imgProfile.setImageResource(R.drawable.ic_user)
            }
        }
    }
}
