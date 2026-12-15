package io.github.dasomji.impulsemirror.domain

/**
 * Turns the accessibility service's stream of window changes into "a tracked app was just opened" events.
 *
 * Android reports every window change, including navigation inside an app, so an open is a *transition*:
 * the foreground package changes from something else to a tracked app. Our own windows, the system UI
 * (notification shade, volume), keyboards and the framework's own dialogs are transparent: they neither
 * open nor leave anything, so returning from the reflection screen into the app it guarded is not a new open.
 */
class ForegroundTracker(private val ownPackage: String) {
    private var foreground: String? = null

    /** Packages that never count as a foreground change (keyboards are added at runtime). */
    var transparentPackages: Set<String> = DEFAULT_TRANSPARENT

    /**
     * Feed one window-state change. Returns the package when it is a fresh open of a tracked app, else null.
     */
    fun onWindowChanged(packageName: String?, ownVisit: Boolean = false, isTracked: (String) -> Boolean): String? {
        if (packageName.isNullOrEmpty() || packageName in transparentPackages) return null
        // Our reflection and its sheets hand back to the guarded app; opening the app itself (Home, a mirror) is a
        // real visit, so returning to a tracked app from there counts as a new open once the cooldown has passed.
        if (packageName == ownPackage && !ownVisit) return null
        val previous = foreground
        foreground = packageName
        return packageName.takeIf { it != previous && isTracked(it) }
    }

    val current: String? get() = foreground

    companion object {
        /** Stands in for a browser's package while one of its installed web apps is in front. */
        fun webApp(browserPackage: String) = "$browserPackage#webapp"

        /** System UI, the framework, and runtime-permission dialogs an app raises over itself. */
        val DEFAULT_TRANSPARENT = setOf(
            "com.android.systemui",
            "android",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller"
        )
    }
}
