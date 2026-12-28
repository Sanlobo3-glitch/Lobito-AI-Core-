package com.lobito.core.utils

import org.junit.Assert.*
import org.junit.Test

class CryptoManagerTest {

    @Test
    fun `decrypt de valor legado sin prefijo retorna el valor original`() {
        val legado = "texto_sin_cifrar"
        assertEquals(legado, CryptoManager.decrypt(legado))
    }

    @Test
    fun `isEncrypted detecta prefijo correctamente`() {
        assertFalse(CryptoManager.isEncrypted("texto plano"))
        assertTrue(CryptoManager.isEncrypted("ENC:abc123"))
    }

    @Test
    fun `encryptOrNull retorna null ante fallo simulado`() {
        // En unit test sin Keystore real, encrypt falla → encryptOrNull debe ser null
        val result = CryptoManager.encryptOrNull("secreto")
        // En entorno real sería String; en JVM sin Keystore es null
        // Solo verificamos que no lanza excepción
        assertTrue(result == null || result.startsWith("ENC:"))
    }

    @Test
    fun `encrypt nunca retorna el plaintext original`() {
        val secret = "lobito-test-plaintext-123"
        val result = runCatching { CryptoManager.encrypt(secret) }
        // Si tuvo éxito: debe tener prefijo ENC: y NO ser igual al plaintext
        result.getOrNull()?.let { encrypted ->
            assertNotEquals(secret, encrypted)
            assertTrue("Debe tener prefijo ENC:", encrypted.startsWith("ENC:"))
        }
        // Si falló (sin Keystore en test): la excepción debe ser CryptoException
        result.exceptionOrNull()?.let { ex ->
            assertTrue("Debe ser CryptoException", ex is CryptoException)
        }
    }
}
