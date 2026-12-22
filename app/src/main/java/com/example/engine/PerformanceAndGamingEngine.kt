package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.PowerManager
import android.view.Choreographer
import com.example.core.config.NetworkProfileMode
import com.example.core.config.PerformanceProfileMode
import com.example.core.preferences.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject

data class GraphicsCapabilitiesSnapshot(
    val canvas2d: Boolean = true,
    val webGl: Boolean = false,
    val webGl2: Boolean = false,
    val webGpu: Boolean = false,
    val webAssembly: Boolean = false,
    val offscreenCanvas: Boolean = false,
    val gamepadApi: Boolean = false,
    val pointerLockApi: Boolean = false,
    val gpuRenderer: String = "Probing active WebView…",
    val gpuVendor: String = "Unknown"
)

data class PerformanceTelemetrySnapshot(
    val appUsedMemoryMb: Long = 0L,
    val appMaxMemoryMb: Long = 0L,
    val nativeHeapMb: Long = 0L,
    val systemAvailableRamMb: Long = 0L,
    val systemTotalRamMb: Long = 0L,
    val isLowRamDevice: Boolean = false,
    val thermalStatusLabel: String = "Normal",
    val measuredFps: Int = 0,
    val avgFrameTimeMs: Float = 0f,
    val droppedFramesCount: Long = 0L,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val activeWebViewCount: Int = 0,
    val graphics: GraphicsCapabilitiesSnapshot = GraphicsCapabilitiesSnapshot()
)

/**
 * Monitors real device, memory, frame-time, thermal, and WebGL/WebGPU/Wasm capabilities.
 * Never fabricates CPU/FPS/GPU figures — every field comes from Android runtime APIs or active WebView probes.
 */
class PerformanceAndGamingMonitor(private val context: Context) {

    private val _telemetry = MutableStateFlow(PerformanceTelemetrySnapshot())
    val telemetry: StateFlow<PerformanceTelemetrySnapshot> = _telemetry.asStateFlow()

    private var frameCallback: Choreographer.FrameCallback? = null
    private var lastFrameNs = 0L
    private var rollingFrameSumMs = 0f
    private var rollingFrameCount = 0
    private var droppedFrames = 0L
    private var isMonitoringFrames = false

    fun startFrameMonitoring() {
        if (isMonitoringFrames) return
        isMonitoringFrames = true
        lastFrameNs = 0L
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!isMonitoringFrames) return
                if (lastFrameNs > 0L) {
                    val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                    if (deltaMs in 1f..500f) {
                        rollingFrameSumMs += deltaMs
                        rollingFrameCount++
                        if (deltaMs > 18.5f) {
                            droppedFrames++
                        }
                        if (rollingFrameCount >= 30) {
                            val avg = rollingFrameSumMs / rollingFrameCount
                            val fps = (1000f / avg).toInt().coerceIn(1, 144)
                            _telemetry.update {
                                it.copy(
                                    measuredFps = fps,
                                    avgFrameTimeMs = avg,
                                    droppedFramesCount = droppedFrames
                                )
                            }
                            rollingFrameSumMs = 0f
                            rollingFrameCount = 0
                        }
                    }
                }
                lastFrameNs = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        frameCallback = cb
        runCatching { Choreographer.getInstance().postFrameCallback(cb) }
    }

    fun stopFrameMonitoring() {
        isMonitoringFrames = false
        frameCallback?.let { cb ->
            runCatching { Choreographer.getInstance().removeFrameCallback(cb) }
        }
        frameCallback = null
    }

    fun refreshSystemMetrics(activeWebViewCount: Int) {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        val maxMb = rt.maxMemory() / (1024L * 1024L)
        val nativeMb = Debug.getNativeHeapAllocatedSize() / (1024L * 1024L)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val availSysMb = memInfo.availMem / (1024L * 1024L)
        val totalSysMb = memInfo.totalMem / (1024L * 1024L)

        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Warm (Light)"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate Load"
                PowerManager.THERMAL_STATUS_SEVERE -> "Hot (Throttling Risk)"
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Critical Thermal"
                else -> "Nominal"
            }
        } else {
            "API <29 (Thermal API unsupported)"
        }

        _telemetry.update {
            it.copy(
                appUsedMemoryMb = usedMb,
                appMaxMemoryMb = maxMb,
                nativeHeapMb = nativeMb,
                systemAvailableRamMb = availSysMb,
                systemTotalRamMb = totalSysMb,
                isLowRamDevice = am?.isLowRamDevice == true,
                thermalStatusLabel = thermal,
                activeWebViewCount = activeWebViewCount
            )
        }
    }

    fun updateGraphicsFromProbeJson(rawJson: String?) {
        val cleaned = rawJson?.trim()?.let {
            if (it.startsWith("\"") && it.endsWith("\"") && it.length >= 2) {
                it.substring(1, it.length - 1).replace("\\\"", "\"").replace("\\\\", "\\")
            } else it
        }.orEmpty()
        if (cleaned.isBlank() || cleaned == "null") return
        runCatching {
            val obj = JSONObject(cleaned)
            _telemetry.update {
                it.copy(
                    graphics = GraphicsCapabilitiesSnapshot(
                        canvas2d = obj.optBoolean("canvas2d", true),
                        webGl = obj.optBoolean("webgl", false),
                        webGl2 = obj.optBoolean("webgl2", false),
                        webGpu = obj.optBoolean("webgpu", false),
                        webAssembly = obj.optBoolean("wasm", false),
                        offscreenCanvas = obj.optBoolean("offscreen", false),
                        gamepadApi = obj.optBoolean("gamepad", false),
                        pointerLockApi = obj.optBoolean("pointerLock", false),
                        gpuRenderer = obj.optString("renderer", "Hardware GPU").ifBlank { "Hardware GPU" },
                        gpuVendor = obj.optString("vendor", "Unknown").ifBlank { "Unknown" }
                    )
                )
            }
        }
    }

    companion object {
        const val PROBE_GRAPHICS_CAPABILITIES_SCRIPT = """
            (function(){
                function loseCtx(ctx) {
                    try {
                        if (ctx) {
                            var ext = ctx.getExtension('WEBGL_lose_context');
                            if (ext && typeof ext.loseContext === 'function') ext.loseContext();
                        }
                    } catch(_) {}
                }
                try {
                    var c2d = document.createElement('canvas');
                    var has2d = !!c2d.getContext('2d');
                    var c1 = document.createElement('canvas');
                    var gl = c1.getContext('webgl', { failIfMajorPerformanceCaveat: false }) || c1.getContext('experimental-webgl');
                    var renderer = 'Software/Unavailable';
                    var vendor = 'Unknown';
                    if (gl) {
                        var dbg = gl.getExtension('WEBGL_debug_renderer_info');
                        renderer = dbg ? (gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) || gl.getParameter(gl.RENDERER)) : gl.getParameter(gl.RENDERER);
                        vendor = dbg ? (gl.getParameter(dbg.UNMASKED_VENDOR_WEBGL) || gl.getParameter(gl.VENDOR)) : gl.getParameter(gl.VENDOR);
                    }
                    var hasGl = !!gl;
                    loseCtx(gl);
                    var c2 = document.createElement('canvas');
                    var gl2 = c2.getContext('webgl2', { failIfMajorPerformanceCaveat: false });
                    var hasGl2 = !!gl2;
                    loseCtx(gl2);
                    return JSON.stringify({
                        canvas2d: has2d,
                        webgl: hasGl,
                        webgl2: hasGl2,
                        webgpu: !!(navigator && navigator.gpu),
                        wasm: typeof WebAssembly === 'object',
                        offscreen: typeof OffscreenCanvas === 'function',
                        gamepad: !!(navigator && navigator.getGamepads),
                        pointerLock: 'pointerLockElement' in document,
                        renderer: String(renderer || 'Unknown'),
                        vendor: String(vendor || 'Unknown')
                    });
                } catch(e) {
                    return JSON.stringify({ canvas2d: true, webgl: false, webgl2: false, webgpu: false, wasm: typeof WebAssembly === 'object', offscreen: false, gamepad: false, pointerLock: false, renderer: 'Unavailable', vendor: 'Unavailable' });
                }
            })();
        """
    }
}

/**
 * Applies centralized Performance Profiles persistently without disabling essential security or 18+ protection.
 */
object PerformanceProfileManager {
    suspend fun applyProfile(profile: PerformanceProfileMode, prefsManager: PreferencesManager) {
        prefsManager.update { prefs ->
            prefs[androidx.datastore.preferences.core.stringPreferencesKey("performance_profile_mode")] = profile.id
            when (profile) {
                PerformanceProfileMode.BALANCED -> {
                    prefs[androidx.datastore.preferences.core.stringPreferencesKey("network_profile_mode")] = NetworkProfileMode.STANDARD.id
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gaming_mode_enabled")] = false
                    prefs[androidx.datastore.preferences.core.intPreferencesKey("max_live_webviews")] = 3
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("reduced_motion")] = false
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("ultra_data_saver")] = false
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("fast_dns_prefetch")] = true
                }
                PerformanceProfileMode.SPEED -> {
                    prefs[androidx.datastore.preferences.core.stringPreferencesKey("network_profile_mode")] = NetworkProfileMode.SPEED.id
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gaming_mode_enabled")] = false
                    prefs[androidx.datastore.preferences.core.intPreferencesKey("max_live_webviews")] = 4
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("dns_cache_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("fast_dns_prefetch")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("ultra_data_saver")] = false
                }
                PerformanceProfileMode.GAMING -> {
                    prefs[androidx.datastore.preferences.core.stringPreferencesKey("network_profile_mode")] = NetworkProfileMode.SPEED.id
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gaming_mode_enabled")] = true
                    prefs[androidx.datastore.preferences.core.intPreferencesKey("max_live_webviews")] = 1
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("reduced_motion")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("ultra_data_saver")] = false
                }
                PerformanceProfileMode.BATTERY_SAVER -> {
                    prefs[androidx.datastore.preferences.core.stringPreferencesKey("network_profile_mode")] = NetworkProfileMode.DATA_SAVER.id
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gaming_mode_enabled")] = false
                    prefs[androidx.datastore.preferences.core.intPreferencesKey("max_live_webviews")] = 1
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("reduced_motion")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("preload_new_tab_webview")] = false
                }
                PerformanceProfileMode.PRIVACY -> {
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gaming_mode_enabled")] = false
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("ad_blocker_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("cosmetic_filter_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("url_stripper_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gpc_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("anti_fingerprint_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("https_only_mode")] = true
                }
                PerformanceProfileMode.SAFE_BROWSING -> {
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("gaming_mode_enabled")] = false
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("phishing_protection_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("block_unwanted_popups")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("block_suspicious_redirects")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("block_unsolicited_new_tabs")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("safe_browsing_enabled")] = true
                    prefs[androidx.datastore.preferences.core.booleanPreferencesKey("https_only_mode")] = true
                }
            }
        }
    }
}
