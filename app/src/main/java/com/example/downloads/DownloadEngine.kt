package com.example.downloads

import android.content.Context
import android.os.Environment
import android.webkit.MimeTypeMap
import com.example.core.config.DownloadCategory
import com.example.core.config.DownloadStatus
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
 * Turbo Multi-Stream Parallel HTTP Range Download Manager.
 * Probes servers via HEAD for `Accept-Ranges: bytes` and splits large files (>= 512 KB)
 * across up to 6 concurrent HTTP Range worker coroutines writing into a pre-allocated file.
 * Automatically falls back to resumable single-stream mode when servers disallow range requests.
 */
class DownloadEngine(
    private val context: Context,
    private val repository: DownloadRepository,
    private val client: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()

    private val _liveMetrics = MutableStateFlow<Map<Long, DownloadLiveMetrics>>(emptyMap())
    val liveMetrics: StateFlow<Map<Long, DownloadLiveMetrics>> = _liveMetrics.asStateFlow()

    companion object {
        const val MAX_PARALLEL_STREAMS = 6
        const val PARALLEL_THRESHOLD_BYTES = 512L * 1024L
        private const val BUFFER_BYTES = 64 * 1024
    }

    fun guessFileName(url: String, mimeType: String): String {
        val pathSegment = runCatching {
            android.net.Uri.parse(url).lastPathSegment
        }.getOrNull().orEmpty().substringBefore('?').replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (pathSegment.contains('.') && pathSegment.length > 3) return pathSegment.take(80)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "bin"
        return "download_${System.currentTimeMillis()}.$ext"
    }

    fun categorize(fileName: String, mimeType: String): String {
        val lower = fileName.lowercase()
        val mime = mimeType.lowercase()
        return when {
            mime.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") -> DownloadCategory.VIDEO.id
            mime.startsWith("audio/") || lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") -> DownloadCategory.AUDIO.id
            mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".webp") -> DownloadCategory.IMAGE.id
            lower.endsWith(".apk") -> DownloadCategory.APK.id
            lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z") || lower.endsWith(".tar") -> DownloadCategory.ARCHIVE.id
            mime.contains("pdf") || lower.endsWith(".pdf") || lower.endsWith(".doc") || lower.endsWith(".docx") || lower.endsWith(".txt") -> DownloadCategory.DOCUMENT.id
            else -> DownloadCategory.OTHER.id
        }
    }

    fun enqueueAndStart(url: String, customFileName: String? = null, mimeType: String = "application/octet-stream") {
        scope.launch {
            val safeName = customFileName?.trim()?.replace(Regex("[^a-zA-Z0-9._ -]"), "_")?.takeIf { it.isNotBlank() }
                ?: guessFileName(url, mimeType)
            val category = categorize(safeName, mimeType)
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "AyushKhoj")
            if (!dir.exists()) dir.mkdirs()
            val target = File(dir, safeName)

            val id = repository.enqueue(
                DownloadEntity(
                    url = url,
                    fileName = safeName,
                    mimeType = mimeType,
                    category = category,
                    savePath = target.absolutePath,
                    status = DownloadStatus.QUEUED.id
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
                if (!entity.url.startsWith("https://") && !entity.url.startsWith("http://")) {
                    repository.updateStatus(id, DownloadStatus.FAILED.id, "Unsupported URL scheme")
                    return@launch
                }
                val file = File(entity.savePath)
                file.parentFile?.mkdirs()
                repository.updateStatus(id, DownloadStatus.DOWNLOADING.id)

                val existingBytes = if (file.exists() && entity.status == DownloadStatus.PAUSED.id) file.length() else 0L
                val probe = if (existingBytes == 0L) probeServer(entity.url) else ProbeResult(false, -1L)

                val finalDownloaded = if (probe.supportsRanges && probe.contentLength >= PARALLEL_THRESHOLD_BYTES) {
                    val streams = when {
                        probe.contentLength >= 8L * 1024 * 1024 -> MAX_PARALLEL_STREAMS
                        probe.contentLength >= 2L * 1024 * 1024 -> 4
                        else -> 2
                    }
                    downloadParallel(id, entity.url, file, probe.contentLength, streams)
                } else {
                    downloadSingleStream(id, entity.url, file, existingBytes)
                }

                val sha256 = computeSha256(file)
                repository.update(
                    entity.copy(
                        downloadedBytes = finalDownloaded,
                        totalBytes = if (probe.contentLength > 0) probe.contentLength else finalDownloaded,
                        status = DownloadStatus.COMPLETED.id,
                        sha256Checksum = sha256,
                        completedAt = System.currentTimeMillis(),
                        errorMessage = null
                    )
                )
            } catch (_: CancellationException) {
                repository.updateStatus(id, DownloadStatus.PAUSED.id)
            } catch (e: Exception) {
                repository.updateStatus(id, DownloadStatus.FAILED.id, e.message ?: "Download failed")
            } finally {
                activeJobs.remove(id)
                _liveMetrics.update { it - id }
            }
        }
        activeJobs[id] = job
    }

    private data class ProbeResult(val supportsRanges: Boolean, val contentLength: Long)

    private fun probeServer(url: String): ProbeResult = runCatching {
        val req = Request.Builder().url(url).head().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@runCatching ProbeResult(false, -1L)
            val acceptRanges = res.header("Accept-Ranges").orEmpty().equals("bytes", ignoreCase = true)
            val contentLength = res.header("Content-Length")?.toLongOrNull() ?: -1L
            ProbeResult(acceptRanges && contentLength > 0L, contentLength)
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
