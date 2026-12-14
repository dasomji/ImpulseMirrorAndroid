package io.github.dasomji.impulsemirror.data

import android.content.Context
import android.content.SharedPreferences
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

    /** Set while the user is off in system Settings turning the service on, so it can bring them back. */
    var awaitingAccessibility: Boolean
        get() = prefs.getBoolean(KEY_AWAITING_ACCESS, false)
        set(value) = prefs.edit().putBoolean(KEY_AWAITING_ACCESS, value).apply()

    /** Whether the user has seen how to answer a reflection (shown the first time they choose Standard). */
    var reflectionGuideSeen: Boolean
        get() = prefs.getBoolean(KEY_REFLECTION_GUIDE, false)
        set(value) = prefs.edit().putBoolean(KEY_REFLECTION_GUIDE, value).apply()

    var globalPauseUntil: Instant?
        get() = instant(KEY_PAUSE)
        set(value) = putInstant(KEY_PAUSE, value)

    fun appPauseUntil(targetId: Long): Instant? = instant(appPauseKey(targetId))

    fun setAppPauseUntil(targetId: Long, until: Instant?) = putInstant(appPauseKey(targetId), until)

    fun cooldownStamp(targetId: Long): Instant? = instant("cooldown.$targetId")

    fun stampCooldown(targetId: Long, at: Instant) = putInstant("cooldown.$targetId", at)

    /** Housekeeping when a target leaves the tracked set (iOS `Target.pruneResidue`). */
    fun forget(targetId: Long) {
        prefs.edit().remove(appPauseKey(targetId)).remove("cooldown.$targetId").apply()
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

    private fun appPauseKey(targetId: Long) = "pause.app.$targetId"

    private companion object {
        const val KEY_ONBOARDED = "onboarding.complete"
        const val KEY_APP_LOCK = "appLock.enabled"
        const val KEY_PAUSE = "pause.global"
        const val KEY_AWAITING_ACCESS = "setup.awaitingAccessibility"
        const val KEY_REFLECTION_GUIDE = "guide.reflectionSeen"
    }
}
