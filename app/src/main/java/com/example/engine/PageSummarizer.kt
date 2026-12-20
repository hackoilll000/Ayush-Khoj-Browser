package com.example.engine

import kotlin.math.sqrt

/**
 * Fast, 100% on-device extractive NLP summarizer for Reader Mode & MCP.
 * Scores sentences by normalized keyword frequency, lead position, and ideal length —
 * requiring zero internet access and zero API keys.
 */
object PageSummarizer {

    private val stopWords = setOf(
        "the", "and", "for", "that", "this", "with", "you", "your", "are", "from", "have", "has",
        "was", "were", "will", "would", "could", "should", "been", "being", "about", "into",
        "their", "there", "these", "those", "which", "when", "where", "while", "what", "who",
        "whom", "whose", "also", "more", "most", "some", "such", "than", "then", "them", "they",
        "just", "like", "very", "over", "after", "before", "between", "through", "during", "each",
        "both", "does", "did", "not", "but", "can", "may", "might", "only", "own", "same", "all",
        "any", "our", "out", "now", "how", "why", "its", "one", "two", "new", "use", "used", "using"
    )

    fun summarize(title: String, paragraphs: List<String>, maxBullets: Int = 4): List<String> {
        val rawSentences = paragraphs
            .flatMap { splitSentences(it) }
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length in 45..280 }
            .distinct()

        if (rawSentences.isEmpty()) {
            return if (paragraphs.isNotEmpty()) listOf(paragraphs.first().take(240)) else emptyList()
        }
        if (rawSentences.size <= maxBullets) {
            return rawSentences
        }

        val freq = HashMap<String, Int>()
        val titleTokens = tokenize(title).toSet()
        for (sentence in rawSentences) {
            for (token in tokenize(sentence)) {
                freq[token] = (freq[token] ?: 0) + 1
            }
        }
        val maxFreq = (freq.values.maxOrNull() ?: 1).toDouble()

        val scored = rawSentences.mapIndexed { idx, sentence ->
            val tokens = tokenize(sentence)
            if (tokens.isEmpty()) return@mapIndexed ScoredSentence(idx, sentence, 0.0)
            var score = 0.0
            for (t in tokens) {
                score += (freq[t] ?: 0) / maxFreq
                if (t in titleTokens) score += 0.65
            }
            // Normalize gently for sentence length so very long sentences don't dominate
            score /= sqrt(tokens.size.toDouble())
            // Lead bias: early sentences carry higher journalistic signal
            val positionBonus = when {
                idx == 0 -> 0.9
                idx in 1..2 -> 0.45
                idx in 3..5 -> 0.15
                else -> 0.0
            }
            ScoredSentence(idx, sentence, score + positionBonus)
        }

        return scored
            .sortedByDescending { it.score }
            .take(maxBullets)
            .sortedBy { it.index }
            .map { it.text }
    }

    private fun splitSentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+"))

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }

    private data class ScoredSentence(val index: Int, val text: String, val score: Double)
}
