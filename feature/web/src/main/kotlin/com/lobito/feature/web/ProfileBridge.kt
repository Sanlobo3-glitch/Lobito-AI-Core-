package com.lobito.feature.web

import android.content.Context

/** Bridge para acceder al perfil sin depender de :app */
object ProfileBridge {

    // ✅ Lee desde la misma prefs que ProfileManager en :app
    private const val PREFS_NAME = "lobito_profile_prefs"
    private const val KEY_NAME   = "user_name"
    private const val KEY_BIO    = "user_bio"
    private const val KEY_PHOTO  = "user_photo"

    fun getUserName(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NAME, "Usuario") ?: "Usuario"

    fun getUserFirstName(context: Context): String =
        getUserName(context).split(" ").first().ifBlank { "Usuario" }

    fun saveProfile(context: Context, name: String, bio: String? = null, photoUri: String? = null) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME, name)
            .putString(KEY_BIO, bio ?: "")
            .apply { photoUri?.let { putString(KEY_PHOTO, it) } }
            .apply()
    }

    fun getUserBio(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BIO, "") ?: ""

    fun getUserPhoto(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PHOTO, null)
}
