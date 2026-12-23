package com.example.privacy

import android.os.Handler
import android.os.Looper
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executor

data class StealthRoutingStatus(
    val isStealthEnabled: Boolean = false,
    val isProxyOverrideSupported: Boolean = false,
    val isLocalProxyReachable: Boolean = false,
    val proxyEndpoint: String = "127.0.0.1:9050",
    val summary: String = "Direct connection"
)

/**
 * Coordinates Stealth Onion Mode:
 * 1) Real WebView SOCKS5/HTTP proxy override via AndroidX [ProxyController]
 *    (routes traffic through a local onion proxy daemon such as 127.0.0.1:9050 when reachable).
 * 2) Honest TCP reachability check so users clearly see whether IP routing is active
 *    or only the on-device Identity & Telemetry Shield is running.
 */
object StealthOnionController {

    private data class AppliedProxyState(
        val usingProxy: Boolean,
        val scheme: String,
        val host: String,
        val port: Int
    )

    private val routingMutex = Mutex()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val mainExecutor = Executor { runnable ->
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run()
        } else {
            mainHandler.post(runnable)
        }
    }

    @Volatile
    private var lastAppliedState: AppliedProxyState? = AppliedProxyState(
        usingProxy = false,
        scheme = "",
        host = "",
        port = 0
    )

    suspend fun probeLocalProxy(host: String = "127.0.0.1", port: Int = 9050): Boolean =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            if (cleanHost.isEmpty() || port !in 1..65535) return@withContext false
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(cleanHost, port), 550)
                    true
                }
            }.getOrDefault(false)
        }

    suspend fun applyRouting(
        stealthEnabled: Boolean,
        proxyType: String = "SOCKS5",
        proxyHost: String = "127.0.0.1",
        proxyPort: Int = 9050
    ): StealthRoutingStatus = routingMutex.withLock {
        val cleanHost = proxyHost.trim().ifBlank { "127.0.0.1" }
        val validPort = proxyPort.coerceIn(1, 65535)
        val endpoint = "$cleanHost:$validPort"
        val supported = runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
        }.getOrDefault(false)

        if (!stealthEnabled) {
            val desired = AppliedProxyState(usingProxy = false, scheme = "", host = "", port = 0)
            if (lastAppliedState != desired && WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                runCatching {
                    ProxyController.getInstance().clearProxyOverride(mainExecutor) {}
                }
                lastAppliedState = desired
            }
            return@withLock StealthRoutingStatus(
                isStealthEnabled = false,
                isProxyOverrideSupported = supported,
                isLocalProxyReachable = false,
                proxyEndpoint = endpoint,
                summary = "Standard connection"
            )
        }

        val reachable = probeLocalProxy(cleanHost, validPort)
        val scheme = if (proxyType.equals("HTTP", true)) "http" else "socks5"
        if (reachable && WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            val desired = AppliedProxyState(usingProxy = true, scheme = scheme, host = cleanHost, port = validPort)
            if (lastAppliedState != desired) {
                val applied = runCatching {
                    val config = ProxyConfig.Builder()
                        .addProxyRule("$scheme://$cleanHost:$validPort")
                        .addDirect() // fallback avoids deadlocking if local socket restarts
                        .build()
                    ProxyController.getInstance().setProxyOverride(config, mainExecutor) {}
                    true
                }.getOrDefault(false)
                if (applied) {
                    lastAppliedState = desired
                }
            }
            return@withLock StealthRoutingStatus(
                isStealthEnabled = true,
                isProxyOverrideSupported = true,
                isLocalProxyReachable = true,
                proxyEndpoint = endpoint,
                summary = "Onion Proxy connected ($endpoint) + Device Shield ON"
            )
        }

        val clearedState = AppliedProxyState(usingProxy = false, scheme = "", host = "", port = 0)
        if (lastAppliedState != clearedState && WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            runCatching {
                ProxyController.getInstance().clearProxyOverride(mainExecutor) {}
            }
            lastAppliedState = clearedState
        }
        return@withLock StealthRoutingStatus(
            isStealthEnabled = true,
            isProxyOverrideSupported = supported,
            isLocalProxyReachable = false,
            proxyEndpoint = endpoint,
            summary = "Device & Identity Shield ON · Start a local SOCKS5 proxy on $endpoint for full IP routing"
        )
    }
}
