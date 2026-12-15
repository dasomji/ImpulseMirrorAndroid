package io.github.dasomji.impulsemirror.domain

/**
 * An installed web app (PWA) as a tracked target. A web app added to the home screen is only a shortcut into its
 * browser: it has no package, and Android tells other apps nothing about it. So it is known by its browser and its
 * name, and it can be offered once it has been opened (docs/adr/0007-web-app-mirrors.md).
 */
data class WebApp(val browser: String, val name: String) {
    /** Its key in the targets table, where apps have their package name. */
    val key: String get() = "$PREFIX$browser/$name"

    companion object {
        private const val PREFIX = "webapp:"

        fun of(key: String?): WebApp? {
            if (key == null || !key.startsWith(PREFIX)) return null
            val (browser, name) = key.removePrefix(PREFIX).split('/', limit = 2).takeIf { it.size == 2 } ?: return null
            return WebApp(browser, name).takeIf { browser.isNotEmpty() && name.isNotEmpty() }
        }
    }
}

/**
 * Works out which web app a browser's window belongs to. Chromium browsers put its name in the window's title.
 * Firefox doesn't, but it starts web apps from the home screen through an activity of their own, so the icon
 * tapped just before names it.
 */
class WebAppNames {
    private data class Tap(val label: String, val atMillis: Long)

    private var tap: Tap? = null
    private var launchedAt: Long? = null

    fun onHomeTap(label: String, nowMillis: Long) {
        tap = label.trim().takeIf { it.isNotEmpty() }?.let { Tap(it, nowMillis) }
    }

    /** The web app's name, or null when this window doesn't give it away. [browserLabel] is never one. */
    fun nameOf(className: String, title: String?, browserLabel: String?, nowMillis: Long): String? {
        if (!className.startsWith("org.mozilla.") && !className.startsWith("mozilla.")) {
            return title?.trim()?.takeIf { it.isNotEmpty() && it != browserLabel }
        }
        if (className.endsWith(".WebAppLauncherActivity")) launchedAt = nowMillis
        val tapped = tap?.takeIf { nowMillis - it.atMillis in 0..LINK_MILLIS } ?: return null
        if (launchedAt?.let { nowMillis - it in 0..LINK_MILLIS } != true) return null
        tap = null
        launchedAt = null
        return tapped.label
    }

    private companion object {
        /** A tap and the launch it caused are at most this far apart, with room for a cold start on a slow phone. */
        const val LINK_MILLIS = 6_000L
    }
}

/** What the user mirrors around one browser. */
data class BrowserMirrors(
    val browser: String,
    /** The browser itself has a mirror. */
    val tracked: Boolean,
    /** That mirror also counts the browser's web apps. */
    val countsWebApps: Boolean,
    /** Keys of the mirrored web apps that live in this browser. */
    val webApps: Set<String>
) {
    /**
     * What a window of this browser counts as: the browser, one of its mirrored web apps, or a stand-in for a web app
     * that shouldn't count. Null when that can't be told yet. [current] is what is in front so far, [named] the web
     * app this window gave away.
     */
    fun inFront(window: BrowserWindow, current: String?, named: WebApp?): String? {
        val standIn = ForegroundTracker.webApp(browser)
        val here = current?.takeIf { it == browser || it == standIn || it in webApps }
        return when (window) {
            BrowserWindow.Browser -> browser
            BrowserWindow.WebApp -> {
                // Later windows of the same web app don't repeat its name.
                val key = if (named != null) named.key else here
                when {
                    key != null && key in webApps -> key
                    tracked && !countsWebApps -> standIn
                    else -> browser
                }
            }
            BrowserWindow.Unknown -> here ?: browser.takeIf { !tracked || (countsWebApps && webApps.isEmpty()) }
        }
    }
}
