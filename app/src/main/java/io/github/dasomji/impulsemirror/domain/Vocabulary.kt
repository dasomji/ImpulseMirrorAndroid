package io.github.dasomji.impulsemirror.domain

/**
 * What started a reach (iOS `Surface`). Raw values are stored as strings so a vocabulary change degrades
 * instead of trapping. Android adds [AppOpen] for the accessibility interception; iOS-only surfaces are not written.
 */
enum class Surface(val raw: String, val eventClass: String) {
    /** A tracked app came to the foreground and our interception saw it (Android's equivalent of iOS `appIntent`). */
    AppOpen("androidAppOpen", "open"),

    /** A tracked website came up in a browser (Android's equivalent of iOS `safariExt`). */
    Website("androidWebsite", "open"),

    /** A reflection the user started on purpose from the mirror: journaling, never counted as a reach. */
    Manual("manual", "journal")
    ;

    companion object {
        fun from(raw: String): Surface? = entries.firstOrNull { it.raw == raw }

        /** Surfaces that never count as reaches (iOS `MirrorStats.uncounted`). */
        val uncounted: Set<String> = setOf(Manual.raw, "closeIntent")
    }
}

/** Provenance of a reflection's words (iOS `InputMethod`). */
enum class InputMethod(val raw: String) {
    Typed("typed"),
    Spoken("spoken"),
    Buttons("buttons"),
    Mixed("mixed")
    ;

    companion object {
        fun from(raw: String?): InputMethod? = entries.firstOrNull { it.raw == raw }

        /** Which of the four a reflection is, from what actually contributed to it. */
        fun resolve(voice: Boolean, keyboard: Boolean, guided: Boolean): InputMethod = when {
            !voice && !keyboard && guided -> Buttons
            voice && !keyboard && !guided -> Spoken
            !voice && keyboard && !guided -> Typed
            !voice && !keyboard && !guided -> Typed
            else -> Mixed
        }
    }
}

/** How a mirror asks (iOS `MirrorStyle`; Smart is Android's own, docs/adr/0008-smart-mirror-style.md). */
enum class MirrorStyle(val raw: String, val label: String) {
    Screen("screen", "Standard"),
    Smart("smart", "Smart"),
    Notification("notification", "Minimal"),
    Count("count", "Silent")
    ;

    fun blurb(app: String): String = when (this) {
        Screen -> "The reflection screen opens before $app does. You can write something, or skip straight through."
        Smart ->
            "The reflection screen opens the first time you open $app each day. After that it only counts. " +
                "Once your screen has been off, the next open asks with a notification instead."
        Notification -> "A notification asks you to reflect every time you open $app. Reply right from the notification."
        Count -> "No reflections. Your mirror keeps counting every time you open $app."
    }

    /** Minimal falls back to Silent while notifications are off. */
    fun effective(notificationsAllowed: Boolean): MirrorStyle = if (this == Notification && !notificationsAllowed) Count else this

    /** Whether it asks with a notification at times; Smart without them asks only with the screen, once a day. */
    val usesNotifications: Boolean get() = this == Notification || this == Smart

    /** Whether it shows the reflection screen at times, so choosing it first shows how a reflection is answered. */
    val showsScreen: Boolean get() = this == Screen || this == Smart

    /** What this style does while notifications are off; null when they don't matter to it. */
    val withoutNotifications: String?
        get() = when (this) {
            Notification -> "just counting"
            Smart -> "only asking with the screen, once a day"
            else -> null
        }

    companion object {
        val Default = Screen

        fun from(raw: String?): MirrorStyle = entries.firstOrNull { it.raw == raw } ?: Default
    }
}

/** Settings summary of how the mirrors ask: "2 Standard, 1 Silent", or one label when they all agree. */
object MirrorStyles {
    fun summary(styles: List<MirrorStyle>): String? {
        if (styles.isEmpty()) return null
        val counts = MirrorStyle.entries.associateWith { s -> styles.count { it == s } }.filterValues { it > 0 }
        return counts.keys.singleOrNull()?.let { "${it.label} for every mirror" }
            ?: counts.entries.joinToString(", ") { (style, n) -> "$n ${style.label}" }
    }
}
