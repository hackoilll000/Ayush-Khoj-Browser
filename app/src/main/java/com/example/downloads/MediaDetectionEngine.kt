package com.example.downloads

import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class DetectedMediaType {
    IMAGE,
    GIF,
    VIDEO,
    UNKNOWN
}

data class MediaCandidate(
    val url: String,
    val label: String,
    val mimeType: String = "",
    val width: Int = 0,
    val height: Int = 0
)

data class DetectedMediaInfo(
    val type: DetectedMediaType,
    val primaryUrl: String,
    val pageUrl: String,
    val domain: String,
    val fileName: String,
    val mimeType: String,
    val width: Int = 0,
    val height: Int = 0,
    val durationSeconds: Double = 0.0,
    val contentLengthBytes: Long = -1L,
    val httpStatus: Int = 0,
    val requiresAuth: Boolean = false,
    val isSegmentedStream: Boolean = false,
    val isDownloadable: Boolean = true,
    val restrictionReason: String? = null,
    val candidates: List<MediaCandidate> = emptyList(),
    val isResolving: Boolean = true
) {
    fun formatResolution(): String =
        if (width > 0 && height > 0) "$width × $height" else "Unknown"

    fun formatSize(): String = when {
        contentLengthBytes >= 1_048_576L -> String.format(Locale.US, "%.2f MB", contentLengthBytes / 1_048_576.0)
        contentLengthBytes >= 1024L -> String.format(Locale.US, "%.0f KB", contentLengthBytes / 1024.0)
        contentLengthBytes > 0L -> "$contentLengthBytes B"
        else -> "Unknown"
    }

    fun formatFormatLabel(): String {
        val m = mimeType.lowercase()
        return when {
            m.contains("gif") || primaryUrl.lowercase().contains(".gif") -> "GIF"
            m.contains("webp") -> "WebP"
            m.contains("avif") -> "AVIF"
            m.contains("png") -> "PNG"
            m.contains("jpeg") || m.contains("jpg") -> "JPEG"
            m.contains("svg") -> "SVG"
            m.contains("bmp") -> "BMP"
            m.contains("icon") || m.contains("ico") -> "ICO"
            m.contains("mp4") -> "MP4"
            m.contains("webm") -> "WebM"
            m.contains("ogg") -> "OGG"
            else -> mimeType.substringAfter('/').uppercase().ifBlank { type.name }
        }
    }
}

/**
 * Universal Long-Press Media Detection & Resolution Engine.
 * Supports HitTestResult + safe coordinate-scoped DOM inspection for img, picture/source, srcset,
 * lazy-loaded data-src, background-image, SVG, GIF, video, and transparent YouTube/DRM handling.
 */
object MediaDetectionEngine {

    private val restrictedStreamingDomains = listOf(
        "youtube.com", "youtu.be", "googlevideo.com", "netflix.com",
        "primevideo.com", "hotstar.com", "disneyplus.com", "hulu.com",
        "vimeo.com", "dailymotion.com", "twitch.tv"
    )

    private val segmentedStreamExtensions = listOf(".m3u8", ".mpd", ".ism/manifest")

    fun buildDomInspectAtPointScript(cssX: Float, cssY: Float): String = """
        (function(){
            try {
                var el = document.elementFromPoint($cssX, $cssY);
                if (!el) return JSON.stringify({ found: false });

                function pickHighestSrcset(srcset) {
                    if (!srcset) return null;
                    var parts = srcset.split(',').map(function(p){ return p.trim(); }).filter(Boolean);
                    var best = null;
                    var bestW = -1;
                    parts.forEach(function(p){
                        var segs = p.split(/\s+/);
                        var u = segs[0];
                        var w = 0;
                        if (segs[1] && segs[1].endsWith('w')) w = parseInt(segs[1]) || 0;
                        else if (segs[1] && segs[1].endsWith('x')) w = Math.round((parseFloat(segs[1]) || 1) * 1000);
                        if (w >= bestW && u) { bestW = w; best = u; }
                    });
                    return best;
                }

                function absUrl(u) {
                    if (!u) return '';
                    try { return new URL(u, location.href).href; } catch(e) { return u; }
                }

                function checkBgImage(node) {
                    var cur = node;
                    for (var i = 0; i < 4 && cur; i++) {
                        var bg = getComputedStyle(cur).backgroundImage;
                        if (bg && bg !== 'none') {
                            var m = bg.match(/url\(['"]?([^'")]+)['"]?\)/i);
                            if (m && m[1]) return absUrl(m[1]);
                        }
                        cur = cur.parentElement;
                    }
                    return '';
                }

                var vid = el.closest('video') || (el.parentElement && el.parentElement.querySelector('video'));
                if (vid) {
                    var candidates = [];
                    if (vid.currentSrc) candidates.push({ url: absUrl(vid.currentSrc), label: 'Current Stream', mime: 'video/mp4', w: vid.videoWidth || 0, h: vid.videoHeight || 0 });
                    if (vid.src && vid.src !== vid.currentSrc) candidates.push({ url: absUrl(vid.src), label: 'Direct Video', mime: 'video/mp4', w: vid.videoWidth || 0, h: vid.videoHeight || 0 });
                    vid.querySelectorAll('source').forEach(function(s){
                        if (s.src) candidates.push({ url: absUrl(s.src), label: s.getAttribute('label') || s.type || 'Source', mime: s.type || 'video/mp4', w: vid.videoWidth || 0, h: vid.videoHeight || 0 });
                    });
                    var primaryVid = candidates.length ? candidates[0].url : absUrl(vid.poster || '');
                    return JSON.stringify({
                        found: !!primaryVid,
                        kind: 'video',
                        url: primaryVid,
                        poster: absUrl(vid.poster || ''),
                        width: vid.videoWidth || 0,
                        height: vid.videoHeight || 0,
                        duration: isFinite(vid.duration) ? vid.duration : 0,
                        pageUrl: location.href,
                        candidates: candidates
                    });
                }

                var img = el.closest('img');
                if (!img && el.parentElement) img = el.parentElement.querySelector('img');
                if (img) {
                    var candidates = [];
                    var pic = img.closest('picture');
                    if (pic) {
                        pic.querySelectorAll('source').forEach(function(s){
                            var best = pickHighestSrcset(s.srcset || s.getAttribute('data-srcset'));
                            if (best) candidates.push({ url: absUrl(best), label: s.type || 'Picture Source', mime: s.type || '', w: img.naturalWidth || 0, h: img.naturalHeight || 0 });
                        });
                    }
                    var srcsetBest = pickHighestSrcset(img.srcset || img.getAttribute('data-srcset'));
                    if (srcsetBest) candidates.push({ url: absUrl(srcsetBest), label: 'High-Res Srcset', mime: '', w: img.naturalWidth || 0, h: img.naturalHeight || 0 });
                    ['data-original','data-full-src','data-hi-res-src','data-lazy-src','data-src'].forEach(function(attr){
                        var v = img.getAttribute(attr);
                        if (v) candidates.push({ url: absUrl(v), label: attr, mime: '', w: img.naturalWidth || 0, h: img.naturalHeight || 0 });
                    });
                    if (img.currentSrc) candidates.push({ url: absUrl(img.currentSrc), label: 'Displayed', mime: '', w: img.naturalWidth || 0, h: img.naturalHeight || 0 });
                    if (img.src) candidates.push({ url: absUrl(img.src), label: 'Src', mime: '', w: img.naturalWidth || 0, h: img.naturalHeight || 0 });

                    var primaryImg = candidates.length ? candidates[0].url : '';
                    return JSON.stringify({
                        found: !!primaryImg,
                        kind: 'image',
                        url: primaryImg,
                        width: img.naturalWidth || img.width || 0,
                        height: img.naturalHeight || img.height || 0,
                        pageUrl: location.href,
                        candidates: candidates
                    });
                }

                var svg = el.closest('svg');
                if (svg) {
                    var xml = new XMLSerializer().serializeToString(svg);
                    var dataUrl = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(xml);
                    var rect = svg.getBoundingClientRect();
                    return JSON.stringify({
                        found: true,
                        kind: 'image',
                        url: dataUrl,
                        mime: 'image/svg+xml',
                        width: Math.round(rect.width || 0),
                        height: Math.round(rect.height || 0),
                        pageUrl: location.href,
                        candidates: [{ url: dataUrl, label: 'SVG Vector', mime: 'image/svg+xml', w: Math.round(rect.width || 0), h: Math.round(rect.height || 0) }]
                    });
                }

                var bgUrl = checkBgImage(el);
                if (bgUrl) {
                    return JSON.stringify({
                        found: true,
                        kind: 'image',
                        url: bgUrl,
                        pageUrl: location.href,
                        candidates: [{ url: bgUrl, label: 'Background Image', mime: '', w: 0, h: 0 }]
                    });
                }

                return JSON.stringify({ found: false, pageUrl: location.href });
            } catch(err) {
                return JSON.stringify({ found: false });
            }
        })();
    """.trimIndent()

    fun parseInitialInfo(
        domJsonRaw: String?,
        hitTestUrl: String?,
        hitTestIsImage: Boolean,
        currentPageUrl: String
    ): DetectedMediaInfo? {
        val cleaned = domJsonRaw?.trim()?.let {
            if (it.startsWith("\"") && it.endsWith("\"") && it.length >= 2) {
                it.substring(1, it.length - 1).replace("\\\"", "\"").replace("\\\\", "\\")
            } else it
        }.orEmpty()

        var url = ""
        var kind = if (hitTestIsImage) "image" else ""
        var width = 0
        var height = 0
        var duration = 0.0
        var mimeHint = ""
        val candidates = mutableListOf<MediaCandidate>()

        if (cleaned.startsWith("{")) {
            runCatching {
                val obj = JSONObject(cleaned)
                if (obj.optBoolean("found", false)) {
                    url = obj.optString("url")
                    kind = obj.optString("kind", kind)
                    width = obj.optInt("width", 0)
                    height = obj.optInt("height", 0)
                    duration = obj.optDouble("duration", 0.0)
                    mimeHint = obj.optString("mime", "")
                    val arr = obj.optJSONArray("candidates")
                    if (arr != null) {
                        val seen = HashSet<String>()
                        for (i in 0 until arr.length()) {
                            val c = arr.optJSONObject(i) ?: continue
                            val cu = c.optString("url")
                            if (cu.isNotBlank() && seen.add(cu)) {
                                candidates.add(
                                    MediaCandidate(
                                        url = cu,
                                        label = c.optString("label", "Source"),
                                        mimeType = c.optString("mime", ""),
                                        width = c.optInt("w", 0),
                                        height = c.optInt("h", 0)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (url.isBlank() && !hitTestUrl.isNullOrBlank()) {
            url = hitTestUrl
            kind = if (hitTestIsImage) "image" else guessKindFromUrl(url)
        }
        if (url.isBlank()) return null

        val mime = mimeHint.ifBlank { inferMimeType(url, kind) }
        val mediaType = classifyType(url, mime, kind)
        val domain = runCatching { currentPageUrl.toUri().host ?: url.toUri().host ?: "web" }.getOrDefault("web")
        val fileName = deriveFileName(url, mime, mediaType)

        val (downloadable, restriction, isSegmented) = evaluateDownloadEligibility(url, currentPageUrl, mediaType)

        return DetectedMediaInfo(
            type = mediaType,
            primaryUrl = url,
            pageUrl = currentPageUrl,
            domain = domain,
            fileName = fileName,
            mimeType = mime,
            width = width,
            height = height,
            durationSeconds = duration,
            isSegmentedStream = isSegmented,
            isDownloadable = downloadable,
            restrictionReason = restriction,
            candidates = candidates,
            isResolving = downloadable && url.startsWith("http")
        )
    }

    suspend fun resolveRemoteMetadata(
        initial: DetectedMediaInfo,
        client: OkHttpClient
    ): DetectedMediaInfo = withContext(Dispatchers.IO) {
        if (!initial.primaryUrl.startsWith("http://") && !initial.primaryUrl.startsWith("https://")) {
            return@withContext initial.copy(isResolving = false)
        }
        if (!initial.isDownloadable) {
            return@withContext initial.copy(isResolving = false)
        }

        runCatching {
            val probeClient = client.newBuilder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            val headReq = Request.Builder().url(initial.primaryUrl).head().build()
            probeClient.newCall(headReq).execute().use { res ->
                val status = res.code
                if (status == 401 || status == 403) {
                    return@withContext initial.copy(
                        httpStatus = status,
                        requiresAuth = true,
                        isDownloadable = false,
                        restrictionReason = "Website requires authentication or blocks direct download (HTTP $status).",
                        isResolving = false
                    )
                }
                val contentType = res.header("Content-Type")?.substringBefore(';')?.trim().orEmpty()
                val contentLength = res.header("Content-Length")?.toLongOrNull() ?: -1L
                val finalMime = contentType.ifBlank { initial.mimeType }
                val finalType = classifyType(initial.primaryUrl, finalMime, initial.type.name.lowercase())
                val finalName = parseDispositionFilename(res.header("Content-Disposition"))
                    ?: deriveFileName(initial.primaryUrl, finalMime, finalType)

                val segmented = segmentedStreamExtensions.any { initial.primaryUrl.lowercase().contains(it) } ||
                    finalMime.contains("mpegurl", true) || finalMime.contains("dash+xml", true)

                if (segmented) {
                    return@withContext initial.copy(
                        mimeType = finalMime,
                        type = finalType,
                        fileName = finalName,
                        contentLengthBytes = contentLength,
                        httpStatus = status,
                        isSegmentedStream = true,
                        isDownloadable = false,
                        restrictionReason = "Segmented adaptive stream (HLS/DASH) cannot be saved as a single direct file.",
                        isResolving = false
                    )
                }

                initial.copy(
                    mimeType = finalMime,
                    type = finalType,
                    fileName = finalName,
                    contentLengthBytes = contentLength,
                    httpStatus = status,
                    isDownloadable = status in 200..399,
                    restrictionReason = if (status >= 400) "Resource unavailable (HTTP $status)" else initial.restrictionReason,
                    isResolving = false
                )
            }
        }.getOrElse {
            initial.copy(isResolving = false)
        }
    }

    private fun evaluateDownloadEligibility(
        mediaUrl: String,
        pageUrl: String,
        type: DetectedMediaType
    ): Triple<Boolean, String?, Boolean> {
        val lowerMedia = mediaUrl.lowercase()
        val lowerPage = pageUrl.lowercase()

        if (lowerMedia.startsWith("blob:")) {
            val isRestrictedSite = restrictedStreamingDomains.any { lowerPage.contains(it) }
            val reason = if (isRestrictedSite) {
                "Media on this platform uses protected streaming and cannot be directly downloaded."
            } else {
                "Temporary browser blob stream cannot be downloaded reliably outside page context."
            }
            return Triple(false, reason, true)
        }

        if (segmentedStreamExtensions.any { lowerMedia.contains(it) }) {
            return Triple(false, "Segmented stream (.m3u8/.mpd) cannot be saved directly.", true)
        }

        if (type == DetectedMediaType.VIDEO && restrictedStreamingDomains.any { lowerPage.contains(it) || lowerMedia.contains(it) }) {
            return Triple(
                false,
                "Direct video download is unavailable for protected or platform-restricted streams. You can open, copy link, or share this video.",
                true
            )
        }

        return Triple(true, null, false)
    }

    private fun guessKindFromUrl(url: String): String {
        val lower = url.lowercase()
        return if (lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".ogg")) "video" else "image"
    }

    private fun inferMimeType(url: String, kind: String): String {
        val lower = url.lowercase()
        if (lower.startsWith("data:")) {
            val header = lower.substringAfter("data:").substringBefore(';').substringBefore(',')
            if (header.contains('/')) return header
        }
        return when {
            lower.contains(".gif") -> "image/gif"
            lower.contains(".webp") -> "image/webp"
            lower.contains(".avif") -> "image/avif"
            lower.contains(".png") -> "image/png"
            lower.contains(".svg") -> "image/svg+xml"
            lower.contains(".bmp") -> "image/bmp"
            lower.contains(".ico") -> "image/x-icon"
            lower.contains(".mp4") -> "video/mp4"
            lower.contains(".webm") -> "video/webm"
            lower.contains(".ogv") || lower.contains(".ogg") -> "video/ogg"
            kind == "video" -> "video/mp4"
            else -> {
                val ext = MimeTypeMap.getFileExtensionFromUrl(url)
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "image/jpeg"
            }
        }
    }

    private fun classifyType(url: String, mime: String, kind: String): DetectedMediaType {
        val m = mime.lowercase()
        val u = url.lowercase()
        return when {
            m == "image/gif" || u.substringBefore('?').endsWith(".gif") -> DetectedMediaType.GIF
            m.startsWith("video/") || kind == "video" -> DetectedMediaType.VIDEO
            m.startsWith("image/") || kind == "image" -> DetectedMediaType.IMAGE
            else -> DetectedMediaType.UNKNOWN
        }
    }

    private fun deriveFileName(url: String, mime: String, type: DetectedMediaType): String {
        if (url.startsWith("data:")) {
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "png"
            return "inline_media_${System.currentTimeMillis()}.$ext"
        }
        val segment = runCatching { url.toUri().lastPathSegment }.getOrNull()
            .orEmpty().substringBefore('?').replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (segment.contains('.') && segment.length > 3) return segment.take(72)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            ?: when (type) {
                DetectedMediaType.GIF -> "gif"
                DetectedMediaType.VIDEO -> "mp4"
                else -> "jpg"
            }
        return "media_${System.currentTimeMillis()}.$ext"
    }

    private fun parseDispositionFilename(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val match = Regex("""filename\*?=(?:UTF-8'')?"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE).find(header)
        return match?.groupValues?.getOrNull(1)?.trim()?.replace(Regex("[^a-zA-Z0-9._ -]"), "_")?.takeIf { it.isNotBlank() }
    }
}
