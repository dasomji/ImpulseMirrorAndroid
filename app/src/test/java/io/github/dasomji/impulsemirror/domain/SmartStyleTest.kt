package io.github.dasomji.impulsemirror.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Smart style (docs/adr/0008-smart-mirror-style.md): screen once a day, a notification after the screen was off. */
class SmartStyleTest {
    private val morning = at(2026, 12, 17, 9)

    private fun memory(screenAt: Instant? = null, askedAt: Instant? = screenAt, screenOffAt: Instant? = null) =
        SmartMemory(screenAt, askedAt, screenOffAt, zone)

    private fun decide(now: Instant, smart: SmartMemory, notifications: Boolean = true, lastStamp: Instant? = null) =
        InterceptionGate.decide(now, lastStamp, null, null, MirrorStyle.Smart, notifications, smart)

    @Test
    fun firstOpenOfTheDayShowsTheScreen() {
        assertEquals(GateDecision.Present, decide(morning, memory()))
        assertEquals(GateDecision.Present, decide(morning, memory(screenAt = at(2026, 12, 16, 23, 59))))
    }

    @Test
    fun laterOpensInTheSameSittingOnlyCount() {
        val smart = memory(screenAt = morning)
        assertEquals(GateDecision.Silent(SilentReason.CountingOnly), decide(morning.plusSeconds(60), smart))
        assertEquals(GateDecision.Silent(SilentReason.CountingOnly), decide(at(2026, 12, 17, 22), smart))
    }

    @Test
    fun firstOpenAfterTheScreenWasOffNotifies() {
        val off = morning.plusSeconds(600)
        assertEquals(GateDecision.Notify, decide(off.plusSeconds(60), memory(screenAt = morning, screenOffAt = off)))
    }

    @Test
    fun afterNotifyingItCountsUntilTheScreenIsOffAgain() {
        val off = morning.plusSeconds(600)
        val notified = off.plusSeconds(60)
        val smart = memory(screenAt = morning, askedAt = notified, screenOffAt = off)
        assertEquals(GateDecision.Silent(SilentReason.CountingOnly), decide(notified.plusSeconds(120), smart))
        val offAgain = notified.plusSeconds(300)
        assertEquals(GateDecision.Notify, decide(offAgain.plusSeconds(60), smart.copy(screenOffAt = offAgain)))
    }

    @Test
    fun aNewDayWinsOverTheNotification() {
        val smart = memory(screenAt = at(2026, 12, 16, 20), screenOffAt = at(2026, 12, 16, 23))
        assertEquals(GateDecision.Present, decide(morning, smart))
    }

    @Test
    fun withoutNotificationsItOnlyShowsTheDailyScreen() {
        val off = morning.plusSeconds(600)
        assertEquals(GateDecision.Present, decide(morning, memory(), notifications = false))
        assertEquals(
            GateDecision.Silent(SilentReason.CountingOnly),
            decide(off.plusSeconds(60), memory(screenAt = morning, screenOffAt = off), notifications = false)
        )
    }

    @Test
    fun cooldownStillSilencesEchoes() {
        assertEquals(GateDecision.Silent(SilentReason.Cooldown), decide(morning, memory(), lastStamp = morning.minusSeconds(5)))
    }

    @Test
    fun smartIsStoredByName() {
        assertEquals(MirrorStyle.Smart, MirrorStyle.from("smart"))
    }
}
