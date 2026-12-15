package io.github.dasomji.impulsemirror.domain

/**
 * Where a browser shows the address of the page in front. The website service looks for this one element and
 * reads nothing else (docs/adr/0005-website-mirrors.md).
 */
data class AddressBar(
    val packageName: String,
    /** Full view id, for a direct lookup. */
    val viewId: String? = null,
    /** Compose test tag, for toolbars whose elements can't be looked up by id. */
    val tag: String? = null
)

object Browsers {
    private fun chromium(packageName: String) = AddressBar(packageName, viewId = "$packageName:id/url_bar")

    private fun firefox(packageName: String) =
        AddressBar(packageName, viewId = "$packageName:id/mozac_browser_toolbar_url_view", tag = "ADDRESSBAR_URL_BOX")

    /** Must list the same packages as `res/xml/website_service.xml`, which keeps Android from sending us any other app. */
    val all: List<AddressBar> = listOf(
        chromium("com.android.chrome"),
        chromium("com.chrome.beta"),
        chromium("com.chrome.dev"),
        chromium("com.chrome.canary"),
        chromium("org.chromium.chrome"),
        chromium("com.brave.browser"),
        chromium("com.brave.browser_beta"),
        chromium("com.microsoft.emmx"),
        chromium("com.vivaldi.browser"),
        chromium("app.vanadium.browser"),
        chromium("org.cromite.cromite"),
        firefox("org.mozilla.firefox"),
        firefox("org.mozilla.firefox_beta"),
        firefox("org.mozilla.fenix"),
        firefox("org.mozilla.fennec_fdroid"),
        firefox("org.ironfoxoss.ironfox"),
        AddressBar("com.duckduckgo.mobile.android", viewId = "com.duckduckgo.mobile.android:id/omnibarTextInput"),
        AddressBar("com.sec.android.app.sbrowser", viewId = "com.sec.android.app.sbrowser:id/location_bar_edit_text")
    )

    private val byPackage = all.associateBy { it.packageName }

    /** Firefox and its forks, whose windows don't say which web app they show (see [WebAppNames]). */
    fun hidesWebAppNames(packageName: String?): Boolean = byPackage[packageName]?.tag != null

    fun addressBar(packageName: String?): AddressBar? = byPackage[packageName]

    /**
     * The host an address bar shows. [description] is the spoken form some toolbars use instead of text:
     * "reddit.com/r/all. Search or enter address".
     */
    fun shownHost(text: String?, description: String?): String? {
        if (!text.isNullOrBlank()) return Website.host(text)
        val spoken = description?.trim() ?: return null
        val address = spoken.takeWhile { !it.isWhitespace() }
        // Search words shown in the bar ("reddit.com login. Search or…") are not an address.
        if (address.length < spoken.length && !address.endsWith('.')) return null
        return Website.host(address)
    }
}

/** What a browser's window is, told apart by the activity class Android reports with it. */
enum class BrowserWindow {
    /** Tabs, or a page opened inside another app. */
    Browser,

    /** An installed web app (PWA): the browser's process, but not the browser. */
    WebApp,

    /** A dialog, a splash screen, or no class at all: says nothing about what is behind it. */
    Unknown
    ;

    companion object {
        /** [isActivity] tells real activities from views and dialogs, whose class names are arbitrary. */
        fun of(className: String?, isActivity: (String) -> Boolean): BrowserWindow {
            if (className.isNullOrEmpty() || !isActivity(className)) return Unknown
            val name = className.substringAfterLast('.')
            val webApp = listOf("WebApp", "WebApk").any { name.contains(it, ignoreCase = true) } ||
                // Firefox shows web apps and pages opened from other apps in the same activity.
                name == "ExternalAppBrowserActivity"
            return if (webApp) WebApp else Browser
        }
    }
}
