package com.example.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.core.config.DownloadCategory
import com.example.core.config.DownloadStatus
import com.example.core.preferences.BrowserPreferences
import com.example.data.local.entity.DownloadEntity
import com.example.data.repository.DownloadRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Live telemetry emitted for active downloads (no extra database churn).
 */
data class DownloadLiveMetrics(
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L,
    val activeStreams: Int = 1,
    val isParallel: Boolean = false
) {
    fun formatSpeed(): String = formatBytesRate(speedBytesPerSec)

    fun formatEta(): String = when {
        etaSeconds < 0 -> ""
        etaSeconds < 60 -> "${etaSeconds}s left"
        etaSeconds < 3600 -> "${etaSeconds / 60}m ${etaSeconds % 60}s left"
        else -> "${etaSeconds / 3600}h ${(etaSeconds % 3600) / 60}m left"
    }

    companion object {
        fun formatBytesRate(bytesPerSec: Long): String = when {
            bytesPerSec >= 1_048_576L -> "%.2f MB/s".format(bytesPerSec / 1_048_576.0)
            bytesPerSec >= 1024L -> "%.0f KB/s".format(bytesPerSec / 1024.0)
            bytesPerSec > 0L -> "$bytesPerSec B/s"
            else -> "Starting…"
        }
    }
}

/**
 * Private In-App Download Engine:
 * - Saves ALL downloads strictly into app-private storage (`context.filesDir/AyushKhojDownloads/<category>/`)
 * - Never writes to public Downloads / Gallery automatically
 * - Atomic `.part` temp writing + final rename to clean unique file name
 * - StatFs low-storage pre-check (never silently falls back to external storage)
 * - Supports HTTP/HTTPS multi-stream Range downloads + `data:` base64/SVG media URLs
 */
class DownloadEngine(
    private val context: Context,
    private val repository: DownloadRepository,
    private val client: OkHttpClient,
    private val preferencesProvider: () -> BrowserPreferences = { BrowserPreferences() }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()

    private val _liveMetrics = MutableStateFlow<Map<Long, DownloadLiveMetrics>>(emptyMap())
    val liveMetrics: StateFlow<Map<Long, DownloadLiveMetrics>> = _liveMetrics.asStateFlow()

    companion object {
        const val PRIVATE_ROOT_DIR = "AyushKhojDownloads"
        const val MAX_PARALLEL_STREAMS = 6
        const val PARALLEL_THRESHOLD_BYTES = 512L * 1024L
        private const val BUFFER_BYTES = 64 * 1024
        private const val MIN_STORAGE_BUFFER_BYTES = 10L * 1024L * 1024L
        private const val NOTIF_CHANNEL_ID = "ayushkhoj_downloads"
    }

    fun getPrivateRootDir(): File = File(context.filesDir, PRIVATE_ROOT_DIR).apply {
        if (!exists()) mkdirs()
    }

    fun getPrivateCategoryDir(category: String): File {
        val safeCat = category.lowercase().replace(Regex("[^a-z0-9_-]"), "_").ifBlank { "other" }
        return File(getPrivateRootDir(), safeCat).apply { if (!exists()) mkdirs() }
    }

    fun guessFileName(url: String, mimeType: String): String {
        if (url.startsWith("data:", ignoreCase = true)) {
            val mime = url.substringAfter("data:", "").substringBefore(';').substringBefore(',').lowercase()
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: if (mime.contains("svg")) "svg" else if (mime.contains("png")) "png" else "bin"
            return "media_${System.currentTimeMillis()}.$ext"
        }
        val pathSegment = runCatching {
            url.toUri().lastPathSegment
        }.getOrNull().orEmpty().substringBefore('?').replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (pathSegment.contains('.') && pathSegment.length > 3) return pathSegment.take(80)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType.lowercase())
            ?: when {
                mimeType.contains("gif", true) -> "gif"
                mimeType.contains("webp", true) -> "webp"
                mimeType.contains("png", true) -> "png"
                mimeType.contains("jpeg", true) || mimeType.contains("jpg", true) -> "jpg"
                mimeType.contains("mp4", true) -> "mp4"
                else -> "bin"
            }
        return "download_${System.currentTimeMillis()}.$ext"
    }

    fun categorize(fileName: String, mimeType: String): String {
        val lower = fileName.lowercase()
        val mime = mimeType.lowercase()
        return when {
            mime == "image/gif" || lower.endsWith(".gif") -> DownloadCategory.GIF.id
            mime.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") || lower.endsWith(".mov") -> DownloadCategory.VIDEO.id
            mime.startsWith("audio/") || lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") || lower.endsWith(".wav") || lower.endsWith(".ogg") -> DownloadCategory.AUDIO.id
            mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".svg") -> DownloadCategory.IMAGE.id
            lower.endsWith(".apk") -> DownloadCategory.APK.id
            lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z") || lower.endsWith(".tar") || lower.endsWith(".gz") -> DownloadCategory.ARCHIVE.id
            mime.contains("pdf") || lower.endsWith(".pdf") || lower.endsWith(".doc") || lower.endsWith(".docx") || lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".json") || lower.endsWith(".csv") -> DownloadCategory.DOCUMENT.id
            else -> DownloadCategory.OTHER.id
        }
    }

    fun resolveUniqueTargetFile(dir: File, desiredName: String): File {
        val clean = desiredName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "file_${System.currentTimeMillis()}.bin" }
        var candidate = File(dir, clean)
        val dot = clean.lastIndexOf('.')
        val base = if (dot > 0) clean.substring(0, dot) else clean
        val ext = if (dot > 0) clean.substring(dot) else ""
        var counter = 1
        while (candidate.exists() || File(dir, "${candidate.name}.part").exists()) {
            candidate = File(dir, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    fun enqueueAndStart(
        url: String,
        customFileName: String? = null,
        mimeType: String = "application/octet-stream",
        sourcePageUrl: String = "",
        mediaWidth: Int = 0,
        mediaHeight: Int = 0
    ) {
        scope.launch {
            val sanitizedCustom = customFileName?.trim()?.replace(Regex("[^a-zA-Z0-9._ -]"), "_")?.takeIf { it.isNotBlank() }
            val safeNameBase = sanitizedCustom ?: guessFileName(url, mimeType)
            val category = categorize(safeNameBase, mimeType)
            val dir = getPrivateCategoryDir(category)
            val target = resolveUniqueTargetFile(dir, safeNameBase)

            val id = repository.enqueue(
                DownloadEntity(
                    url = url,
                    fileName = target.name,
                    mimeType = mimeType,
                    category = category,
                    savePath = target.absolutePath,
                    status = DownloadStatus.QUEUED.id,
                    isPrivate = true,
                    mediaWidth = mediaWidth,
                    mediaHeight = mediaHeight,
                    sourcePageUrl = sourcePageUrl
                )
            )
            startDownload(id)
        }
    }

    fun startDownload(id: Long) {
        if (activeJobs[id]?.isActive == true) return
        val job = scope.launch {
            val entity = repository.getById(id) ?: return@launch
            try {
                // Ensure path is strictly inside app-private filesDir
                val targetFile = File(entity.savePath)
                require(targetFile.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                    "Security error: Refusing non-private download path"
                }
                targetFile.parentFile?.mkdirs()

                if (entity.url.startsWith("data:", ignoreCase = true)) {
                    handleDataUriDownload(entity, targetFile)
                    return@launch
                }

                if (!entity.url.startsWith("https://") && !entity.url.startsWith("http://")) {
                    repository.updateStatus(id, DownloadStatus.FAILED.id, "Unsupported URL scheme")
                    maybeNotify(entity.fileName, "Unsupported URL scheme", false)
                    return@launch
                }

                repository.updateStatus(id, DownloadStatus.DOWNLOADING.id)
                val partFile = File("${targetFile.absolutePath}.part")
                val existingBytes = if (partFile.exists() && entity.status == DownloadStatus.PAUSED.id) partFile.length() else 0L
                val probe = if (existingBytes == 0L) probeServer(entity.url) else ProbeResult(false, -1L)

                if (!hasEnoughPrivateStorage(probe.contentLength)) {
                    repository.updateStatus(id, DownloadStatus.FAILED.id, "Insufficient private app storage space")
                    maybeNotify(entity.fileName, "Insufficient device storage", false)
                    return@launch
                }

                val finalDownloaded = if (probe.supportsRanges && probe.contentLength >= PARALLEL_THRESHOLD_BYTES) {
                    val streams = when {
                        probe.contentLength >= 8L * 1024 * 1024 -> MAX_PARALLEL_STREAMS
                        probe.contentLength >= 2L * 1024 * 1024 -> 4
                        else -> 2
                    }
                    downloadParallel(id, entity.url, partFile, probe.contentLength, streams)
                } else {
                    downloadSingleStream(id, entity.url, partFile, existingBytes)
                }

                // Atomic move `.part` -> final path
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                val sha256 = computeSha256(targetFile)
                val resolvedMime = if (entity.mimeType == "application/octet-stream" && !probe.contentType.isNullOrBlank()) {
                    probe.contentType
                } else {
                    entity.mimeType
                }
                val resolvedCat = categorize(targetFile.name, resolvedMime)
                val completed = entity.copy(
                    mimeType = resolvedMime,
                    category = resolvedCat,
                    downloadedBytes = finalDownloaded,
                    totalBytes = if (probe.contentLength > 0) probe.contentLength else finalDownloaded,
                    status = DownloadStatus.COMPLETED.id,
                    sha256Checksum = sha256,
                    completedAt = System.currentTimeMillis(),
                    errorMessage = null
                )
                repository.update(completed)
                maybeNotify(completed.fileName, "Saved safely in Private Library", true)
            } catch (_: CancellationException) {
                repository.updateStatus(id, DownloadStatus.PAUSED.id)
            } catch (e: Exception) {
                repository.updateStatus(id, DownloadStatus.FAILED.id, e.message ?: "Download failed")
                maybeNotify(entity.fileName, e.message ?: "Download failed", false)
            } finally {
                activeJobs.remove(id)
                _liveMetrics.update { it - id }
            }
        }
        activeJobs[id] = job
    }

    private suspend fun handleDataUriDownload(entity: DownloadEntity, targetFile: File) {
        repository.updateStatus(entity.id, DownloadStatus.DOWNLOADING.id)
        val raw = entity.url
        val meta = raw.substringAfter("data:", "").substringBefore(',')
        val payload = raw.substringAfter(',', "")
        val bytes = if (meta.contains(";base64", ignoreCase = true)) {
            Base64.decode(payload, Base64.DEFAULT)
        } else {
            java.net.URLDecoder.decode(payload, "UTF-8").toByteArray(Charsets.UTF_8)
        }
        if (!hasEnoughPrivateStorage(bytes.size.toLong())) {
            repository.updateStatus(entity.id, DownloadStatus.FAILED.id, "Insufficient private storage")
            return
        }
        val partFile = File("${targetFile.absolutePath}.part")
        partFile.writeBytes(bytes)
        partFile.renameTo(targetFile)
        val sha256 = computeSha256(targetFile)
        repository.update(
            entity.copy(
                downloadedBytes = bytes.size.toLong(),
                totalBytes = bytes.size.toLong(),
                status = DownloadStatus.COMPLETED.id,
                sha256Checksum = sha256,
                completedAt = System.currentTimeMillis(),
                errorMessage = null
            )
        )
        maybeNotify(entity.fileName, "Saved safely in Private Library", true)
    }

    fun hasEnoughPrivateStorage(expectedBytes: Long): Boolean = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        val avail = stat.availableBytes
        val needed = (if (expectedBytes > 0L) expectedBytes else 0L) + MIN_STORAGE_BUFFER_BYTES
        avail > needed
    }.getOrDefault(true)

    fun getPrivateStorageUsageBytes(): Long = calculateDirSize(getPrivateRootDir())

    fun getDownloadCacheBytes(): Long {
        val partBytes = getPrivateRootDir().walkTopDown().filter { it.isFile && it.name.endsWith(".part") }.sumOf { it.length() }
        val httpCache = File(context.cacheDir, "http_cache")
        return partBytes + calculateDirSize(httpCache)
    }

    fun clearDownloadCache(): Long {
        var cleared = 0L
        getPrivateRootDir().walkTopDown().filter { it.isFile && it.name.endsWith(".part") }.forEach { part ->
            val len = part.length()
            if (part.delete()) cleared += len
        }
        val httpCache = File(context.cacheDir, "http_cache")
        if (httpCache.exists()) {
            val len = calculateDirSize(httpCache)
            if (httpCache.deleteRecursively()) cleared += len
        }
        return cleared
    }

    suspend fun syncMissingFiles(items: List<DownloadEntity>): Int {
        var missingCount = 0
        items.filter { it.status == DownloadStatus.COMPLETED.id }.forEach { dl ->
            val f = File(dl.savePath)
            if (!f.exists() || f.length() == 0L) {
                missingCount++
                repository.updateStatus(dl.id, DownloadStatus.FAILED.id, "File missing or corrupted on disk")
            }
        }
        return missingCount
    }

    suspend fun renameDownload(item: DownloadEntity, newNameRaw: String): Result<String> = runCatching {
        val cleanName = newNameRaw.trim().replace(Regex("[^a-zA-Z0-9._ -]"), "_")
        require(cleanName.isNotBlank()) { "Filename cannot be empty" }
        val oldFile = File(item.savePath)
        val dir = oldFile.parentFile ?: getPrivateCategoryDir(item.category)
        val uniqueTarget = resolveUniqueTargetFile(dir, cleanName)
        if (oldFile.exists()) {
            if (!oldFile.renameTo(uniqueTarget)) {
                error("Could not rename file on disk")
            }
        }
        repository.renameFile(item.id, uniqueTarget.name, uniqueTarget.absolutePath)
        uniqueTarget.name
    }

    suspend fun deleteMany(items: List<DownloadEntity>) {
        items.forEach { dl ->
            activeJobs[dl.id]?.cancel()
            runCatching { File(dl.savePath).delete() }
            runCatching { File("${dl.savePath}.part").delete() }
        }
        repository.deleteMany(items.map { it.id })
    }

    suspend fun clearAllPrivateDownloads(items: List<DownloadEntity>) {
        deleteMany(items)
        runCatching { getPrivateRootDir().deleteRecursively() }
        getPrivateRootDir()
    }

    private fun calculateDirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun maybeNotify(fileName: String, text: String, success: Boolean) {
        val prefs = preferencesProvider()
        if (!prefs.mediaDownloadNotifications) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    NOTIF_CHANNEL_ID,
                    "Private Downloads",
                    NotificationManager.IMPORTANCE_LOW
                )
                nm.createNotificationChannel(channel)
            }
            val notif = NotificationCompat.Builder(context, NOTIF_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(if (success) "Downloaded: $fileName" else "Download failed: $fileName")
                .setContentText(text)
                .setAutoCancel(true)
                .build()
            nm.notify(fileName.hashCode(), notif)
        }
    }

    private data class ProbeResult(val supportsRanges: Boolean, val contentLength: Long, val contentType: String? = null)

    private fun probeServer(url: String): ProbeResult = runCatching {
        val req = Request.Builder().url(url).head().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@runCatching ProbeResult(false, -1L, null)
            val acceptRanges = res.header("Accept-Ranges").orEmpty().equals("bytes", ignoreCase = true)
            val contentLength = res.header("Content-Length")?.toLongOrNull() ?: -1L
            val contentType = res.header("Content-Type")?.substringBefore(';')?.trim()
            ProbeResult(acceptRanges && contentLength > 0L, contentLength, contentType)
        }
    }.getOrDefault(ProbeResult(false, -1L))

    private suspend fun downloadParallel(
        id: Long,
        url: String,
        file: File,
        totalBytes: Long,
        streamCount: Int
    ): Long = coroutineScope {
        RandomAccessFile(file, "rw").use { it.setLength(totalBytes) }
        val totalRead = AtomicLong(0L)
        val lastEmitMs = AtomicLong(System.currentTimeMillis())
        val lastEmitBytes = AtomicLong(0L)
        val chunkSize = totalBytes / streamCount

        val jobs = (0 until streamCount).map { idx ->
            val start = idx * chunkSize
            val end = if (idx == streamCount - 1) totalBytes - 1L else ((idx + 1) * chunkSize - 1L)
            async(Dispatchers.IO) {
                val req = Request.Builder()
                    .url(url)
                    .header("Range", "bytes=$start-$end")
                    .build()
                client.newCall(req).execute().use { response ->
                    if (response.code != 206 && !response.isSuccessful) {
                        error("HTTP ${response.code} on stream ${idx + 1}")
                    }
                    val body = response.body ?: error("Empty body on stream ${idx + 1}")
                    RandomAccessFile(file, "rw").use { raf ->
                        raf.seek(start)
                        val buf = ByteArray(BUFFER_BYTES)
                        body.byteStream().use { input ->
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                raf.write(buf, 0, read)
                                val current = totalRead.addAndGet(read.toLong())
                                val now = System.currentTimeMillis()
                                val prev = lastEmitMs.get()
                                val elapsed = now - prev
                                if (elapsed >= 250L && lastEmitMs.compareAndSet(prev, now)) {
                                    val prevBytes = lastEmitBytes.getAndSet(current)
                                    val delta = (current - prevBytes).coerceAtLeast(0L)
                                    val speed = (delta * 1000L) / elapsed.coerceAtLeast(1L)
                                    val remaining = (totalBytes - current).coerceAtLeast(0L)
                                    val eta = if (speed > 0L) remaining / speed else -1L
                                    _liveMetrics.update {
                                        it + (id to DownloadLiveMetrics(speed, eta, streamCount, isParallel = true))
                                    }
                                    repository.updateProgress(id, current, totalBytes, DownloadStatus.DOWNLOADING.id)
                                }
                            }
                        }
                    }
                }
            }
        }
        jobs.awaitAll()
        totalRead.get()
    }

    private suspend fun downloadSingleStream(
        id: Long,
        url: String,
        file: File,
        existingBytes: Long
    ): Long {
        val reqBuilder = Request.Builder().url(url)
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }
        client.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful && response.code != 206) {
                error("HTTP ${response.code}")
            }
            val body = response.body ?: error("Empty response")
            val resumed = response.code == 206
            val total = if (resumed && body.contentLength() > 0) existingBytes + body.contentLength() else body.contentLength()
            var downloaded = if (resumed) existingBytes else 0L
            var lastEmit = System.currentTimeMillis()
            var lastBytes = downloaded

            RandomAccessFile(file, "rw").use { raf ->
                if (resumed) raf.seek(existingBytes) else raf.setLength(0L)
                val buffer = ByteArray(BUFFER_BYTES)
                body.byteStream().use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        raf.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        val elapsed = now - lastEmit
                        if (elapsed >= 250L) {
                            val speed = ((downloaded - lastBytes).coerceAtLeast(0L) * 1000L) / elapsed.coerceAtLeast(1L)
                            val eta = if (total > 0 && speed > 0L) (total - downloaded).coerceAtLeast(0L) / speed else -1L
                            lastEmit = now
                            lastBytes = downloaded
                            _liveMetrics.update {
                                it + (id to DownloadLiveMetrics(speed, eta, activeStreams = 1, isParallel = false))
                            }
                            repository.updateProgress(id, downloaded, total, DownloadStatus.DOWNLOADING.id)
                        }
                    }
                }
            }
            return downloaded
        }
    }

    fun pause(id: Long) {
        activeJobs[id]?.cancel()
    }

    fun cancelAndRemove(id: Long) {
        activeJobs[id]?.cancel()
        scope.launch {
            repository.getById(id)?.let { item ->
                runCatching { File(item.savePath).delete() }
                runCatching { File("${item.savePath}.part").delete() }
            }
            repository.delete(id)
        }
    }

    private fun computeSha256(file: File): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16384)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }.take(16)
    }.getOrDefault("")
}
