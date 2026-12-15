package io.github.dasomji.impulsemirror.domain

import java.net.URI

/** Finds the addresses a page offers for its icon, best first. */
object SiteIconLinks {
    /** The pixel size icons are stored at; a larger one gains nothing. */
    const val TARGET_PX = 144
    private const val MAX = 4

    private val comment = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
    private val link = Regex("<link\\b(?:[^>\"']|\"[^\"]*\"|'[^']*')*>", RegexOption.IGNORE_CASE)
    private val attribute = Regex("([a-z-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>\"']+))", RegexOption.IGNORE_CASE)
    private val touchRels = setOf("apple-touch-icon", "apple-touch-icon-precomposed")

    private data class Candidate(val url: String, val px: Int)

    /** Icons linked from [html], then the well-known `/favicon.ico`. Only `https` addresses; SVG can't be decoded. */
    fun find(html: String, pageUrl: String): List<String> {
        val page = runCatching { URI(pageUrl) }.getOrNull() ?: return emptyList()
        val linked = link.findAll(html.replace(comment, "")).mapNotNull { candidate(it.value, page) }.toList()
        // The smallest that is big enough, else the biggest there is.
        val (enough, small) = linked.partition { it.px >= TARGET_PX }
        val ranked = enough.sortedBy { it.px } + small.sortedByDescending { it.px }
        return (ranked.map { it.url }.distinct().take(MAX) + listOfNotNull(resolve(page, "/favicon.ico"))).distinct()
    }

    private fun candidate(tag: String, page: URI): Candidate? {
        val attrs = attribute.findAll(tag).associate { m -> m.groupValues[1].lowercase() to m.groupValues.drop(2).joinToString("") }
        val rels = attrs["rel"].orEmpty().lowercase().split(Regex("\\s+"))
        val touch = rels.any { it in touchRels }
        if (!touch && "icon" !in rels) return null
        val url = resolve(page, attrs["href"]?.replace("&amp;", "&")?.trim().orEmpty()) ?: return null
        if ("svg" in attrs["type"].orEmpty().lowercase() || url.substringBefore('?').endsWith(".svg", ignoreCase = true)) return null
        val declared = attrs["sizes"].orEmpty().lowercase().split(Regex("\\s+")).mapNotNull {
            it.substringBefore('x').toIntOrNull()
        }.maxOrNull()
        return Candidate(url, declared ?: if (touch) 180 else 32)
    }

    private fun resolve(page: URI, href: String): String? {
        if (href.isEmpty()) return null
        val url = runCatching { page.resolve(href) }.getOrNull() ?: return null
        return url.toString().takeIf { url.scheme.equals("https", ignoreCase = true) && url.host != null }
    }
}
