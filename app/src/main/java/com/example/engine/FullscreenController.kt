package com.example.engine

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FullscreenSession(
    val customView: View? = null,
    val callback: WebChromeClient.CustomViewCallback? = null,
    val isActive: Boolean = false
)

/**
 * Centralized Fullscreen Playback & Web Game Controller.
 * Fixes WebChromeClient.onShowCustomView / onHideCustomView so HTML5 <video>,
 * YouTube embeds, and browser games enter genuine immersive fullscreen and cleanly
 * restore system bars, orientation, and view hierarchy on exit or Back press.
 */
class FullscreenController {
    private val _session = MutableStateFlow(FullscreenSession())
    val session: StateFlow<FullscreenSession> = _session.asStateFlow()

    fun enterFullscreen(
        customView: View?,
        callback: WebChromeClient.CustomViewCallback?
    ) {
        if (customView == null) {
            callback?.onCustomViewHidden()
            return
        }
        // Cleanly release any previous orphaned custom view
        val previous = _session.value
        if (previous.isActive && previous.customView !== customView) {
            runCatching { (previous.customView?.parent as? ViewGroup)?.removeView(previous.customView) }
            runCatching { previous.callback?.onCustomViewHidden() }
        }
        (customView.parent as? ViewGroup)?.removeView(customView)
        _session.value = FullscreenSession(
            customView = customView,
            callback = callback,
            isActive = true
        )
    }

    fun exitFullscreen(notifyWebKit: Boolean = true) {
        val current = _session.value
        if (!current.isActive && current.customView == null) return
        runCatching { (current.customView?.parent as? ViewGroup)?.removeView(current.customView) }
        if (notifyWebKit) {
            runCatching { current.callback?.onCustomViewHidden() }
        }
        _session.value = FullscreenSession(customView = null, callback = null, isActive = false)
    }

    fun applySystemBarsForFullscreen(activity: Activity?, enter: Boolean, allowSensorLandscape: Boolean = false) {
        activity ?: return
        val window = activity.window ?: return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (enter) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (allowSensorLandscape) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            if (allowSensorLandscape) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
}
