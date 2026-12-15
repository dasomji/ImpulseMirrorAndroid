package io.github.dasomji.impulsemirror.domain

import java.net.IDN

/**
 * A website as a tracked target (iOS `WebTarget`, whole-domain scope): `reddit.com` covers every page on the
 * host and its subdomains. It shares the targets table with apps; its key carries a prefix no package name can have.
 */
object Website {
    private const val PREFIX = "site:"
    private val label = Regex("[a-z0-9_]([a-z0-9_-]*[a-z0-9_])?")

    fun key(domain: String): String = PREFIX + domain

    /** The domain behind a target's key, or null when the key is an app's package name. */
    fun domain(key: String): String? = if (key.startsWith(PREFIX)) key.removePrefix(PREFIX) else null

    /**
     * The host of a link or bare domain, lower-case and without `www.`; null for anything else, such as search
     * words or a browser's own pages.
     */
    fun host(text: String): String? {
        // Some browsers wrap the address in invisible direction marks.
        val trimmed = text.trim { it.isWhitespace() || it.category == CharCategory.FORMAT }
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val scheme = trimmed.substringBefore("://", "").lowercase()
        if (scheme.isNotEmpty() && scheme != "http" && scheme != "https") return null
        val authority = trimmed.substringAfter("://").takeWhile { it !in "/?#" }
        val name = authority.substringAfterLast('@').substringBefore(':').trimEnd('.')
        val ascii = runCatching { IDN.toASCII(name) }.getOrNull()?.lowercase()?.removePrefix("www.") ?: return null
        val labels = ascii.split('.')
        return ascii.takeIf { labels.size >= 2 && labels.all(label::matches) && labels.last().any(Char::isLetter) }
    }

    /** The most specific of [domains] that covers [host]: the domain itself or any subdomain of it. */
    fun match(host: String, domains: Collection<String>): String? =
        domains.filter { host == it || host.endsWith(".$it") }.maxByOrNull { it.length }
}
