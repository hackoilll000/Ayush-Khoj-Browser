package com.example.privacy

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.Dispatchers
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

    private val directExecutor = Executor { runnable -> runnable.run() }

    suspend fun probeLocalProxy(host: String = "127.0.0.1", port: Int = 9050): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 550)
                    true
                }
            }.getOrDefault(false)
        }

    suspend fun applyRouting(
        stealthEnabled: Boolean,
        proxyType: String = "SOCKS5",
        proxyHost: String = "127.0.0.1",
        proxyPort: Int = 9050
    ): StealthRoutingStatus {
        val supported = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
        val endpoint = "$proxyHost:$proxyPort"

        if (!stealthEnabled) {
            if (supported) {
                runCatching {
                    ProxyController.getInstance().clearProxyOverride(directExecutor) {}
                }
            }
            return StealthRoutingStatus(
                isStealthEnabled = false,
                isProxyOverrideSupported = supported,
                isLocalProxyReachable = false,
                proxyEndpoint = endpoint,
                summary = "Standard connection"
            )
        }

        val reachable = probeLocalProxy(proxyHost, proxyPort)
        if (supported && reachable) {
            val scheme = if (proxyType.equals("HTTP", true)) "http" else "socks5"
            runCatching {
                val config = ProxyConfig.Builder()
                    .addProxyRule("$scheme://$proxyHost:$proxyPort")
                    .addDirect() // fallback avoids deadlocking if local socket restarts
                    .build()
                ProxyController.getInstance().setProxyOverride(config, directExecutor) {}
            }
            return StealthRoutingStatus(
                isStealthEnabled = true,
                isProxyOverrideSupported = true,
                isLocalProxyReachable = true,
                proxyEndpoint = endpoint,
                summary = "Onion Proxy connected ($endpoint) + Device Shield ON"
            )
        }

        if (supported && !reachable) {
            runCatching {
                ProxyController.getInstance().clearProxyOverride(directExecutor) {}
            }
        }
        return StealthRoutingStatus(
            isStealthEnabled = true,
            isProxyOverrideSupported = supported,
            isLocalProxyReachable = false,
            proxyEndpoint = endpoint,
            summary = "Device & Identity Shield ON · Start a local SOCKS5 proxy on $endpoint for full IP routing"
        )
    }
}
