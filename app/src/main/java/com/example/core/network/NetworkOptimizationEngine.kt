package com.example.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.webkit.WebSettings
import com.example.core.config.DohProvider
import com.example.core.config.NetworkProfileMode
import com.example.core.preferences.BrowserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class NetworkDiagnosticsSnapshot(
    val activeProfile: NetworkProfileMode = NetworkProfileMode.STANDARD,
    val dohProviderLabel: String = "Cloudflare 1.1.1.1",
    val connectionType: String = "Checking…",
    val isMetered: Boolean = false,
    val lastDnsMs: Long = 0L,
    val lastConnectMs: Long = 0L,
    val lastTlsMs: Long = 0L,
    val lastTtfbMs: Long = 0L,
    val lastPageLoadMs: Long = 0L,
    val dnsCacheHits: Long = 0L,
    val dnsCacheMisses: Long = 0L,
    val networkFailures: Long = 0L,
    val httpCacheSizeBytes: Long = 0L,
    val activeProtocol: String = "HTTP/2"
)

/**
 * Integrated NetworkOptimizationEngine:
 * - Thread-safe TTL DNS cache + DNS-over-HTTPS (DoH JSON API) resolver
 * - Real OkHttp EventListener collecting DNS, TCP Connect, TLS handshake, and TTFB timings
 * - Connection pooling, HTTP/2 reuse, network profile tuning (Standard / Speed / Data Saver)
 * - Real ConnectivityManager telemetry (never fabricates measurements)
 */
class NetworkOptimizationEngine(
    private val context: Context,
    private val preferencesProvider: () -> BrowserPreferences
) {
    private data class CachedDnsEntry(val addresses: List<InetAddress>, val expiresAtMs: Long)

    private val dnsCache = ConcurrentHashMap<String, CachedDnsEntry>()
    private val statsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var lastStatsRefreshMs = 0L
    private val _diagnostics = MutableStateFlow(NetworkDiagnosticsSnapshot())
    val diagnostics: StateFlow<NetworkDiagnosticsSnapshot> = _diagnostics.asStateFlow()

    private val dohBootstrapClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(Dns.SYSTEM)
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    val dnsResolver: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val startNs = SystemClock.elapsedRealtimeNanos()
            val prefs = preferencesProvider()
            val lower = hostname.lowercase()

            // Never route DoH endpoint resolution through DoH itself
            val isDohHost = lower == "cloudflare-dns.com" || lower == "dns.quad9.net" || lower == "dns.adguard-dns.com"
            if (prefs.dnsCacheEnabled && !isDohHost) {
                val cached = dnsCache[lower]
                if (cached != null && System.currentTimeMillis() < cached.expiresAtMs && cached.addresses.isNotEmpty()) {
                    val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L).coerceAtLeast(0L)
                    _diagnostics.update {
                        it.copy(
                            dnsCacheHits = it.dnsCacheHits + 1,
                            lastDnsMs = elapsedMs
                        )
                    }
                    return cached.addresses
                }
            }

            val resolved: List<InetAddress> = if (!isDohHost && prefs.dohProvider != DohProvider.SYSTEM) {
                val endpoint = when (prefs.dohProvider) {
                    DohProvider.CUSTOM -> prefs.customDohEndpoint.takeIf { it.startsWith("https://") }
                    else -> prefs.dohProvider.endpointUrl
                }
                val dohAddrs = if (!endpoint.isNullOrBlank()) resolveViaDohJson(lower, endpoint) else emptyList()
                if (dohAddrs.isNotEmpty()) dohAddrs else Dns.SYSTEM.lookup(hostname)
            } else {
                Dns.SYSTEM.lookup(hostname)
            }

            val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L).coerceAtLeast(0L)
            if (prefs.dnsCacheEnabled && resolved.isNotEmpty() && !isDohHost) {
                dnsCache[lower] = CachedDnsEntry(resolved, System.currentTimeMillis() + 5 * 60_000L)
            }
            _diagnostics.update {
                it.copy(
                    dnsCacheMisses = it.dnsCacheMisses + 1,
                    lastDnsMs = elapsedMs
                )
            }
            return resolved
        }
    }

    val eventListenerFactory = EventListener.Factory { _ ->
        object : EventListener() {
            private var dnsStartNs = 0L
            private var connectStartNs = 0L
            private var tlsStartNs = 0L
            private var reqStartNs = 0L

            override fun dnsStart(call: Call, domainName: String) {
                dnsStartNs = SystemClock.elapsedRealtimeNanos()
            }

            override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
                if (dnsStartNs > 0L) {
                    val ms = (SystemClock.elapsedRealtimeNanos() - dnsStartNs) / 1_000_000L
                    _diagnostics.update { it.copy(lastDnsMs = ms.coerceAtLeast(0L)) }
                }
            }

            override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
                connectStartNs = SystemClock.elapsedRealtimeNanos()
            }

            override fun secureConnectStart(call: Call) {
                tlsStartNs = SystemClock.elapsedRealtimeNanos()
            }

            override fun secureConnectEnd(call: Call, handshake: Handshake?) {
                if (tlsStartNs > 0L) {
                    val ms = (SystemClock.elapsedRealtimeNanos() - tlsStartNs) / 1_000_000L
                    _diagnostics.update { it.copy(lastTlsMs = ms.coerceAtLeast(0L)) }
                }
            }

            override fun connectEnd(
                call: Call,
                inetSocketAddress: InetSocketAddress,
                proxy: Proxy,
                protocol: Protocol?
            ) {
                if (connectStartNs > 0L) {
                    val ms = (SystemClock.elapsedRealtimeNanos() - connectStartNs) / 1_000_000L
                    val protoName = when (protocol) {
                        Protocol.HTTP_2 -> "HTTP/2"
                        Protocol.HTTP_1_1 -> "HTTP/1.1"
                        Protocol.H2_PRIOR_KNOWLEDGE -> "HTTP/2"
                        Protocol.QUIC -> "HTTP/3 (QUIC)"
                        else -> protocol?.name ?: "HTTP/2"
                    }
                    _diagnostics.update {
                        it.copy(lastConnectMs = ms.coerceAtLeast(0L), activeProtocol = protoName)
                    }
                }
            }

            override fun requestHeadersStart(call: Call) {
                reqStartNs = SystemClock.elapsedRealtimeNanos()
            }

            override fun responseHeadersStart(call: Call) {
                if (reqStartNs > 0L) {
                    val ms = (SystemClock.elapsedRealtimeNanos() - reqStartNs) / 1_000_000L
                    _diagnostics.update { it.copy(lastTtfbMs = ms.coerceAtLeast(0L)) }
                }
            }

            override fun callFailed(call: Call, ioe: IOException) {
                _diagnostics.update { it.copy(networkFailures = it.networkFailures + 1) }
            }
        }
    }

    private fun resolveViaDohJson(hostname: String, endpoint: String): List<InetAddress> = runCatching {
        val url = "$endpoint?name=${java.net.URLEncoder.encode(hostname, "UTF-8")}&type=A"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/dns-json")
            .build()
        dohBootstrapClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return emptyList()
            val body = res.body?.string().orEmpty()
            val json = JSONObject(body)
            val answers = json.optJSONArray("Answer") ?: return emptyList()
            buildList {
                for (i in 0 until answers.length()) {
                    val ans = answers.optJSONObject(i) ?: continue
                    if (ans.optInt("type") == 1 || ans.optInt("type") == 28) {
                        val ip = ans.optString("data")
                        if (ip.isNotBlank()) {
                            runCatching { add(InetAddress.getByName(ip)) }
                        }
                    }
                }
            }
        }
    }.getOrDefault(emptyList())

    fun recordPageLoadDuration(durationMs: Long) {
        if (durationMs >= 0L) {
            _diagnostics.update { it.copy(lastPageLoadMs = durationMs) }
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastStatsRefreshMs >= 1_500L) {
            lastStatsRefreshMs = now
            statsScope.launch {
                runCatching { refreshEnvironmentStats() }
            }
        }
    }

    fun refreshEnvironmentStats() {
        val prefs = preferencesProvider()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        val connType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }
        val metered = cm?.isActiveNetworkMetered ?: false
        val cacheDir = File(context.cacheDir, "http_cache")
        val cacheBytes = calculateDirBytes(cacheDir) + calculateDirBytes(File(context.cacheDir, "WebView"))

        _diagnostics.update {
            it.copy(
                activeProfile = prefs.networkProfileMode,
                dohProviderLabel = prefs.dohProvider.label,
                connectionType = connType,
                isMetered = metered,
                httpCacheSizeBytes = cacheBytes
            )
        }
    }

    fun applyProfileToWebSettings(settings: WebSettings, isGhost: Boolean, prefs: BrowserPreferences) {
        if (isGhost) {
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            return
        }
        when (prefs.networkProfileMode) {
            NetworkProfileMode.STANDARD -> {
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.loadsImagesAutomatically = !prefs.ultraDataSaverEnabled
                settings.blockNetworkImage = prefs.ultraDataSaverEnabled
            }
            NetworkProfileMode.SPEED -> {
                settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                settings.loadsImagesAutomatically = !prefs.ultraDataSaverEnabled
                settings.blockNetworkImage = prefs.ultraDataSaverEnabled
            }
            NetworkProfileMode.DATA_SAVER -> {
                settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                settings.loadsImagesAutomatically = false
                settings.blockNetworkImage = prefs.ultraDataSaverEnabled
            }
        }
    }

    fun clearDnsCache() {
        dnsCache.clear()
    }

    private fun calculateDirBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }
}
