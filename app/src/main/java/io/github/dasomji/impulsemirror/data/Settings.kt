package io.github.dasomji.impulsemirror.data

import android.content.Context
import android.content.SharedPreferences
import io.github.dasomji.impulsemirror.domain.MirrorSort
import java.time.Instant
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Device-local preferences: pauses, cooldown stamps, onboarding and app lock. SharedPreferences rather than
 * DataStore because the accessibility service reads pause and cooldown synchronously on every foreground event
 * (docs/adr/0001-interception-mechanism.md); [changes] gives the UI a reactive view.
 */
class Settings(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("impulse-mirror", Context.MODE_PRIVATE)

    var onboardingComplete: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDED, value).apply()

    var appLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_APP_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_APP_LOCK, value).apply()

    /** The service (class name) the user is off in system Settings turning on, so that one can bring them back. */
    var awaitingAccessibility: String?
        get() = prefs.getString(KEY_AWAITING_ACCESS, null)
        set(value) = prefs.edit().putString(KEY_AWAITING_ACCESS, value).apply()

    /** Whether the user has seen how to answer a reflection (shown the first time they choose Standard). */
    var reflectionGuideSeen: Boolean
        get() = prefs.getBoolean(KEY_REFLECTION_GUIDE, false)
        set(value) = prefs.edit().putBoolean(KEY_REFLECTION_GUIDE, value).apply()

    /** How Home lists the mirrors. */
    var mirrorSort: MirrorSort
        get() = MirrorSort.from(prefs.getString(KEY_MIRROR_SORT, null))
        set(value) = prefs.edit().putString(KEY_MIRROR_SORT, value.raw).apply()

    var globalPauseUntil: Instant?
        get() = instant(KEY_PAUSE)
        set(value) = putInstant(KEY_PAUSE, value)

    fun appPauseUntil(targetId: Long): Instant? = instant(appPauseKey(targetId))

    fun setAppPauseUntil(targetId: Long, until: Instant?) = putInstant(appPauseKey(targetId), until)

    fun cooldownStamp(targetId: Long): Instant? = instant("cooldown.$targetId")

    fun stampCooldown(targetId: Long, at: Instant) = putInstant("cooldown.$targetId", at)

    /** When the phone's screen last went off: a Smart mirror's next open asks again (docs/adr/0008-smart-mirror-style.md). */
    var screenOffAt: Instant?
        get() = instant(KEY_SCREEN_OFF)
        set(value) = putInstant(KEY_SCREEN_OFF, value)

    /** When this Smart mirror last showed the reflection screen. */
    fun smartScreenAt(targetId: Long): Instant? = instant("smart.screen.$targetId")

    /** When this Smart mirror last asked, with the screen or a notification. */
    fun smartAskedAt(targetId: Long): Instant? = instant("smart.asked.$targetId")

    /** When this Smart mirror last only counted. */
    fun smartCountedAt(targetId: Long): Instant? = instant("smart.counted.$targetId")

    /** Remembers how a Smart mirror's open went: [screen] when it showed the screen, [asked] when it asked at all. */
    fun rememberSmartOpen(targetId: Long, at: Instant, asked: Boolean, screen: Boolean) {
        prefs.edit().apply {
            if (screen) putLong("smart.screen.$targetId", at.toEpochMilli())
            putLong(if (asked) "smart.asked.$targetId" else "smart.counted.$targetId", at.toEpochMilli())
        }.apply()
    }

    /** Whether opening one of this browser's installed web apps also opens its mirror; off unless asked for. */
    fun countsWebApps(targetId: Long): Boolean = prefs.getBoolean(webAppsKey(targetId), false)

    fun setCountsWebApps(targetId: Long, counts: Boolean) = prefs.edit().putBoolean(webAppsKey(targetId), counts).apply()

    /** Keys of the web apps opened on this phone so far: the only way to know which ones there are. */
    val seenWebApps: Set<String> get() = prefs.getStringSet(KEY_SEEN_WEB_APPS, null).orEmpty()

    fun rememberWebApp(key: String) {
        val seen = seenWebApps
        if (key !in seen) prefs.edit().putStringSet(KEY_SEEN_WEB_APPS, seen + key).apply()
    }

    /** Housekeeping when a target leaves the tracked set (iOS `Target.pruneResidue`). */
    fun forget(targetId: Long) {
        prefs.edit().remove(appPauseKey(targetId)).remove("cooldown.$targetId").remove(webAppsKey(targetId))
            .remove("smart.screen.$targetId").remove("smart.asked.$targetId").remove("smart.counted.$targetId").apply()
    }

    /** Emits the changed key (or null on first collection) whenever a preference changes. */
    val changes: Flow<String?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> trySend(key) }
        trySend(null)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun instant(key: String): Instant? = prefs.getLong(key, 0L).takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    private fun putInstant(key: String, value: Instant?) {
        prefs.edit().apply { if (value == null) remove(key) else putLong(key, value.toEpochMilli()) }.apply()
    }

    private fun webAppsKey(targetId: Long) = "webApps.$targetId"

    private fun appPauseKey(targetId: Long) = "pause.app.$targetId"

    private companion object {
        const val KEY_ONBOARDED = "onboarding.complete"
        const val KEY_APP_LOCK = "appLock.enabled"
        const val KEY_PAUSE = "pause.global"
        const val KEY_SCREEN_OFF = "screen.offAt"
        const val KEY_AWAITING_ACCESS = "setup.awaitingService"
        const val KEY_SEEN_WEB_APPS = "webApps.seen"
        const val KEY_REFLECTION_GUIDE = "guide.reflectionSeen"
        const val KEY_MIRROR_SORT = "home.mirrorSort"
    }
}
