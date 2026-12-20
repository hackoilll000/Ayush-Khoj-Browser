package com.example.core.backup

import android.util.Base64
import com.example.core.config.BrowserFontPreset
import com.example.core.config.DohProvider
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarDensity
import com.example.core.config.ToolbarLayoutMode
import com.example.core.preferences.BrowserPreferences
import com.example.core.preferences.PreferencesManager
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.data.local.entity.UserscriptEntity
import com.example.data.repository.BrowserRepositoryHub
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Full browser profile backup & restore as plain JSON or password-encrypted AES-256-GCM envelope.
 */
object EncryptedBackupManager {

    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    suspend fun exportProfileJson(
        prefs: BrowserPreferences,
        repositories: BrowserRepositoryHub,
        password: String? = null
    ): String {
        val bookmarks = repositories.bookmarks.allBookmarks.first()
        val engines = repositories.searchEngines.allEngines.first()
        val scripts = repositories.userscripts.allScripts.first()

        val root = JSONObject().apply {
            put("format", "ayush_khoj_backup_v1")
            put("exportedAt", System.currentTimeMillis())
            put("preferences", JSONObject().apply {
                put("themePreset", prefs.themePreset.id)
                put("accentHex", prefs.accentHex)
                put("cornerRadiusDp", prefs.cornerRadiusDp.toDouble())
                put("glassOpacity", prefs.glassOpacity.toDouble())
                put("fontPreset", prefs.fontPreset.id)
                put("toolbarLayoutMode", prefs.toolbarLayoutMode.id)
                put("toolbarDensity", prefs.toolbarDensity.id)
                put("adBlockerEnabled", prefs.adBlockerEnabled)
                put("urlTrackingStripperEnabled", prefs.urlTrackingStripperEnabled)
                put("antiFingerprintNoiseEnabled", prefs.antiFingerprintNoiseEnabled)
                put("httpsOnlyMode", prefs.httpsOnlyMode)
                put("forcedDarkModeGlobal", prefs.forcedDarkModeGlobal)
                put("dohProvider", prefs.dohProvider.id)
                put("webTextZoomPercent", prefs.webTextZoomPercent)
            })
            put("bookmarks", JSONArray().apply {
                bookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("title", b.title)
                        put("url", b.url)
                        put("isSpeedDial", b.isSpeedDial)
                        put("tags", b.tags)
                    })
                }
            })
            put("searchEngines", JSONArray().apply {
                engines.filter { !it.isBuiltIn }.forEach { e ->
                    put(JSONObject().apply {
                        put("name", e.name)
                        put("template", e.searchUrlTemplate)
                        put("keyword", e.shortcutKeyword)
                        put("bang", e.bangCommand)
                    })
                }
            })
            put("userscripts", JSONArray().apply {
                scripts.filter { !it.isBuiltIn }.forEach { s ->
                    put(JSONObject().apply {
                        put("name", s.name)
                        put("match", s.matchPatterns)
                        put("runAt", s.runAt)
                        put("js", s.jsCode)
                        put("css", s.cssCode)
                        put("enabled", s.isEnabled)
                    })
                }
            })
        }

        val plain = root.toString(2)
        return if (!password.isNullOrBlank()) {
            encryptAes256(plain, password)
        } else {
            plain
        }
    }

    suspend fun importProfileJson(
        rawPayload: String,
        prefsManager: PreferencesManager,
        repositories: BrowserRepositoryHub,
        password: String? = null
    ): Result<String> = runCatching {
        val trimmed = rawPayload.trim()
        val jsonString = if (trimmed.startsWith("AETHER_ENC:")) {
            require(!password.isNullOrBlank()) { "Password required for encrypted backup" }
            decryptAes256(trimmed, password)
        } else {
            trimmed
        }

        val root = JSONObject(jsonString)
        require(root.optString("format").startsWith("ayush_khoj_backup")) { "Unrecognized backup format" }

        root.optJSONObject("preferences")?.let { p ->
            prefsManager.setThemePreset(ThemePreset.fromId(p.optString("themePreset")))
            p.optString("accentHex").takeIf { it.isNotBlank() }?.let { prefsManager.setAccentHex(it) }
            prefsManager.setCornerRadius(p.optDouble("cornerRadiusDp", 20.0).toFloat())
            prefsManager.setGlassOpacity(p.optDouble("glassOpacity", 0.88).toFloat())
            prefsManager.setFontPreset(BrowserFontPreset.fromId(p.optString("fontPreset")))
            prefsManager.setToolbarLayout(ToolbarLayoutMode.fromId(p.optString("toolbarLayoutMode")))
            prefsManager.setToolbarDensity(ToolbarDensity.fromId(p.optString("toolbarDensity")))
            prefsManager.setWebTextZoom(p.optInt("webTextZoomPercent", 100))
            prefsManager.setBooleanFlag("ad_blocker_enabled", p.optBoolean("adBlockerEnabled", true))
            prefsManager.setBooleanFlag("url_stripper_enabled", p.optBoolean("urlTrackingStripperEnabled", true))
            prefsManager.setBooleanFlag("anti_fingerprint_enabled", p.optBoolean("antiFingerprintNoiseEnabled", true))
            prefsManager.setBooleanFlag("https_only_mode", p.optBoolean("httpsOnlyMode", true))
            prefsManager.setBooleanFlag("forced_dark_global", p.optBoolean("forcedDarkModeGlobal", false))
            prefsManager.setStringValue("doh_provider", DohProvider.fromId(p.optString("dohProvider")).id)
        }

        var restoredCount = 0
        root.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val url = obj.optString("url")
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    if (repositories.bookmarks.findByUrl(url) == null) {
                        repositories.bookmarks.save(
                            BookmarkEntity(
                                title = obj.optString("title", url),
                                url = url,
                                isSpeedDial = obj.optBoolean("isSpeedDial", false),
                                tags = obj.optString("tags", "")
                            )
                        )
                        restoredCount++
                    }
                }
            }
        }

        root.optJSONArray("searchEngines")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val kw = obj.optString("keyword")
                val tmpl = obj.optString("template")
                if (kw.isNotBlank() && tmpl.startsWith("https://")) {
                    repositories.searchEngines.save(
                        SearchEngineEntity(
                            name = obj.optString("name", kw),
                            searchUrlTemplate = tmpl,
                            shortcutKeyword = kw,
                            bangCommand = obj.optString("bang", "!$kw"),
                            isBuiltIn = false
                        )
                    )
                    restoredCount++
                }
            }
        }

        root.optJSONArray("userscripts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                repositories.userscripts.save(
                    UserscriptEntity(
                        name = obj.optString("name", "Imported Script"),
                        matchPatterns = obj.optString("match", "*://*/*"),
                        runAt = obj.optString("runAt", "document-end"),
                        jsCode = obj.optString("js", ""),
                        cssCode = obj.optString("css", ""),
                        isEnabled = obj.optBoolean("enabled", false),
                        isBuiltIn = false
                    )
                )
                restoredCount++
            }
        }

        "Restored settings and $restoredCount items"
    }

    private fun encryptAes256(plainText: String, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = salt + iv + ciphertext
        return "AETHER_ENC:" + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptAes256(payload: String, password: String): String {
        val raw = Base64.decode(payload.removePrefix("AETHER_ENC:"), Base64.NO_WRAP)
        require(raw.size > SALT_BYTES + IV_BYTES) { "Corrupted encrypted backup" }
        val salt = raw.copyOfRange(0, SALT_BYTES)
        val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val ciphertext = raw.copyOfRange(SALT_BYTES + IV_BYTES, raw.size)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
