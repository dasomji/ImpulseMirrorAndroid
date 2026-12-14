package io.github.dasomji.impulsemirror.domain

/**
 * Keeps the reflection in front while the guarded app is still launching. Some apps start a second activity
 * (a splash hand-off, a permission prompt) a moment after they open, which puts their task back over the
 * reflection before anyone could answer. While a reflection is unanswered, the guarded app coming to the
 * front within [WINDOW_MILLIS] of the reflection appearing sends the reflection back on top.
 */
class ReassertGuard {
    data class Shown(val packageName: String, val targetId: Long, val reachId: Long, val atMillis: Long)

    @Volatile private var shown: Shown? = null

    fun shown(entry: Shown) {
        shown = entry
    }

    /** The reflection was answered, skipped or dismissed. */
    fun resolved(reachId: Long) {
        if (shown?.reachId == reachId) shown = null
    }

    /** The reflection to bring back, if [packageName] just jumped over an unanswered one. */
    fun reassert(packageName: String?, nowMillis: Long): Shown? = shown?.takeIf {
        it.packageName == packageName && nowMillis - it.atMillis in 0 until WINDOW_MILLIS
    }

    companion object {
        const val WINDOW_MILLIS = 6_000L
    }
}
