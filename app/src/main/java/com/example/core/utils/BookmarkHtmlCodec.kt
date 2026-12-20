package com.example.core.utils

import com.example.data.local.entity.BookmarkEntity

/**
 * Standard Netscape Bookmark HTML format exporter & importer compatible with modern web browsers.
 */
object BookmarkHtmlCodec {

    fun exportToHtml(bookmarks: List<BookmarkEntity>): String = buildString {
        appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        appendLine("<!-- Exported by Ayush Khoj Browser -->")
        appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        appendLine("<TITLE>Bookmarks</TITLE>")
        appendLine("<H1>Bookmarks</H1>")
        appendLine("<DL><p>")
        bookmarks.filter { !it.isFolder && it.url.isNotBlank() }.forEach { bm ->
            val safeUrl = escapeHtml(bm.url)
            val safeTitle = escapeHtml(bm.title.ifBlank { bm.url })
            val ts = bm.createdAt / 1000L
            appendLine("    <DT><A HREF=\"$safeUrl\" ADD_DATE=\"$ts\">$safeTitle</A>")
        }
        appendLine("</DL><p>")
    }

    fun importFromHtml(html: String): List<BookmarkEntity> {
        val regex = Regex("""<A\s+[^>]*HREF=["']([^"']+)["'][^>]*>(.*?)</A>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return regex.findAll(html).mapIndexedNotNull { index, match ->
            val url = match.groupValues[1].trim()
            val title = unescapeHtml(match.groupValues[2].replace(Regex("<[^>]+>"), "").trim())
            if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url,
                    sortOrder = index
                )
            } else {
                null
            }
        }.toList()
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun unescapeHtml(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
}
