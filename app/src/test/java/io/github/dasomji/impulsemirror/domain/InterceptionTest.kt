package io.github.dasomji.impulsemirror.domain

import java.time.Duration
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from upstream PauseTests.swift and MirrorStyleTests.swift. */
class InterceptionTest {
    private val now = at(2026, 8, 16, 18)

    private fun decide(
        lastStamp: java.time.Instant? = null,
        global: java.time.Instant? = null,
        app: java.time.Instant? = null,
        style: MirrorStyle = MirrorStyle.Screen,
        notifications: Boolean = true
    ) = InterceptionGate.decide(now, lastStamp, global, app, style, notifications)

    @Test
    fun presentsByDefault() {
        assertEquals(GateDecision.Present, decide())
    }

    @Test
    fun cooldownSilencesEchoesInsideTwentySeconds() {
        assertEquals(GateDecision.Silent(SilentReason.Cooldown), decide(lastStamp = now.minusSeconds(19)))
        assertEquals(GateDecision.Present, decide(lastStamp = now.minusSeconds(20)))
        assertFalse(GateDecision.Silent(SilentReason.Cooldown).recordsReach)
    }

    @Test
    fun pauseSilencesButStillCounts() {
        val paused = decide(global = now.plus(Duration.ofHours(1)))
        assertEquals(GateDecision.Silent(SilentReason.Paused), paused)
        assertTrue(paused.recordsReach)
        assertFalse(paused.armsCooldown)
        assertEquals(GateDecision.Silent(SilentReason.Paused), decide(app = now.plus(Duration.ofMinutes(5))))
        assertEquals(GateDecision.Present, decide(global = now.minusSeconds(1)))
    }

    @Test
    fun cooldownWinsOverPause() {
        assertEquals(GateDecision.Silent(SilentReason.Cooldown), decide(lastStamp = now.minusSeconds(5), global = UntilUnpaused))
    }

    @Test
    fun stylesMapToDecisions() {
        assertEquals(GateDecision.Silent(SilentReason.CountingOnly), decide(style = MirrorStyle.Count))
        assertEquals(GateDecision.Notify, decide(style = MirrorStyle.Notification))
        assertEquals(GateDecision.Silent(SilentReason.CountingOnly), decide(style = MirrorStyle.Notification, notifications = false))
        assertTrue(GateDecision.Silent(SilentReason.CountingOnly).armsCooldown)
    }

    @Test
    fun unknownStyleReadsAsDefault() {
        assertEquals(MirrorStyle.Screen, MirrorStyle.from("bogus"))
        assertEquals(MirrorStyle.Screen, MirrorStyle.from(null))
    }

    @Test
    fun untilTomorrowEndsAtEightTheNextMorning() {
        val end = PausePreset.UntilTomorrow.endDate(at(2026, 8, 16, 22), zone)
        assertEquals(at(2026, 8, 17, 8), end)
        assertEquals(at(2026, 8, 17, 8), PausePreset.UntilTomorrow.endDate(at(2026, 8, 17, 6), zone))
    }

    @Test
    fun describeNamesTodayTomorrowAndForever() {
        assertEquals("until 8:00 PM", PausePhrase.describe(at(2026, 8, 16, 20), now, zone, Locale.US).plain())
        assertEquals("until tomorrow at 8:00 AM", PausePhrase.describe(at(2026, 8, 17, 8), now, zone, Locale.US).plain())
        assertEquals("until you unpause", PausePhrase.describe(UntilUnpaused, now, zone, Locale.US))
    }
}

/** CLDR puts a narrow no-break space before AM/PM. */
private fun String.plain() = replace('\u202F', ' ')
