package io.github.dasomji.impulsemirror.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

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

    /** Whether the user is asked: the reflection screen or a notification. */
    val asks: Boolean get() = this == Present || this == Notify

    /** Whether this decision records a new reach (a paused open is still a reach, an echo is not). */
    val recordsReach: Boolean
        get() = this !is Silent || reason != SilentReason.Cooldown
}

/**
 * What a Smart mirror remembers (docs/adr/0008-smart-mirror-style.md): when it last showed the reflection screen,
 * when it last asked in any way, and when the phone's screen last went off. Smart shows the screen at the first
 * open of a day, a notification at the first open after the screen was off, and otherwise only counts.
 */
data class SmartMemory(val screenAt: Instant?, val askedAt: Instant?, val screenOffAt: Instant?, val zone: ZoneId) {
    /** How this open asks: [MirrorStyle.Screen], [MirrorStyle.Notification] or [MirrorStyle.Count]. */
    fun asks(now: Instant): MirrorStyle = when {
        screenAt == null || screenAt.atZone(zone).toLocalDate() != now.atZone(zone).toLocalDate() -> MirrorStyle.Screen
        askedAt == null || (screenOffAt != null && askedAt.isBefore(screenOffAt)) -> MirrorStyle.Notification
        else -> MirrorStyle.Count
    }

    companion object {
        val Fresh = SmartMemory(null, null, null, ZoneId.systemDefault())
    }
}

/** One decision per foreground event of a tracked app (iOS `InterceptionGate.decide`). */
object InterceptionGate {
    fun decide(
        now: Instant,
        lastStamp: Instant?,
        globalPauseUntil: Instant?,
        appPauseUntil: Instant?,
        style: MirrorStyle,
        notificationsAllowed: Boolean,
        smart: SmartMemory = SmartMemory.Fresh
    ): GateDecision {
        if (isWithinCooldown(lastStamp, now)) return GateDecision.Silent(SilentReason.Cooldown)
        if (globalPauseUntil != null && globalPauseUntil.isAfter(now)) return GateDecision.Silent(SilentReason.Paused)
        if (appPauseUntil != null && appPauseUntil.isAfter(now)) return GateDecision.Silent(SilentReason.Paused)
        val asks = if (style == MirrorStyle.Smart) smart.asks(now) else style
        return when (asks.effective(notificationsAllowed)) {
            MirrorStyle.Screen -> GateDecision.Present
            MirrorStyle.Notification -> GateDecision.Notify
            MirrorStyle.Count, MirrorStyle.Smart -> GateDecision.Silent(SilentReason.CountingOnly)
        }
    }
}
