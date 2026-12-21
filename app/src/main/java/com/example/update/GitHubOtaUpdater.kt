package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.core.config.BrowserConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Strict Semantic Versioning comparator (`major.minor.patch`).
 * Ignores leading `v`/`V` and optional pre-release/build metadata suffixes cleanly.
 */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val SEMVER_REGEX = Regex("""^\s*[vV]?(\d+)\.(\d+)(?:\.(\d+))?(?:[-+].*)?\s*$""")

        fun parse(raw: String?): SemVer? {
            if (raw.isNullOrBlank()) return null
            val match = SEMVER_REGEX.matchEntire(raw) ?: return null
            val maj = match.groupValues[1].toIntOrNull() ?: return null
            val min = match.groupValues[2].toIntOrNull() ?: return null
            val pat = match.groupValues[3].ifBlank { "0" }.toIntOrNull() ?: return null
            return SemVer(maj, min, pat)
        }
    }
}

data class OtaReleaseCandidate(
    val tagName: String,
    val remoteVersion: SemVer,
    val currentVersion: SemVer,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val expectedSha256: String?,
    val htmlUrl: String
)

data class OtaDownloadProgress(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val stageLabel: String = "Downloading update…"
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)

    val formattedProgress: String
        get() {
            val downMb = downloadedBytes / (1024.0 * 1024.0)
            return if (totalBytes > 0L) {
                val totalMb = totalBytes / (1024.0 * 1024.0)
                "%.2f MB / %.2f MB (%d%%)".format(downMb, totalMb, percent)
            } else {
                "%.2f MB downloaded".format(downMb)
            }
        }
}

sealed class OtaCheckResult {
    data class UpdateAvailable(val candidate: OtaReleaseCandidate) : OtaCheckResult()
    data class UpToDate(val currentVersion: String, val latestTag: String) : OtaCheckResult()
    data class Error(val message: String) : OtaCheckResult()
}

sealed class OtaInstallLaunchResult {
    data object InstallerOpened : OtaInstallLaunchResult()
    data class NeedsInstallPermission(val settingsIntent: Intent) : OtaInstallLaunchResult()
    data class Error(val message: String) : OtaInstallLaunchResult()
}

/**
 * GitHub Releases In-App OTA Auto-Updater connected exclusively to `/releases/latest`.
 * Implements strict SemVer `remoteVersion > currentVersion` gating, HTTPS-only asset URL checks,
 * live streaming progress, optional SHA-256 verification, and Android FileProvider package install.
 */
object GitHubOtaUpdater {

    private val SHA256_REGEX = Regex("""(?i)(?:sha[-_]?256\s*[:=]?\s*|`)([a-f0-9]{64})""")

    suspend fun checkForLatestRelease(
        client: OkHttpClient,
        currentVersionName: String,
        endpointUrl: String = BrowserConfig.GITHUB_LATEST_RELEASE_URL
    ): OtaCheckResult = withContext(Dispatchers.IO) {
        if (!endpointUrl.startsWith("https://")) {
            return@withContext OtaCheckResult.Error("Insecure update endpoint blocked")
        }
        runCatching {
            val request = Request.Builder()
                .url(endpointUrl)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "${BrowserConfig.APP_DISPLAY_NAME}/${currentVersionName}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext when (response.code) {
                        404 -> OtaCheckResult.UpToDate(currentVersionName, currentVersionName)
                        403, 429 -> OtaCheckResult.Error("GitHub rate limit reached. Try again shortly.")
                        else -> OtaCheckResult.Error("Update server returned HTTP ${response.code}")
                    }
                }
                val rawBody = response.body?.string().orEmpty()
                evaluateLatestReleaseJson(rawBody, currentVersionName)
            }
        }.getOrElse { err ->
            OtaCheckResult.Error(err.message ?: "Unable to reach GitHub Releases")
        }
    }

    /**
     * Strictly parses `/releases/latest` JSON and triggers an update candidate ONLY when
     * `remoteVersion > currentVersion` (never for equal or older tags, drafts, or non-APK releases).
     */
    fun evaluateLatestReleaseJson(
        jsonBody: String,
        currentVersionName: String
    ): OtaCheckResult {
        val currentSemVer = SemVer.parse(currentVersionName)
            ?: return OtaCheckResult.Error("Invalid installed version: $currentVersionName")

        return runCatching {
            val obj = JSONObject(jsonBody)
            if (obj.optBoolean("draft", false)) {
                return OtaCheckResult.UpToDate(currentVersionName, currentVersionName)
            }
            val tagName = obj.optString("tag_name").trim()
            val remoteSemVer = SemVer.parse(tagName)
                ?: return OtaCheckResult.Error("Unrecognized release tag: $tagName")

            // CRITICAL: Strict latest-only check — ONLY prompt when remoteVersion > currentVersion
            if (remoteSemVer <= currentSemVer) {
                return OtaCheckResult.UpToDate(currentVersionName, tagName)
            }

            val assets = obj.optJSONArray("assets")
            var chosenName = ""
            var chosenUrl = ""
            var chosenSize = -1L

            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val dlUrl = asset.optString("browser_download_url")
                    val state = asset.optString("state", "uploaded")
                    if (name.endsWith(".apk", ignoreCase = true) &&
                        dlUrl.startsWith("https://") &&
                        state.equals("uploaded", ignoreCase = true)
                    ) {
                        chosenName = name
                        chosenUrl = dlUrl
                        chosenSize = asset.optLong("size", -1L)
                        break
                    }
                }
            }

            if (chosenUrl.isBlank()) {
                return OtaCheckResult.Error("Release $tagName does not contain a signed APK asset yet.")
            }

            val notes = obj.optString("body").orEmpty().trim()
            val sha256 = extractSha256FromReleaseNotes(notes)

            OtaCheckResult.UpdateAvailable(
                OtaReleaseCandidate(
                    tagName = tagName,
                    remoteVersion = remoteSemVer,
                    currentVersion = currentSemVer,
                    releaseTitle = obj.optString("name").ifBlank { "Ayush Khoj $tagName" },
                    releaseNotes = notes.ifBlank { "Security hardening, performance optimizations, and stability improvements." },
                    apkName = chosenName,
                    apkDownloadUrl = chosenUrl,
                    apkSizeBytes = chosenSize,
                    expectedSha256 = sha256,
                    htmlUrl = obj.optString("html_url")
                )
            )
        }.getOrElse { err ->
            OtaCheckResult.Error(err.message ?: "Malformed GitHub release metadata")
        }
    }

    fun extractSha256FromReleaseNotes(notes: String): String? {
        if (notes.isBlank()) return null
        val match = SHA256_REGEX.find(notes)
        return match?.groupValues?.getOrNull(1)?.lowercase()
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        client: OkHttpClient,
        candidate: OtaReleaseCandidate,
        onProgress: (OtaDownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(candidate.apkDownloadUrl.startsWith("https://")) {
                "Refusing non-HTTPS APK update URL"
            }
            val updateDir = File(context.filesDir, "ota_updates").apply { if (!exists()) mkdirs() }
            // Clear stale previous update APKs to keep storage lean
            updateDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }

            val safeFileName = candidate.apkName
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "ayush_khoj_${candidate.remoteVersion}.apk" }
            val targetFile = File(updateDir, safeFileName)
            require(targetFile.canonicalPath.startsWith(updateDir.canonicalPath)) {
                "Invalid update file destination"
            }
            val partFile = File(updateDir, "$safeFileName.part")

            val request = Request.Builder()
                .url(candidate.apkDownloadUrl)
                .header("User-Agent", "${BrowserConfig.APP_DISPLAY_NAME}/${candidate.currentVersion}")
                .build()

            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "APK download failed (HTTP ${response.code})" }
                val body = response.body ?: error("Empty APK response stream")
                val total = body.contentLength().takeIf { it > 0L } ?: candidate.apkSizeBytes
                var downloaded = 0L
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(32 * 1024)
                var lastEmitTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 120L || (total > 0L && downloaded >= total)) {
                                lastEmitTime = now
                                onProgress(
                                    OtaDownloadProgress(
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        stageLabel = "Downloading ${candidate.tagName}…"
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                onProgress(
                    OtaDownloadProgress(
                        downloadedBytes = downloaded,
                        totalBytes = total.coerceAtLeast(downloaded),
                        stageLabel = "Verifying APK integrity…"
                    )
                )

                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                val expected = candidate.expectedSha256
                if (!expected.isNullOrBlank() && !actualSha256.equals(expected, ignoreCase = true)) {
                    partFile.delete()
                    error("SHA-256 verification failed! Downloaded APK did not match official release checksum.")
                }

                // Validate archive packageName matches com.ayushkhoj.browser before handing off to PackageInstaller
                @Suppress("DEPRECATION")
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageArchiveInfo(
                        partFile.absolutePath,
                        PackageManager.PackageInfoFlags.of(0L)
                    )
                } else {
                    context.packageManager.getPackageArchiveInfo(partFile.absolutePath, 0)
                }
                if (pkgInfo != null && pkgInfo.packageName != context.packageName) {
                    partFile.delete()
                    error("Package identity mismatch (${pkgInfo.packageName}). Update aborted.")
                }

                if (targetFile.exists()) targetFile.delete()
                check(partFile.renameTo(targetFile) || run {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                    true
                }) { "Could not finalize downloaded APK" }
            }

            targetFile
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): OtaInstallLaunchResult {
        if (!apkFile.exists()) {
            return OtaInstallLaunchResult.Error("Update APK file not found on disk")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return OtaInstallLaunchResult.NeedsInstallPermission(settingsIntent)
        }

        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            OtaInstallLaunchResult.InstallerOpened
        }.getOrElse { err ->
            OtaInstallLaunchResult.Error(err.message ?: "Unable to launch package installer")
        }
    }
}
