package com.example.engine

import com.example.data.local.entity.SearchEngineEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import kotlin.math.pow

sealed class ResolvedOmniboxInput {
    data class OpenUrl(val url: String) : ResolvedOmniboxInput()
    data class Search(val engine: SearchEngineEntity, val query: String, val resolvedUrl: String) : ResolvedOmniboxInput()
}

data class InstantAnswer(
    val label: String,
    val value: String
)

/**
 * Smart Omnibox resolution engine: URL/IP/localhost detection, inline !bang commands,
 * safe offline calculator, unit converter, and privacy-respecting live search suggestions.
 */
object OmniboxIntelligence {

    private val ipv4Regex = Regex("""^(\d{1,3}\.){3}\d{1,3}(:\d{1,5})?(/.*)?$""")
    private val domainRegex = Regex("""^([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(:\d{1,5})?(/.*)?$""")
    private val unitRegex = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*(km|mi|m|ft|kg|lb|c|f|gb|mb|cm|in)\s+(?:to|in)\s+(km|mi|m|ft|kg|lb|c|f|gb|mb|cm|in)\s*$""", RegexOption.IGNORE_CASE)

    fun extractHost(rawUrl: String): String {
        return runCatching {
            val cleaned = if (rawUrl.contains("://")) rawUrl else "https://$rawUrl"
            java.net.URI(cleaned).host.orEmpty().lowercase().removePrefix("www.")
        }.getOrDefault("")
    }

    fun isLikelyUrl(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return false
        if (trimmed.startsWith("http://", true) ||
            trimmed.startsWith("https://", true) ||
            trimmed.startsWith("about:", true) ||
            trimmed.startsWith("file://", true)
        ) return true
        if (trimmed.equals("localhost", true) || trimmed.startsWith("localhost:", true) || trimmed.startsWith("localhost/", true)) return true
        if (ipv4Regex.matches(trimmed)) return true
        return domainRegex.matches(trimmed)
    }

    fun buildSearchUrl(engine: SearchEngineEntity, query: String): String {
        val cleanQuery = query.trim()
        val encoded = runCatching {
            URLEncoder.encode(cleanQuery, Charsets.UTF_8.name())
        }.getOrElse {
            cleanQuery.replace(" ", "+")
        }
        val template = engine.searchUrlTemplate.trim()
        if (template.isEmpty()) {
            return "https://www.google.com/search?q=$encoded"
        }
        return if (template.contains("%s")) {
            template.replace("%s", encoded)
        } else {
            "$template$encoded"
        }
    }

    fun resolve(
        rawInput: String,
        engines: List<SearchEngineEntity>,
        defaultEngine: SearchEngineEntity,
        httpsOnly: Boolean = true
    ): ResolvedOmniboxInput = runCatching {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return@runCatching ResolvedOmniboxInput.OpenUrl("")

        // Block dangerous javascript: / data: execution entered directly in address bar
        if (trimmed.startsWith("javascript:", true) || trimmed.startsWith("vbscript:", true)) {
            return@runCatching ResolvedOmniboxInput.Search(defaultEngine, trimmed, buildSearchUrl(defaultEngine, trimmed))
        }

        // Check inline bang shortcut: e.g. "!ddg privacy" or "@yt lo-fi"
        val firstSpace = trimmed.indexOf(' ')
        if (firstSpace > 0 && (trimmed.startsWith('!') || trimmed.startsWith('@'))) {
            val prefix = trimmed.substring(0, firstSpace).lowercase()
            val cleanKey = prefix.trimStart('!', '@')
            val matchedEngine = engines.firstOrNull {
                it.bangCommand.equals(prefix, true) || it.shortcutKeyword.equals(cleanKey, true)
            }
            if (matchedEngine != null) {
                val query = trimmed.substring(firstSpace + 1).trim()
                if (query.isNotEmpty()) {
                    return@runCatching ResolvedOmniboxInput.Search(
                        engine = matchedEngine,
                        query = query,
                        resolvedUrl = buildSearchUrl(matchedEngine, query)
                    )
                }
            }
        }

        // Check standalone bang like "!gh"
        if (trimmed.startsWith('!') || trimmed.startsWith('@')) {
            val key = trimmed.trimStart('!', '@').lowercase()
            val matched = engines.firstOrNull { it.shortcutKeyword.equals(key, true) }
            if (matched != null) {
                val home = runCatching {
                    val uri = java.net.URI(matched.searchUrlTemplate.replace("%s", ""))
                    if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                        "${uri.scheme}://${uri.host}"
                    } else {
                        "https://duckduckgo.com"
                    }
                }.getOrDefault("https://duckduckgo.com")
                return@runCatching ResolvedOmniboxInput.OpenUrl(home)
            }
        }

        if (isLikelyUrl(trimmed)) {
            val normalized = when {
                trimmed.startsWith("http://", true) -> {
                    val isLocal = trimmed.contains("localhost", true) || trimmed.contains("127.0.0.1") || trimmed.contains("10.0.2.2")
                    if (httpsOnly && !isLocal) "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://") else trimmed
                }
                trimmed.startsWith("https://", true) || trimmed.startsWith("about:", true) -> trimmed
                trimmed.startsWith("localhost", true) || ipv4Regex.matches(trimmed) -> "http://$trimmed"
                else -> "https://$trimmed"
            }
            return@runCatching ResolvedOmniboxInput.OpenUrl(normalized)
        }

        ResolvedOmniboxInput.Search(
            engine = defaultEngine,
            query = trimmed,
            resolvedUrl = buildSearchUrl(defaultEngine, trimmed)
        )
    }.getOrElse {
        ResolvedOmniboxInput.Search(
            engine = defaultEngine,
            query = rawInput.trim(),
            resolvedUrl = buildSearchUrl(defaultEngine, rawInput.trim())
        )
    }

    /**
     * Evaluates instant offline math (e.g., "245*18") and unit conversions (e.g., "10 km to mi").
     */
    fun computeInstantAnswer(input: String): InstantAnswer? {
        val trimmed = input.trim()
        if (trimmed.length < 3) return null

        // Unit conversion check
        unitRegex.matchEntire(trimmed)?.let { match ->
            val value = match.groupValues[1].toDoubleOrNull() ?: return null
            val from = match.groupValues[2].lowercase()
            val to = match.groupValues[3].lowercase()
            val converted = convertUnit(value, from, to) ?: return null
            return InstantAnswer(
                label = "${formatNumber(value)} $from -> $to",
                value = "${formatNumber(converted)} $to"
            )
        }

        // Math expression check
        if (trimmed.any { it in "+-*/^" } && trimmed.all { it.isDigit() || it in "+-*/^(). " }) {
            val result = runCatching { SafeMathParser(trimmed).parse() }.getOrNull() ?: return null
            if (!result.isNaN() && !result.isInfinite()) {
                return InstantAnswer(label = "Calculator", value = formatNumber(result))
            }
        }
        return null
    }

    private fun convertUnit(v: Double, from: String, to: String): Double? = when ("$from->$to") {
        "km->mi" -> v * 0.621371
        "mi->km" -> v * 1.60934
        "m->ft" -> v * 3.28084
        "ft->m" -> v * 0.3048
        "cm->in" -> v / 2.54
        "in->cm" -> v * 2.54
        "kg->lb" -> v * 2.20462
        "lb->kg" -> v * 0.453592
        "c->f" -> (v * 9.0 / 5.0) + 32.0
        "f->c" -> (v - 32.0) * 5.0 / 9.0
        "gb->mb" -> v * 1024.0
        "mb->gb" -> v / 1024.0
        else -> if (from == to) v else null
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    suspend fun fetchSuggestions(
        query: String,
        engine: SearchEngineEntity,
        client: OkHttpClient
    ): List<String> = withContext(Dispatchers.IO) {
        val template = engine.suggestUrlTemplate ?: return@withContext emptyList()
        if (query.trim().length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
            val req = Request.Builder()
                .url(template.replace("%s", encoded))
                .header("User-Agent", "Mozilla/5.0")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val body = res.body?.string().orEmpty()
                val root = JSONArray(body)
                val suggestions = root.optJSONArray(1) ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until minOf(suggestions.length(), 6)) {
                        suggestions.optString(i)?.takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Recursive-descent arithmetic evaluator — zero eval() or ScriptEngine risk.
     */
    private class SafeMathParser(private val input: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < input.length) error("Unexpected character")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) error("Missing closing parenthesis")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDouble()
            } else {
                error("Invalid expression")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
