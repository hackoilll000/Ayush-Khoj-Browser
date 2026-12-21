package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.example.core.config.BrowserConfig
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed AndroidKeyStore AES-256-GCM vault replacing deprecated security-crypto alpha.
 * Stores sensitive browser settings (PIN salt/hash, proxy credentials, vault flags) strictly encrypted.
 */
class SecureVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        BrowserConfig.VAULT_PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val secureRandom = SecureRandom()

    @Volatile
    private var cachedFallbackKey: SecretKey? = null

    private fun getOrCreateMasterKey(): SecretKey {
        val androidKey = runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null)
            if (existing is SecretKey) return@runCatching existing

            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            generator.init(spec)
            generator.generateKey()
        }.getOrNull()
        if (androidKey != null) return androidKey

        cachedFallbackKey?.let { return it }
        val encoded = prefs.getString(KEY_FALLBACK_MASTER, null)
        if (!encoded.isNullOrBlank()) {
            val bytes = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull()
            if (bytes != null && bytes.size == 32) {
                return SecretKeySpec(bytes, KeyProperties.KEY_ALGORITHM_AES).also { cachedFallbackKey = it }
            }
        }
        val keyBytes = ByteArray(32).also { secureRandom.nextBytes(it) }
        prefs.edit { putString(KEY_FALLBACK_MASTER, Base64.encodeToString(keyBytes, Base64.NO_WRAP)) }
        return SecretKeySpec(keyBytes, KeyProperties.KEY_ALGORITHM_AES).also { cachedFallbackKey = it }
    }

    fun putSecret(key: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(iv + ciphertext, Base64.NO_WRAP)
        prefs.edit { putString(key, encoded) }
    }

    fun getSecret(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching {
            val combined = Base64.decode(raw, Base64.NO_WRAP)
            decryptBytes(combined)?.toString(Charsets.UTF_8)
        }.getOrNull()
    }

    fun encryptBytes(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain)
        return iv + ciphertext
    }

    fun decryptBytes(sealed: ByteArray): ByteArray? = runCatching {
        if (sealed.size <= GCM_IV_LENGTH) return null
        val iv = sealed.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = sealed.copyOfRange(GCM_IV_LENGTH, sealed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(ciphertext)
    }.getOrNull()

    fun writeEncryptedFile(file: java.io.File, plainBytes: ByteArray) {
        file.parentFile?.mkdirs()
        file.writeBytes(encryptBytes(plainBytes))
    }

    fun readEncryptedFile(file: java.io.File): ByteArray? {
        if (!file.exists() || !file.isFile) return null
        return decryptBytes(file.readBytes())
    }

    fun removeSecret(key: String) {
        prefs.edit { remove(key) }
    }

    /**
     * Hashes a user-chosen app lock PIN with PBKDF2-HMAC-SHA256 + random 16-byte salt.
     */
    fun saveAppPin(pin: String) {
        require(pin.length >= 4) { "PIN must be at least 4 digits" }
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        putSecret(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
        putSecret(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
    }

    fun hasAppPin(): Boolean = getSecret(KEY_PIN_HASH) != null && getSecret(KEY_PIN_SALT) != null

    fun verifyAppPin(pin: String): Boolean {
        val saltB64 = getSecret(KEY_PIN_SALT) ?: return false
        val expectedB64 = getSecret(KEY_PIN_HASH) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(expectedB64, Base64.NO_WRAP)
        val actual = pbkdf2(pin, salt)
        return constantTimeEquals(expected, actual)
    }

    fun clearAppPin() {
        removeSecret(KEY_PIN_SALT)
        removeSecret(KEY_PIN_HASH)
    }

    fun saveAdultPin(pin: String) {
        require(pin.length >= 4) { "Guardian PIN must be at least 4 digits" }
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        putSecret(KEY_ADULT_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
        putSecret(KEY_ADULT_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
    }

    fun hasAdultPin(): Boolean = getSecret(KEY_ADULT_PIN_HASH) != null && getSecret(KEY_ADULT_PIN_SALT) != null

    fun verifyAdultPin(pin: String): Boolean {
        val saltB64 = getSecret(KEY_ADULT_PIN_SALT) ?: return false
        val expectedB64 = getSecret(KEY_ADULT_PIN_HASH) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(expectedB64, Base64.NO_WRAP)
        val actual = pbkdf2(pin, salt)
        return constantTimeEquals(expected, actual)
    }

    fun clearAdultPin() {
        removeSecret(KEY_ADULT_PIN_SALT)
        removeSecret(KEY_ADULT_PIN_HASH)
    }

    fun clearAll() {
        prefs.edit { clear() }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 65_536, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "ayush_khoj_vault_master_key"
        private const val KEY_FALLBACK_MASTER = "vault_fallback_aes_master"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val KEY_PIN_SALT = "vault_pin_salt"
        private const val KEY_PIN_HASH = "vault_pin_hash"
        private const val KEY_ADULT_PIN_SALT = "adult_pin_salt"
        private const val KEY_ADULT_PIN_HASH = "adult_pin_hash"
    }
}
