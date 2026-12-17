package io.github.dasomji.impulsemirror.data

import io.github.dasomji.impulsemirror.domain.GateDecision
import io.github.dasomji.impulsemirror.domain.InterceptionGate
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.domain.SilentReason
import io.github.dasomji.impulsemirror.domain.SmartMemory
import io.github.dasomji.impulsemirror.domain.Surface
import io.github.dasomji.impulsemirror.domain.isWithinCooldown
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/** The outcome of one foreground event of a tracked app. */
data class InterceptOutcome(val target: TargetEntity, val decision: GateDecision, val reachId: Long?)

/**
 * Turns a tracked app's foreground event into at most one reach (iOS intent seam + `SilentOpen`):
 * a cooldown echo records nothing, a paused or silent open records an un-intercepted reach, and a
 * presented or notified one records an intercepted reach that the reflection later fills in.
 */
class ReachRecorder(private val db: AppDatabase, private val settings: Settings, private val notificationsAllowed: () -> Boolean) {
    suspend fun onForeground(target: TargetEntity, now: Instant = Instant.now()): InterceptOutcome =
        record(target, decide(target, now), now)

    /**
     * The gate's decision for this open, arming the cooldown when it should. Synchronous (preferences only),
     * so the service can act on it within the accessibility callback, before anything touches the database.
     * With [alreadyAsked] the open is counted but doesn't ask again.
     */
    fun decide(
        target: TargetEntity,
        now: Instant = Instant.now(),
        alreadyAsked: Boolean = false,
        zone: ZoneId = ZoneId.systemDefault()
    ): GateDecision {
        val smart = target.mirrorStyle == MirrorStyle.Smart
        val gate = InterceptionGate.decide(
            now = now,
            lastStamp = settings.cooldownStamp(target.id),
            globalPauseUntil = settings.globalPauseUntil,
            appPauseUntil = settings.appPauseUntil(target.id),
            style = target.mirrorStyle,
            notificationsAllowed = notificationsAllowed(),
            smart = if (smart) smartMemory(target.id, zone) else SmartMemory.Fresh
        )
        val decision = if (alreadyAsked && gate.asks) GateDecision.Silent(SilentReason.CountingOnly) else gate
        if (decision.armsCooldown) settings.stampCooldown(target.id, now)
        // Only an open that reached the gate's style choice moves Smart along; an echo or a paused open doesn't.
        if (smart && (decision.asks || decision == GateDecision.Silent(SilentReason.CountingOnly))) {
            settings.rememberSmartOpen(target.id, now, asked = decision.asks, screen = decision == GateDecision.Present)
        }
        return decision
    }

    private fun smartMemory(targetId: Long, zone: ZoneId) = SmartMemory(
        screenAt = settings.smartScreenAt(targetId),
        askedAt = settings.smartAskedAt(targetId),
        screenOffAt = settings.screenOffAt,
        zone = zone
    )

    /** Whether [target]'s own question was asked or answered within the cooldown window. */
    fun askedJustNow(target: TargetEntity, now: Instant): Boolean {
        if (!isWithinCooldown(settings.cooldownStamp(target.id), now)) return false
        return when (target.mirrorStyle.effective(notificationsAllowed())) {
            MirrorStyle.Count -> false
            // Smart's window may have begun with an open it only counted.
            MirrorStyle.Smart -> settings.smartAskedAt(target.id)?.let { asked ->
                settings.smartCountedAt(target.id)?.isAfter(asked) != true
            } == true
            else -> true
        }
    }

    /** Records the reach [decision] calls for, if any. */
    suspend fun record(target: TargetEntity, decision: GateDecision, now: Instant = Instant.now()): InterceptOutcome {
        val reachId = if (decision.recordsReach) {
            db.reaches().insert(
                ReachEntity(
                    uuid = UUID.randomUUID().toString(),
                    targetId = target.id,
                    atMillis = now.toEpochMilli(),
                    surface = (if (target.site != null) Surface.Website else Surface.AppOpen).raw,
                    intercepted = decision.asks
                )
            )
        } else {
            null
        }
        return InterceptOutcome(target, decision, reachId)
    }

    /** Leaving the intercept (open or close) restarts the window, so the app it guarded does not prompt again at once. */
    fun stampExit(targetId: Long, now: Instant = Instant.now()) = settings.stampCooldown(targetId, now)

    /** Saves the user's words on a reach; blank text clears them (a skip). */
    suspend fun saveReflection(reachId: Long, text: String?, inputMethod: String?) {
        val words = text?.trim()?.takeIf { it.isNotEmpty() }
        db.reaches().setReflection(reachId, words, if (words == null) null else inputMethod)
    }

    /** A deliberate journal entry from a mirror: never counted as a reach. */
    suspend fun journal(targetId: Long?, text: String, inputMethod: String, now: Instant = Instant.now()): Long? {
        val words = text.trim().takeIf { it.isNotEmpty() } ?: return null
        return db.reaches().insert(
            ReachEntity(
                uuid = UUID.randomUUID().toString(),
                targetId = targetId,
                atMillis = now.toEpochMilli(),
                surface = Surface.Manual.raw,
                intercepted = false,
                reflection = words,
                inputMethod = inputMethod
            )
        )
    }
}
