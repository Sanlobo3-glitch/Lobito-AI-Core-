package com.lobito.core.utils

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/**
 * 🌍 LOBITO — LocaleHelper
 * Gestión central de idioma para la app mundial de Lobito.
 * Soporta: EN, ES, FR, PT, AR, ZH, HI, RU, DE, JA, KO, IT
 *
 * Uso:
 *   LocaleHelper.setLocale(context, "es")
 *   // Luego reiniciar Activity
 */
object LocaleHelper {

    private const val PREFS_NAME  = "lobito_locale_prefs"
    private const val KEY_LANG    = "selected_language"
    val DEFAULT_LANG: String get() = java.util.Locale.getDefault().language.ifEmpty { "es" }

    // ── Idiomas soportados ────────────────────────────────────────────
    data class SupportedLanguage(
        val code: String,
        val nativeName: String,
        val englishName: String,
        val flag: String,
        val isRtl: Boolean = false
    )

    val SUPPORTED_LANGUAGES = listOf(
        SupportedLanguage("en", "English",    "English",             "🇺🇸"),
        SupportedLanguage("es", "Español",    "Spanish",             "🇪🇸"),
        SupportedLanguage("fr", "Français",   "French",              "🇫🇷"),
        SupportedLanguage("pt", "Português",  "Portuguese",          "🇧🇷"),
        SupportedLanguage("ar", "العربية",    "Arabic",              "🇸🇦", isRtl = true),
        SupportedLanguage("zh", "中文",        "Chinese",             "🇨🇳"),
        SupportedLanguage("hi", "हिन्दी",      "Hindi",               "🇮🇳"),
        SupportedLanguage("ru", "Русский",    "Russian",             "🇷🇺"),
        SupportedLanguage("de", "Deutsch",    "German",              "🇩🇪"),
        SupportedLanguage("ja", "日本語",      "Japanese",            "🇯🇵"),
        SupportedLanguage("ko", "한국어",      "Korean",              "🇰🇷"),
        SupportedLanguage("it", "Italiano",   "Italian",             "🇮🇹")
    )

    // ── Guardar idioma ────────────────────────────────────────────────
    fun setLocale(context: Context, languageCode: String): Context {
        persist(context, languageCode)
        return updateResources(context, languageCode)
    }

    fun getLanguage(context: Context): String {
        val saved = getPrefs(context).getString(KEY_LANG, "")
        return if (saved.isNullOrEmpty()) {
            // Primera vez: usar idioma del sistema
            val sysLang = java.util.Locale.getDefault().language
            val supported = SUPPORTED_LANGUAGES.map { it.code }
            if (sysLang in supported) sysLang else "es"
        } else saved
    }

    fun onAttach(context: Context): Context {
        val lang = getLanguage(context)
        return updateResources(context, lang)
    }

    fun getSupportedLanguage(code: String): SupportedLanguage? =
        SUPPORTED_LANGUAGES.find { it.code == code }

    fun isRtl(context: Context): Boolean {
        val lang = getLanguage(context)
        return getSupportedLanguage(lang)?.isRtl ?: false
    }

    // ── Privados ──────────────────────────────────────────────────────
    private fun persist(context: Context, languageCode: String) {
        getPrefs(context).edit().putString(KEY_LANG, languageCode).apply()
    }

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun updateResources(context: Context, languageCode: String): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale)
            context.createConfigurationContext(config)
        } else {
            @Suppress("DEPRECATION")
            config.locale = locale
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
            context
        }
    }
}
