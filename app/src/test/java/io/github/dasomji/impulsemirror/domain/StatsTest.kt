package io.github.dasomji.impulsemirror.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTest {
    private val now = at(2026, 8, 16, 18)

    @Test
    fun peakWindowWrapsMidnight() {
        val hours = MutableList(24) { 0 }
        hours[23] = 3
        hours[0] = 3
        hours[1] = 3
        assertEquals(23, MirrorStats.peakWindowStart(hours))
        assertNull(MirrorStats.peakWindowStart(List(24) { 0 }))
    }

    @Test
    fun weekOverWeekNeedsAFullyObservedPriorWeek() {
        val reaches = listOf(at(2026, 8, 16), at(2026, 8, 12), at(2026, 8, 8), at(2026, 8, 5)).map { R(it) }
        val w = MirrorStats.weekOverWeek(reaches, now, zone, observedSince = at(2026, 7, 1))
        assertEquals(2, w.thisWeek)
        assertEquals(2, w.previous)
        assertTrue(w.hasFullPriorWeek)
        assertFalse(MirrorStats.weekOverWeek(reaches, now, zone, observedSince = at(2026, 8, 6)).hasFullPriorWeek)
    }

    @Test
    fun trendNoteSaysDirectionAndPercent() {
        assertEquals(
            "You tried to open Reddit 3 times this week, down 50% from 6 the week before.",
            MirrorStats.trendNote("Reddit", MirrorStats.WeekOverWeek(3, 6, true))
        )
        assertEquals("You tried to open Reddit once this week.", MirrorStats.trendNote("Reddit", MirrorStats.WeekOverWeek(1, 0, true)))
        assertEquals(
            "You tried to open Reddit 4 times this week, the same as the week before.",
            MirrorStats.trendNote("Reddit", MirrorStats.WeekOverWeek(4, 4, true))
        )
    }

    @Test
    fun dotPlotSummaryNamesThePeakHour() {
        val hours = MutableList(24) { 0 }
        hours[14] = 2
        hours[9] = 1
        assertEquals("Reached 3 times today, most between 2 PM and 3 PM.", MirrorStats.dotPlotSummary(hours, "today", Locale.US))
        assertEquals("No reaches yesterday.", MirrorStats.dotPlotSummary(List(24) { 0 }, "yesterday", Locale.US))
    }

    @Test
    fun dailySeriesEndsToday() {
        val series = MirrorStats.dailySeries(listOf(R(at(2026, 8, 16, 9)), R(at(2026, 8, 15))), 14, now, zone)
        assertEquals(14, series.size)
        assertEquals(day(2026, 8, 16) to 1, series.last())
        assertEquals(1, series[12].second)
    }

    @Test
    fun countByTargetIgnoresRowsWithoutTarget() {
        val counts = MirrorStats.countByTarget(
            listOf(R(now, targetId = 1), R(now, targetId = 1), R(now, targetId = 2), R(now, targetId = null))
        )
        assertEquals(mapOf(1L to 2, 2L to 1), counts)
    }
}

class ObservationTest {
    private val windows = listOf(Observation.Window(at(2026, 8, 1, 9), at(2026, 8, 5, 12)), Observation.Window(at(2026, 8, 10, 8), null))

    @Test
    fun aDayIsObservedWhenAnyWindowOverlapsIt() {
        org.junit.Assert.assertTrue(Observation.observed(day(2026, 8, 5), windows, zone))
        org.junit.Assert.assertFalse(Observation.observed(day(2026, 8, 7), windows, zone))
        org.junit.Assert.assertTrue(Observation.observed(day(2026, 8, 20), windows, zone))
    }

    @Test
    fun watchingSinceIsTheOpenWindow() {
        assertEquals(at(2026, 8, 10, 8), Observation.watchingSince(windows))
    }

    @Test
    fun unobservedNoteCopy() {
        assertEquals("One of these days is blank because the mirror was removed.", Observation.unobservedNote(1))
        assertEquals(null, Observation.unobservedNote(0))
    }
}
