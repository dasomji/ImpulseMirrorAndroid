package io.github.dasomji.impulsemirror.domain

/**
 * Turns the hosts a browser shows into "a tracked website was just opened" events: the website counterpart of
 * [ForegroundTracker]. An open is a transition to a tracked domain, whether by navigating, by switching tabs, or by
 * coming back to a browser that still shows it. Pages within the same domain are not new opens.
 */
class SiteTracker {
    private var browser: String? = null
    private var settled = false

    /** When the address that may be left over was first seen on this visit. */
    private var leftoverSince: Long? = null
    private var site: String? = null

    /** The host each browser showed last, to recognise an address left over from the previous visit. */
    private val lastHost = HashMap<String, String>()

    sealed interface Page {
        data class Opened(val domain: String) : Page

        /** The address may be left over from before; look again after [millis]. */
        data class Settling(val millis: Long) : Page

        data object Nothing : Page
    }

    /** A different app (or browser) came to the front; any website that was open is left. */
    fun onForeground(packageName: String?) {
        browser = packageName
        settled = false
        leftoverSince = null
        site = null
    }

    /** [packageName]'s address bar shows [host]. [match] maps it to a tracked domain. */
    fun onPage(packageName: String, host: String, nowMillis: Long, match: (String) -> String?): Page {
        if (packageName != browser) return Page.Nothing
        if (!settled) {
            // A link from another app brings the browser up with its old tab for a few frames. An address that differs
            // from the one it was left on is new for sure; otherwise it has to stay put for a moment.
            val last = lastHost[packageName]
            if (match(host) != null && (last == null || last == host)) {
                val since = leftoverSince ?: nowMillis.also { leftoverSince = it }
                val remaining = since + SETTLE_MILLIS - nowMillis
                if (remaining > 0) return Page.Settling(remaining)
            }
            settled = true
        }
        lastHost[packageName] = host
        val previous = site
        site = match(host)
        return site?.takeIf { it != previous }?.let(Page::Opened) ?: Page.Nothing
    }

    companion object {
        const val SETTLE_MILLIS = 300L
    }
}
