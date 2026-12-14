package io.github.dasomji.impulsemirror.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from upstream ImpulseMirrorTests/DayAxisTests.swift. */
class DayAxisTest {
    private val today = day(2026, 8, 16)

    @Test
    fun onDayKeepsTheDayAndDropsBothNeighbours() {
        val reaches = listOf(
            at(2026, 8, 11, 23, 59),
            at(2026, 8, 12, 0, 0),
            at(2026, 8, 12, 12),
            at(2026, 8, 12, 23, 59),
            at(2026, 8, 13, 0, 0)
        ).map {
            R(it)
        }
        assertEquals(3, MirrorStats.onDay(reaches, day(2026, 8, 12), zone).size)
    }

    @Test
    fun onDayCoversAllOfALongDstDay() {
        // 2026-10-25 is 25 hours long in Berlin.
        val reaches = listOf(R(at(2026, 10, 25, 1)), R(at(2026, 10, 25, 23, 30)))
        assertEquals(2, MirrorStats.onDay(reaches, day(2026, 10, 25), zone).size)
    }

    @Test
    fun manualReachesAreExcludedFromCounts() {
        val reaches = listOf(R(at(2026, 8, 12)), R(at(2026, 8, 12), surface = Surface.Manual.raw))
        assertEquals(1, MirrorStats.reaches(reaches).size)
    }

    @Test
    fun windowIsFourteenDaysEndingToday() {
        val days = DayWindow.days(day(2026, 1, 1), today)
        assertEquals(14, days.size)
        assertEquals(today, days.last())
        assertEquals(day(2026, 8, 3), days.first())
    }

    @Test
    fun windowStopsAtTheFirstReach() {
        val days = DayWindow.days(day(2026, 8, 14), today)
        assertEquals(3, days.size)
    }

    @Test
    fun windowIsTodayAloneWhenNothingHasBeenRecorded() {
        assertEquals(listOf(today), DayWindow.days(null, today))
    }

    @Test
    fun selectionFollowsMidnightOnlyWhenStandingOnToday() {
        val window = DayWindow.days(day(2026, 8, 1), today)
        assertEquals(today, DayWindow.selection(null, null, window))
        assertEquals(today, DayWindow.selection(day(2026, 8, 15), day(2026, 8, 15), window))
        assertEquals(day(2026, 8, 11), DayWindow.selection(day(2026, 8, 11), day(2026, 8, 15), window))
        assertEquals(today, DayWindow.selection(day(2026, 7, 1), day(2026, 8, 15), window))
    }

    @Test
    fun whenNamesTheNearDaysRelativelyAndCarriesTheYear() {
        assertEquals("today", DayPhrase.`when`(today, today, Locale.US))
        assertEquals("yesterday", DayPhrase.`when`(day(2026, 8, 15), today, Locale.US))
        assertEquals("on August 14", DayPhrase.`when`(day(2026, 8, 14), today, Locale.US))
        assertTrue(DayPhrase.`when`(day(2025, 12, 28), today, Locale.US).contains("2025"))
    }

    @Test
    fun headlineOnlyNamesTheDayOnToday() {
        assertEquals("You reached for your apps 23 times today", DayPhrase.headline(23, today, today))
        assertEquals("You reached for your apps 106 times", DayPhrase.headline(106, day(2026, 8, 15), today))
        assertEquals("You reached for your apps once today", DayPhrase.headline(1, today, today))
        assertEquals("You haven't reached for your apps today", DayPhrase.headline(0, today, today))
        assertEquals("You didn't reach for your apps", DayPhrase.headline(0, day(2026, 8, 15), today))
    }

    @Test
    fun displayNamesTheDayInTheGreetingsVoice() {
        assertEquals("Today.", DayPhrase.display(today, today, Locale.US))
        assertEquals("Yesterday.", DayPhrase.display(day(2026, 8, 15), today, Locale.US))
        assertEquals("August 12.", DayPhrase.display(day(2026, 8, 12), today, Locale.US))
    }

    @Test
    fun copyCarriesNoEmDashes() {
        (0..20).map { today.minusDays(it.toLong()) }.forEach {
            assertFalse(DayPhrase.display(it, today).contains('—'))
            assertFalse(DayPhrase.headline(3, it, today).contains('—'))
        }
    }
}
