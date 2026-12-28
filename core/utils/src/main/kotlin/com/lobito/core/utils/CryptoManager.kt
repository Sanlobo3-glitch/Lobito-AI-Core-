package com.lobito.core.utils

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class CryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)

object CryptoManager {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS        = "LobitoChatKey"
    private const val TRANSFORMATION   = "AES/GCM/NoPadding"
    private const val IV_SIZE          = 12
    private const val TAG_SIZE         = 128

    // Header binario mágico — 3 bytes que nunca ocurren al inicio de texto UTF-8 válido.
    // Reemplaza el prefijo "ENC:" de texto plano, eliminando el vector de falsa detección.
    private val MAGIC = byteArrayOf(0xCE.toByte(), 0xFB.toByte(), 0x01.toByte())

    // Prefijo legado — solo para descifrar valores existentes almacenados con versión anterior
    private const val LEGACY_PREFIX = "ENC:"

    private fun getKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            val kg   = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(false)
                .build()
            kg.init(spec)
            kg.generateKey()
        }
        return keyStore.getKey(KEY_ALIAS, null) as SecretKey
    }

    /**
     * Cifra [plainText] y retorna Base64 con header binario mágico.
     * @throws CryptoException si el Keystore falla.
     */
    fun encrypt(plainText: String): String {
        return try {
            val cipher    = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getKey())
            val iv        = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            // Layout: [MAGIC(3)] + [IV(12)] + [CIPHERTEXT]
            val combined = ByteArray(MAGIC.size + iv.size + encrypted.size)
            System.arraycopy(MAGIC,     0, combined, 0,                          MAGIC.size)
            System.arraycopy(iv,        0, combined, MAGIC.size,                 iv.size)
            System.arraycopy(encrypted, 0, combined, MAGIC.size + iv.size,       encrypted.size)

            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e("CryptoManager", "Fallo de cifrado: ${e.message}")
            throw CryptoException("No se pudo cifrar el dato. Guardado bloqueado.", e)
        }
    }

    fun encryptOrNull(plainText: String): String? = runCatching { encrypt(plainText) }.getOrNull()

    /**
     * Descifra [cipherText].
     * Soporta:
     *   - Nuevo formato: magic bytes en Base64
     *   - Legado "ENC:": compatibilidad hacia atrás
     *   - Texto plano: retorna tal cual
     */
    fun decrypt(cipherText: String): String {
        // ── Formato legado "ENC:" ─────────────────────────────────
        if (cipherText.startsWith(LEGACY_PREFIX)) {
            Log.w("CryptoManager", "Descifrando valor legado con prefijo ENC:")
            return decryptRaw(cipherText.removePrefix(LEGACY_PREFIX), legacyOffset = 0)
        }

        // ── Verificar magic bytes ─────────────────────────────────
        return try {
            val decoded = Base64.decode(cipherText, Base64.NO_WRAP)
            if (!hasMagic(decoded)) {
                Log.w("CryptoManager", "Valor sin cifrar detectado")
                return cipherText
            }
            // Layout: [MAGIC(3)] + [IV(12)] + [CIPHERTEXT]
            val iv        = decoded.copyOfRange(MAGIC.size, MAGIC.size + IV_SIZE)
            val encrypted = decoded.copyOfRange(MAGIC.size + IV_SIZE, decoded.size)
            val cipher    = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(TAG_SIZE, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("CryptoManager", "Fallo de descifrado: ${e.message}")
            ""
        }
    }

    /** True si el valor fue cifrado por este manager (nuevo formato). */
    fun isEncrypted(value: String): Boolean {
        return try {
            val decoded = Base64.decode(value, Base64.NO_WRAP)
            hasMagic(decoded)
        } catch (e: Exception) {
            value.startsWith(LEGACY_PREFIX) // fallback para legado
        }
    }

    // ── Helpers privados ──────────────────────────────────────────

    private fun hasMagic(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC.size) return false
        return bytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)
    }

    private fun decryptRaw(base64: String, legacyOffset: Int): String {
        return try {
            val decoded   = Base64.decode(base64, Base64.NO_WRAP)
            val iv        = decoded.copyOfRange(legacyOffset, legacyOffset + IV_SIZE)
            val encrypted = decoded.copyOfRange(legacyOffset + IV_SIZE, decoded.size)
            val cipher    = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(TAG_SIZE, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("CryptoManager", "Fallo legado: ${e.message}")
            ""
        }
    }
}
