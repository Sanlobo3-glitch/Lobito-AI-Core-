package com.lobito.core.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.lobito.core.utils.CryptoManager

object ProfileManager {
    private const val PREFS_NAME = "lobito_profile_prefs"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_BIO = "user_bio"
    private const val KEY_USER_PHOTO = "user_photo"
    private const val KEY_PROFILE_COMPLETE = "profile_complete"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_BACKUP_API_KEY = "gemini_api_key_backup"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveUserName(context: Context, name: String?) {
        name?.let {
            if (!it.contains("content://")) {
                getPrefs(context).edit().putString(KEY_USER_NAME, it).putBoolean(KEY_PROFILE_COMPLETE, true).apply()
            }
        }
    }

    fun getUserName(context: Context): String {
        return getPrefs(context).getString(KEY_USER_NAME, "") ?: ""
    }

    fun saveUserBio(context: Context, bio: String?) {
        bio?.let {
            if (!it.contains("content://") && !it.contains("file://")) {
                getPrefs(context).edit().putString(KEY_USER_BIO, it).apply()
            }
        }
    }

    fun getUserBio(context: Context): String {
        val bio = getPrefs(context).getString(KEY_USER_BIO, "") ?: ""
        return if (bio.contains("content://")) "" else bio
    }

    fun saveUserPhoto(context: Context, photoUri: String?) {
        photoUri?.let {
            getPrefs(context).edit().putString(KEY_USER_PHOTO, it).apply()
        }
    }

    fun getUserPhoto(context: Context): String? = getPrefs(context).getString(KEY_USER_PHOTO, null)

    fun isProfileComplete(context: Context): Boolean = getPrefs(context).getBoolean(KEY_PROFILE_COMPLETE, false)

    fun saveGeminiApiKey(context: Context, apiKey: String) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isNotEmpty()) {
            try {
                // AES-256/GCM via Android Keystore — cifrado real
                val encrypted = CryptoManager.encrypt(cleanKey)
                getPrefs(context).edit()
                    .putString(KEY_GEMINI_API_KEY, encrypted)
                    .putString(KEY_BACKUP_API_KEY, encrypted)
                    .apply()
            } catch (e: Exception) {
                // NO fallback — nunca guardar plaintext
                android.util.Log.e("ProfileManager", "saveGeminiApiKey: cifrado fallido, key NO guardada: \${e.message}")
                return
            }
        }
    }

    fun getGeminiApiKey(context: Context): String {
        val prefs = getPrefs(context)
        val savedKey = prefs.getString(KEY_GEMINI_API_KEY, "")
            ?.ifEmpty { prefs.getString(KEY_BACKUP_API_KEY, "") ?: "" }
            ?: ""
        if (savedKey.isEmpty()) return ""
        return if (CryptoManager.isEncrypted(savedKey))
            CryptoManager.decrypt(savedKey)
        else
            savedKey.trim() // legado — se cifrará la próxima vez que se guarde
    }


    fun hasGeminiApiKey(context: Context): Boolean {
        return getGeminiApiKey(context).isNotEmpty()
    }

    fun getUserFirstName(context: Context): String {
        val full = getUserName(context)
        return if (full.isEmpty()) "Usuario" else full.split(" ").first()
    }

    fun saveProfile(
        context: Context,
        name: String? = null,
        bio: String? = null,
        photoUri: String? = null
    ) {
        if (name != null) saveUserName(context, name)
        if (bio != null) saveUserBio(context, bio)
        if (photoUri != null) saveUserPhoto(context, photoUri)
    }
}
