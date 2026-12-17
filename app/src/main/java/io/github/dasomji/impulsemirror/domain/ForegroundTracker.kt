package io.github.dasomji.impulsemirror.domain

/**
 * Turns the accessibility service's stream of window changes into "a tracked app was just opened" events.
 *
 * Android reports every window change, including navigation inside an app, so an open is a *transition*:
 * the foreground package changes from something else to a tracked app. Our own windows, the system UI
 * (notification shade, volume), keyboards and the framework's own dialogs are transparent: they neither
 * open nor leave anything, so returning from the reflection screen into the app it guarded is not a new open.
 * Nor does anything seen while the screen is off or locked, or what flashes by in the moment after unlocking:
 * coming back to the app that was in front when the screen went off is not a new open, whatever the phone shows
 * on its lock screen, always-on display or unlock animation.
 */
class ForegroundTracker(private val ownPackage: String) {
    private var foreground: String? = null

    /** Packages that never count as a foreground change (keyboards are added at runtime). */
    var transparentPackages: Set<String> = DEFAULT_TRANSPARENT

    /** What was in front when the screen went off, until it is back or the moment after unlocking has passed. */
    private var asleepWith: String? = null

    /** When the screen was unlocked (or came on unlocked) after going off. */
    private var awakeSince: Long? = null

    /** The screen went off. */
    fun onScreenOff() {
        asleepWith = foreground
        awakeSince = null
    }

    /** The screen is on and unlocked again. */
    fun onAwake(nowMillis: Long) {
        if (asleepWith != null && awakeSince == null) awakeSince = nowMillis
    }

    /**
     * Feed one window-state change. Returns the package when it is a fresh open of a tracked app, else null.
     * [hidden]: the screen is off or locked, so the window can't be something the user opened.
     */
    fun onWindowChanged(
        packageName: String?,
        ownVisit: Boolean = false,
        hidden: Boolean = false,
        nowMillis: Long = 0L,
        isTracked: (String) -> Boolean
    ): String? {
        if (hidden || packageName.isNullOrEmpty() || packageName in transparentPackages) return null
        asleepWith?.let { resuming ->
            val since = awakeSince ?: nowMillis.also { awakeSince = it }
            when {
                nowMillis - since >= RESUME_MILLIS -> asleepWith = null
                // Back where the screen went off: nothing was left or opened.
                packageName == resuming -> {
                    asleepWith = null
                    foreground = resuming
                    return null
                }
                // The unlock animation passing by (often the home screen); not yet a choice.
                else -> return null
            }
        }
        // Our reflection and its sheets hand back to the guarded app; opening the app itself (Home, a mirror) is a
        // real visit, so returning to a tracked app from there counts as a new open once the cooldown has passed.
        if (packageName == ownPackage && !ownVisit) return null
        val previous = foreground
        foreground = packageName
        return packageName.takeIf { it != previous && isTracked(it) }
    }

    val current: String? get() = foreground

    companion object {
        /** How long after unlocking other windows may flash by before the app that was in front comes back. */
        const val RESUME_MILLIS = 1_000L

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
