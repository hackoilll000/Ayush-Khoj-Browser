package com.example.privacy

/**
 * Dedicated Brave Shields-inspired YouTube compatibility & ad-filtering manager.
 * Intercepts and blocks YouTube video ads, tracking beacons, and sponsored banners
 * while preserving core video playback, audio, captions, quality selectors, and full screen.
 */
object YouTubeCompatibilityManager {

    private val youtubeAdDomains = listOf(
        "youtube.com/api/stats/ads",
        "youtube.com/ptracking",
        "youtube.com/pagead",
        "googleads.g.doubleclick.net",
        "static.doubleclick.net",
        "youtube.com/ads",
        "imasdk.googleapis.com"
    )

    fun isYouTubeDomain(host: String): Boolean {
        val h = host.lowercase()
        return h.contains("youtube.com") || h.contains("googlevideo.com") || h.contains("youtu.be")
    }

    fun shouldBlockYouTubeRequest(url: String, host: String): Boolean {
        if (!isYouTubeDomain(host)) return false
        val lower = url.lowercase()
        // Never block actual video media streams (videoplayback with m4s/webm/mp4 chunks)
        if (lower.contains("videoplayback") && (lower.contains("mime=video") || lower.contains("mime=audio") || lower.contains("range="))) {
            return false
        }
        return youtubeAdDomains.any { lower.contains(it) }
    }

    const val YOUTUBE_AD_BLOCK_CSS = """
        #player-ads, .video-ads, ytd-companion-slot-renderer, ytd-action-companion-ad-renderer,
        ytd-display-ad-renderer, ytd-banner-promo-renderer, ytd-statement-banner-renderer,
        .ytp-ad-module, .ytp-ad-overlay-container, .ytp-ad-image-overlay, #merch-shelf {
            display: none !important;
            visibility: hidden !important;
            opacity: 0 !important;
            pointer-events: none !important;
        }
    """

    const val YOUTUBE_AD_SKIP_SCRIPT = """
        (function() {
            setInterval(function() {
                var skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
                if (skipBtn) { skipBtn.click(); }
                var video = document.querySelector('video');
                if (video && document.querySelector('.ad-showing')) {
                    video.currentTime = video.duration || video.currentTime + 10;
                }
            }, 300);
        })();
    """
}
