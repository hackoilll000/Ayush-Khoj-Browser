package com.example.mcp

import android.util.Base64
import com.example.core.config.BrowserConfig
import com.example.core.security.SecureVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class McpLogEntry(
    val id: Long,
    val timestampMs: Long,
    val method: String,
    val detail: String,
    val status: String
)

data class McpServerSnapshot(
    val isRunning: Boolean = false,
    val port: Int = 8765,
    val endpointUrl: String = "http://127.0.0.1:8765/mcp",
    val requestCount: Long = 0L,
    val lastError: String? = null
)

/**
 * Callbacks bridging MCP tool invocations to the active browser session.
 * Implementations MUST strictly exclude Ghost Mode tabs from reads/lists.
 */
interface McpBrowserBridge {
    fun openUrl(url: String): String
    fun searchWeb(query: String, engineKeyword: String?): String
    fun getActiveTabJson(): JSONObject
    fun listNormalTabsJson(): JSONArray
    fun extractActivePageText(): String
    fun summarizeActivePage(): List<String>
    fun listBookmarksJson(): JSONArray
    fun setAiFilterBeta(enabled: Boolean): Boolean
}

/**
 * Built-in local Model Context Protocol (MCP) JSON-RPC 2.0 server over HTTP/1.1.
 *
 * Security invariants:
 * - Binds STRICTLY to 127.0.0.1 (loopback only — unreachable from LAN/Internet).
 * - OFF by default; user must explicitly enable in MCP Hub.
 * - Every request requires `Authorization: Bearer <token>` verified in constant time.
 * - 256-bit cryptographically random token stored inside AndroidKeyStore AES-256-GCM [SecureVault].
 * - Rejects non-http/https URLs and oversized request bodies (> 64 KB).
 * - Never exposes Ghost Mode tabs or saved passwords.
 */
class BrowserMcpServer(
    private val secureVault: SecureVault,
    private val bridgeProvider: () -> McpBrowserBridge?
) {
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private val workerPool = Executors.newFixedThreadPool(4)
    private val secureRandom = SecureRandom()

    private val _status = MutableStateFlow(McpServerSnapshot())
    val status: StateFlow<McpServerSnapshot> = _status.asStateFlow()

    private val _activityLog = MutableStateFlow<List<McpLogEntry>>(emptyList())
    val activityLog: StateFlow<List<McpLogEntry>> = _activityLog.asStateFlow()

    fun getOrCreateToken(): String {
        val existing = secureVault.getSecret(KEY_MCP_TOKEN)
        if (!existing.isNullOrBlank()) return existing
        return rotateToken()
    }

    fun rotateToken(): String {
        val bytes = ByteArray(32).also { secureRandom.nextBytes(it) }
        val token = "ak_" + Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        secureVault.putSecret(KEY_MCP_TOKEN, token)
        appendLog("security", "Bearer token rotated", "OK")
        return token
    }

    @Synchronized
    fun start(port: Int = 8765): Boolean {
        val safePort = port.coerceIn(1024, 65535)
        if (running.get()) {
            if (_status.value.port == safePort) return true
            stop()
        }
        getOrCreateToken()
        return runCatching {
            val loopback = InetAddress.getByName("127.0.0.1")
            val socket = ServerSocket(safePort, 16, loopback)
            serverSocket = socket
            running.set(true)
            _status.value = McpServerSnapshot(
                isRunning = true,
                port = safePort,
                endpointUrl = "http://127.0.0.1:$safePort/mcp",
                requestCount = _status.value.requestCount,
                lastError = null
            )
            appendLog("server", "Listening on 127.0.0.1:$safePort/mcp", "ON")
            acceptThread = Thread({ acceptLoop(socket) }, "AyushKhojMcpAccept").apply {
                isDaemon = true
                start()
            }
            true
        }.getOrElse { err ->
            running.set(false)
            _status.update { it.copy(isRunning = false, lastError = err.message ?: "Failed to bind loopback port") }
            appendLog("server", "Start failed: ${err.message}", "ERR")
            false
        }
    }

    @Synchronized
    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
        _status.update { it.copy(isRunning = false) }
        appendLog("server", "Server stopped", "OFF")
    }

    fun clearLogs() {
        _activityLog.value = emptyList()
    }

    fun buildClientConfigJson(port: Int = _status.value.port): String {
        val token = getOrCreateToken()
        return JSONObject().apply {
            put("mcpServers", JSONObject().apply {
                put("ayush-khoj-browser", JSONObject().apply {
                    put("url", "http://127.0.0.1:$port/mcp")
                    put("headers", JSONObject().apply {
                        put("Authorization", "Bearer $token")
                    })
                })
            })
        }.toString(2)
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running.get()) {
            try {
                val client = socket.accept()
                client.soTimeout = 5_000
                workerPool.execute { handleClient(client) }
            } catch (_: SocketException) {
                break
            } catch (_: Exception) {
                if (!running.get()) break
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            val input = BufferedInputStream(sock.getInputStream())
            val output = BufferedOutputStream(sock.getOutputStream())
            val headerBytes = readUntilHeaderEnd(input) ?: return
            val headerText = headerBytes.toString(Charsets.UTF_8)
            val lines = headerText.split("\r\n")
            if (lines.isEmpty()) return
            val requestLineParts = lines.first().split(" ")
            if (requestLineParts.size < 2) {
                writeHttpResponse(output, 400, "Bad Request", jsonError(null, -32600, "Malformed request line"))
                return
            }
            val method = requestLineParts[0].uppercase()
            val path = requestLineParts[1].substringBefore("?")

            val headers = HashMap<String, String>()
            for (i in 1 until lines.size) {
                val idx = lines[i].indexOf(':')
                if (idx > 0) {
                    headers[lines[i].substring(0, idx).trim().lowercase()] = lines[i].substring(idx + 1).trim()
                }
            }

            if (path == "/health" && method == "GET") {
                writeHttpResponse(
                    output,
                    200,
                    "OK",
                    JSONObject()
                        .put("status", "ok")
                        .put("server", "ayush-khoj-mcp")
                        .put("version", BrowserConfig.VERSION_NAME)
                        .toString()
                )
                return
            }

            if (path != "/mcp") {
                writeHttpResponse(output, 404, "Not Found", jsonError(null, -32601, "Unknown endpoint. Use POST /mcp"))
                return
            }

            if (method == "OPTIONS") {
                writeHttpResponse(output, 204, "No Content", "")
                return
            }

            if (method != "POST") {
                writeHttpResponse(output, 405, "Method Not Allowed", jsonError(null, -32600, "Use POST /mcp with JSON-RPC 2.0"))
                return
            }

            // Enforce Bearer token auth with constant-time comparison
            val authHeader = headers["authorization"].orEmpty()
            val providedToken = if (authHeader.startsWith("Bearer ", ignoreCase = true)) {
                authHeader.substring(7).trim()
            } else ""
            val expectedToken = getOrCreateToken()
            if (!constantTimeEquals(providedToken.toByteArray(Charsets.UTF_8), expectedToken.toByteArray(Charsets.UTF_8))) {
                appendLog("auth", "Unauthorized request rejected", "401")
                writeHttpResponse(output, 401, "Unauthorized", jsonError(null, -32001, "Invalid or missing Bearer token"))
                return
            }

            val contentLength = headers["content-length"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            if (contentLength > MAX_BODY_BYTES) {
                writeHttpResponse(output, 413, "Payload Too Large", jsonError(null, -32600, "Payload exceeds 64 KB limit"))
                return
            }
            val bodyBytes = readExactBytes(input, contentLength)
            val bodyText = bodyBytes.toString(Charsets.UTF_8)

            val responseJson = dispatchJsonRpc(bodyText)
            _status.update { it.copy(requestCount = it.requestCount + 1) }
            writeHttpResponse(output, 200, "OK", responseJson)
        }
    }

    private fun dispatchJsonRpc(rawJson: String): String {
        val req = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return jsonError(null, -32700, "Invalid JSON")
        val id = if (req.has("id") && !req.isNull("id")) req.get("id") else null
        val rpcMethod = req.optString("method")
        val params = req.optJSONObject("params") ?: JSONObject()

        return when (rpcMethod) {
            "initialize" -> {
                appendLog("initialize", "Agent connected", "OK")
                jsonResult(
                    id,
                    JSONObject()
                        .put("protocolVersion", "2024-11-05")
                        .put("capabilities", JSONObject().put("tools", JSONObject()))
                        .put(
                            "serverInfo",
                            JSONObject()
                                .put("name", "ayush-khoj-browser")
                                .put("version", BrowserConfig.VERSION_NAME)
                        )
                )
            }

            "notifications/initialized", "ping" -> jsonResult(id, JSONObject())

            "tools/list" -> {
                appendLog("tools/list", "Listed 8 tools", "OK")
                jsonResult(id, JSONObject().put("tools", buildToolsSchema()))
            }

            "tools/call" -> {
                val toolName = params.optString("name")
                val args = params.optJSONObject("arguments") ?: JSONObject()
                executeTool(id, toolName, args)
            }

            else -> {
                appendLog(rpcMethod.ifBlank { "unknown" }, "Unsupported method", "ERR")
                jsonError(id, -32601, "Method not found: $rpcMethod")
            }
        }
    }

    private fun executeTool(id: Any?, name: String, args: JSONObject): String {
        val bridge = bridgeProvider()
            ?: return jsonError(id, -32000, "Browser session is not ready")

        return runCatching {
            val textResult: String = when (name) {
                "browser_open_url" -> {
                    val url = args.optString("url").trim()
                    if (!isAllowedWebUrl(url)) {
                        appendLog(name, "Blocked unsafe URL scheme", "DENY")
                        return jsonError(id, -32602, "Only http:// and https:// URLs are allowed")
                    }
                    appendLog(name, url.take(60), "OK")
                    bridge.openUrl(url)
                }

                "browser_search" -> {
                    val query = args.optString("query").trim()
                    if (query.isEmpty()) return jsonError(id, -32602, "query is required")
                    val engine = args.optString("engine").trim().ifBlank { null }
                    appendLog(name, query.take(60), "OK")
                    bridge.searchWeb(query, engine)
                }

                "browser_get_active_tab" -> {
                    appendLog(name, "Read active tab", "OK")
                    bridge.getActiveTabJson().toString(2)
                }

                "browser_list_tabs" -> {
                    appendLog(name, "Listed normal tabs (Ghost excluded)", "OK")
                    bridge.listNormalTabsJson().toString(2)
                }

                "browser_extract_text" -> {
                    appendLog(name, "Extracted active page text", "OK")
                    bridge.extractActivePageText()
                }

                "browser_summarize_page" -> {
                    appendLog(name, "On-device page summary", "OK")
                    val bullets = bridge.summarizeActivePage()
                    JSONObject().put("summary", JSONArray(bullets)).toString(2)
                }

                "browser_list_bookmarks" -> {
                    appendLog(name, "Listed bookmarks", "OK")
                    bridge.listBookmarksJson().toString(2)
                }

                "browser_toggle_ai_filter" -> {
                    val enabled = args.optBoolean("enabled", true)
                    val result = bridge.setAiFilterBeta(enabled)
                    appendLog(name, "AI filter beta -> $result", "OK")
                    JSONObject().put("aiContentFilterBetaEnabled", result).toString()
                }

                else -> {
                    appendLog(name, "Unknown tool", "ERR")
                    return jsonError(id, -32602, "Unknown tool: $name")
                }
            }

            jsonResult(
                id,
                JSONObject().put(
                    "content",
                    JSONArray().put(
                        JSONObject()
                            .put("type", "text")
                            .put("text", textResult)
                    )
                )
            )
        }.getOrElse { err ->
            appendLog(name, err.message ?: "Execution failed", "ERR")
            jsonError(id, -32000, err.message ?: "Tool execution failed")
        }
    }

    private fun buildToolsSchema(): JSONArray = JSONArray().apply {
        put(toolDef("browser_open_url", "Open an http or https URL in Ayush Khoj Browser.", JSONObject().put("url", propString("Destination http:// or https:// URL")), listOf("url")))
        put(toolDef("browser_search", "Run a web search using the default or specified engine keyword (e.g. g, ddg, b, pp).", JSONObject().put("query", propString("Search query")).put("engine", propString("Optional engine shortcut keyword")), listOf("query")))
        put(toolDef("browser_get_active_tab", "Return title and URL of the currently active normal tab (Ghost tabs are hidden).", JSONObject(), emptyList()))
        put(toolDef("browser_list_tabs", "List all open normal browser tabs. Ghost/incognito tabs are strictly excluded.", JSONObject(), emptyList()))
        put(toolDef("browser_extract_text", "Extract readable text from the currently loaded article/page.", JSONObject(), emptyList()))
        put(toolDef("browser_summarize_page", "Generate an on-device bullet summary of the active page.", JSONObject(), emptyList()))
        put(toolDef("browser_list_bookmarks", "Return saved bookmarks (titles and URLs).", JSONObject(), emptyList()))
        put(toolDef("browser_toggle_ai_filter", "Enable or disable the beta AI & Synthetic Content Filter.", JSONObject().put("enabled", JSONObject().put("type", "boolean").put("description", "Turn filter on or off")), listOf("enabled")))
    }

    private fun toolDef(name: String, desc: String, props: JSONObject, required: List<String>): JSONObject =
        JSONObject()
            .put("name", name)
            .put("description", desc)
            .put(
                "inputSchema",
                JSONObject()
                    .put("type", "object")
                    .put("properties", props)
                    .put("required", JSONArray(required))
            )

    private fun propString(desc: String): JSONObject =
        JSONObject().put("type", "string").put("description", desc)

    private fun jsonResult(id: Any?, result: JSONObject): String =
        JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id ?: JSONObject.NULL)
            .put("result", result)
            .toString()

    private fun jsonError(id: Any?, code: Int, message: String): String =
        JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id ?: JSONObject.NULL)
            .put("error", JSONObject().put("code", code).put("message", message))
            .toString()

    private fun writeHttpResponse(out: BufferedOutputStream, code: Int, reason: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("Connection: close\r\n\r\n")
        }
        runCatching {
            out.write(headers.toByteArray(Charsets.US_ASCII))
            if (bytes.isNotEmpty()) out.write(bytes)
            out.flush()
        }
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): ByteArray? {
        val buf = ByteArrayOutputStream()
        var state = 0
        while (buf.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            buf.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return buf.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return null
    }

    private fun readExactBytes(input: BufferedInputStream, len: Int): ByteArray {
        val out = ByteArray(len)
        var read = 0
        while (read < len) {
            val n = input.read(out, read, len - read)
            if (n <= 0) break
            read += n
        }
        return if (read == len) out else out.copyOf(read)
    }

    private fun isAllowedWebUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.isEmpty() || a.size != b.size) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }

    private fun appendLog(method: String, detail: String, status: String) {
        val entry = McpLogEntry(
            id = System.nanoTime(),
            timestampMs = System.currentTimeMillis(),
            method = method,
            detail = detail,
            status = status
        )
        _activityLog.update { (listOf(entry) + it).take(MAX_LOG_ENTRIES) }
    }

    companion object {
        private const val KEY_MCP_TOKEN = "mcp_loopback_bearer_token"
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 64 * 1024
        private const val MAX_LOG_ENTRIES = 60

        val TOOL_DESCRIPTIONS: List<Pair<String, String>> = listOf(
            "browser_open_url" to "Open an http/https link in Ayush Khoj",
            "browser_search" to "Search via default or shortcut engine",
            "browser_get_active_tab" to "Read active normal tab (Ghost hidden)",
            "browser_list_tabs" to "List open normal tabs (Ghost excluded)",
            "browser_extract_text" to "Read text from current article",
            "browser_summarize_page" to "Get on-device bullet takeaways",
            "browser_list_bookmarks" to "List saved bookmarks",
            "browser_toggle_ai_filter" to "Toggle beta AI content filter"
        )
    }
}
