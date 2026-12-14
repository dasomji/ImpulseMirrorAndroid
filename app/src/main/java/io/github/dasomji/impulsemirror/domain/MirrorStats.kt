package io.github.dasomji.impulsemirror.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The minimal view of a reach the statistics need. */
interface ReachLike {
    val at: Instant
    val surface: String
    val targetId: Long?
}

/** Counting rules shared by the home, each mirror and the export (iOS `MirrorStats`). */
object MirrorStats {
    fun <R : ReachLike> reaches(all: List<R>): List<R> = all.filter { it.surface !in Surface.uncounted }

    fun <R : ReachLike> onDay(reaches: List<R>, day: LocalDate, zone: ZoneId): List<R> {
        val start = day.atStartOfDay(zone).toInstant()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant()
        return reaches.filter { !it.at.isBefore(start) && it.at.isBefore(end) }
    }

    fun <R : ReachLike> byHour(reaches: List<R>, zone: ZoneId): List<Int> {
        val counts = IntArray(24)
        reaches.forEach { counts[it.at.atZone(zone).hour]++ }
        return counts.toList()
    }

    fun <R : ReachLike> countByTarget(reaches: List<R>): Map<Long, Int> = reaches.mapNotNull { it.targetId }.groupingBy { it }.eachCount()

    /** One count per day for the last [days] days ending today, oldest first. */
    fun <R : ReachLike> dailySeries(reaches: List<R>, days: Int, now: Instant, zone: ZoneId): List<Pair<LocalDate, Int>> {
        val byDay = reaches.groupingBy { it.at.atZone(zone).toLocalDate() }.eachCount()
        val today = now.atZone(zone).toLocalDate()
        return (days - 1 downTo 0).map { offset -> today.minusDays(offset.toLong()).let { it to (byDay[it] ?: 0) } }
    }

    /** Start hour of the busiest three-hour window, wrapping midnight; null when there is nothing. */
    fun peakWindowStart(hourCounts: List<Int>): Int? {
        if (hourCounts.sum() <= 0) return null
        var bestStart = 0
        var bestSum = -1
        for (start in 0 until 24) {
            val sum = (0 until 3).sumOf { hourCounts[(start + it) % 24] }
            if (sum > bestSum) {
                bestStart = start
                bestSum = sum
            }
        }
        return bestStart
    }

    data class WeekOverWeek(val thisWeek: Int, val previous: Int, val hasFullPriorWeek: Boolean)

    /** This week (today and the six days before) against the seven before that. */
    fun <R : ReachLike> weekOverWeek(reaches: List<R>, now: Instant, zone: ZoneId, observedSince: Instant?): WeekOverWeek {
        val today = now.atZone(zone).toLocalDate()
        val weekStart = today.minusDays(6).atStartOfDay(zone).toInstant()
        val priorStart = today.minusDays(13).atStartOfDay(zone).toInstant()
        val thisWeek = reaches.count { !it.at.isBefore(weekStart) }
        val previous = reaches.count { !it.at.isBefore(priorStart) && it.at.isBefore(weekStart) }
        val full = observedSince != null && !observedSince.isAfter(priorStart)
        return WeekOverWeek(thisWeek, previous, full)
    }

    fun times(count: Int) = if (count == 1) "once" else "$count times"

    fun trendNote(app: String, w: WeekOverWeek): String {
        if (!w.hasFullPriorWeek || w.previous <= 0) return "You tried to open $app ${times(w.thisWeek)} this week."
        val delta = w.thisWeek - w.previous
        if (delta == 0) return "You tried to open $app ${times(w.thisWeek)} this week, the same as the week before."
        val pct = (abs(delta).toDouble() / w.previous * 100).roundToInt()
        val direction = if (delta < 0) "down" else "up"
        return "You tried to open $app ${times(w.thisWeek)} this week, $direction $pct% from ${w.previous} the week before."
    }

    fun peakWindowNote(app: String, hourly: List<Int>, locale: Locale = Locale.getDefault()): String? {
        val start = peakWindowStart(hourly) ?: return null
        return "You reach for $app most often between ${HourLabels.short(start, locale)} and ${HourLabels.short((start + 3) % 24, locale)}."
    }

    fun todayHeadline(app: String, count: Int) =
        if (count > 0) "You reached for $app ${times(count)} today." else "You haven't reached for $app today."

    fun dotPlotSummary(hourly: List<Int>, `when`: String = "today", locale: Locale = Locale.getDefault()): String {
        val total = hourly.sum()
        val peak = hourly.indices.maxByOrNull { hourly[it] }
        if (total <= 0 || peak == null || hourly[peak] <= 0) return "No reaches $`when`."
        return "Reached ${times(
            total
        )} $`when`, most between ${HourLabels.short(peak, locale)} and ${HourLabels.short((peak + 1) % 24, locale)}."
    }
}

/** Compact hour labels, "9 AM" style in English. */
object HourLabels {
    fun short(
        hour: Int,
        locale: Locale = Locale.getDefault()
    ): String = DateTimeFormatter.ofPattern("h a", locale).format(LocalTime.of(hour, 0))
}

/** Day naming for the home's day pages (iOS `DayPhrase`). */
object DayPhrase {
    private fun daysBack(day: LocalDate, today: LocalDate) = java.time.temporal.ChronoUnit.DAYS.between(day, today)

    private fun dayName(day: LocalDate, today: LocalDate, locale: Locale): String {
        val month = day.month.getDisplayName(TextStyle.FULL, locale)
        return if (day.year == today.year) "$month ${day.dayOfMonth}" else "$month ${day.dayOfMonth}, ${day.year}"
    }

    fun `when`(day: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when (daysBack(day, today)) {
        0L -> "today"
        1L -> "yesterday"
        else -> "on ${dayName(day, today, locale)}"
    }

    fun display(day: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when (daysBack(day, today)) {
        0L -> "Today."
        1L -> "Yesterday."
        else -> "${dayName(day, today, locale)}."
    }

    fun headline(count: Int, day: LocalDate, today: LocalDate): String {
        val isToday = day == today
        if (count <= 0) return if (isToday) "You haven't reached for your apps today" else "You didn't reach for your apps"
        val times = if (count == 1) "once" else "$count times"
        return if (isToday) "You reached for your apps $times today" else "You reached for your apps $times"
    }

    fun rowDetail(count: Int, isToday: Boolean) = if (isToday) "$count today" else "$count"

    fun greeting(hour: Int) = when (hour) {
        in 5..11 -> "Good morning."
        in 12..16 -> "Good afternoon."
        else -> "Good evening."
    }
}

/** The home's paging window: up to 14 days, never before the first reach (iOS `DayWindow`). */
object DayWindow {
    const val SPAN = 14

    fun days(earliest: LocalDate?, today: LocalDate): List<LocalDate> {
        if (earliest == null) return listOf(today)
        val floor = maxOf(earliest, today.minusDays((SPAN - 1).toLong()))
        val out = mutableListOf<LocalDate>()
        var day = minOf(floor, today)
        while (!day.isAfter(today)) {
            out += day
            day = day.plusDays(1)
        }
        return out
    }

    fun selection(current: LocalDate?, previousToday: LocalDate?, window: List<LocalDate>): LocalDate? {
        val today = window.lastOrNull() ?: return null
        if (current == null) return today
        if (current == previousToday) return today
        if (current !in window) return today
        return current
    }
}

/** Observation windows (iOS `TrackingPeriod`): a day counts as watched when any window overlaps it. */
object Observation {
    data class Window(val start: Instant, val end: Instant?)

    fun observed(day: LocalDate, windows: List<Window>, zone: ZoneId): Boolean {
        val dayStart = day.atStartOfDay(zone).toInstant()
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
        return windows.any { it.start.isBefore(dayEnd) && (it.end == null || it.end.isAfter(dayStart)) }
    }

    /** Start of the window still open now, i.e. since when this mirror has been watching without a gap. */
    fun watchingSince(windows: List<Window>): Instant? = windows.filter { it.end == null }.minOfOrNull { it.start }

    fun unobservedNote(blankDays: Int): String? = when {
        blankDays <= 0 -> null
        blankDays == 1 -> "One of these days is blank because the mirror was removed."
        else -> "$blankDays of these days are blank because the mirror was removed."
    }
}
