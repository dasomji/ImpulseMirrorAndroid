package io.github.dasomji.impulsemirror.domain

import java.time.Duration
import java.time.Instant

/** The cooldown window: re-opens inside it are the same reach (iOS `RetriggerGuard.window`). */
val CooldownWindow: Duration = Duration.ofSeconds(20)

/** Whether a reach stamped at [lastStamp] still covers [now]. */
fun isWithinCooldown(lastStamp: Instant?, now: Instant): Boolean =
    lastStamp != null && !now.isBefore(lastStamp) && Duration.between(lastStamp, now) < CooldownWindow

/** Reasons the intercept stays silent (iOS `InterceptionGate.Reason`). */
enum class SilentReason { Cooldown, Paused, CountingOnly }

sealed interface GateDecision {
    data object Present : GateDecision

    data object Notify : GateDecision

    data class Silent(val reason: SilentReason) : GateDecision

    /** Whether this decision starts a new cooldown window. */
    val armsCooldown: Boolean
        get() = when (this) {
            Present, Notify -> true
            is Silent -> reason == SilentReason.CountingOnly
        }

    /** Whether this decision records a new reach (a paused open is still a reach, an echo is not). */
    val recordsReach: Boolean
        get() = this !is Silent || reason != SilentReason.Cooldown
}

/** One decision per foreground event of a tracked app (iOS `InterceptionGate.decide`). */
object InterceptionGate {
    fun decide(
        now: Instant,
        lastStamp: Instant?,
        globalPauseUntil: Instant?,
        appPauseUntil: Instant?,
        style: MirrorStyle,
        notificationsAllowed: Boolean
    ): GateDecision {
        if (isWithinCooldown(lastStamp, now)) return GateDecision.Silent(SilentReason.Cooldown)
        if (globalPauseUntil != null && globalPauseUntil.isAfter(now)) return GateDecision.Silent(SilentReason.Paused)
        if (appPauseUntil != null && appPauseUntil.isAfter(now)) return GateDecision.Silent(SilentReason.Paused)
        return when (style.effective(notificationsAllowed)) {
            MirrorStyle.Screen -> GateDecision.Present
            MirrorStyle.Count -> GateDecision.Silent(SilentReason.CountingOnly)
            MirrorStyle.Notification -> GateDecision.Notify
        }
    }
}
