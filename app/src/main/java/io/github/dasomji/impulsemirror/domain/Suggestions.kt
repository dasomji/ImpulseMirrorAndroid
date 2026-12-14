package io.github.dasomji.impulsemirror.domain

/**
 * Apps people most often reach for on autopilot. Only ones actually installed are shown, as
 * "Suggested" in the picker. Order is the display order. Package names, not labels, so this works in
 * any language.
 */
object SuggestedApps {
    val packages: List<String> = listOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.google.android.youtube",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.instagram.barcelona",
        "xyz.blueskyweb.app",
        "com.linkedin.android",
        "com.pinterest",
        "com.discord",
        "tv.twitch.android.app",
        "com.netflix.mediaclient",
        "com.tumblr",
        "com.google.android.gm",
        "org.joinmastodon.android"
    )

    /** Rank of [packageName] among suggestions, or null if it isn't one. */
    fun rank(packageName: String): Int? = packages.indexOf(packageName).takeIf { it >= 0 }
}

/** Whether a query matches an app label: case- and accent-insensitive, any word prefix or substring. */
object AppSearch {
    private fun fold(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()

    fun matches(label: String, query: String): Boolean {
        val q = fold(query.trim())
        return q.isEmpty() || fold(label).contains(q)
    }
}
