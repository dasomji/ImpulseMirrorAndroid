package io.github.dasomji.impulsemirror.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** "Until I unpause" is stored as this far-future instant (iOS `.distantFuture`). */
val UntilUnpaused: Instant = Instant.parse("4000-01-01T00:00:00Z")

enum class PausePreset(val label: String) {
    OneHour("1 hour"),
    EightHours("8 hours"),
    UntilTomorrow("Until tomorrow"),
    UntilUnpaused("Until I unpause")
    ;

    fun endDate(now: Instant, zone: ZoneId): Instant = when (this) {
        OneHour -> now.plus(Duration.ofHours(1))
        EightHours -> now.plus(Duration.ofHours(8))
        UntilTomorrow -> {
            val local = now.atZone(zone)
            val eightToday = local.toLocalDate().atTime(LocalTime.of(8, 0)).atZone(zone)
            (if (eightToday.isAfter(local)) eightToday else eightToday.plusDays(1)).toInstant()
        }
        UntilUnpaused -> io.github.dasomji.impulsemirror.domain.UntilUnpaused
    }
}

object PausePhrase {
    fun stillCountedNote(app: String? = null): String = if (app == null) {
        "While paused, apps open without prompting for reflection. Your mirror still counts them."
    } else {
        "While paused, $app opens without prompting for reflection. Your mirror still counts it."
    }

    const val GLOBAL_SHEET_TITLE = "Pause All Reflections"

    const val PAUSED_ROW_DETAIL = "Paused"

    fun sheetTitle(app: String?): String = if (app == null) GLOBAL_SHEET_TITLE else "Pause $app Reflections"

    fun describe(until: Instant, now: Instant, zone: ZoneId, locale: Locale = Locale.getDefault()): String {
        if (!until.isBefore(UntilUnpaused)) return "until you unpause"
        val end: ZonedDateTime = until.atZone(zone)
        val today = now.atZone(zone).toLocalDate()
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(end)
        return when (end.toLocalDate()) {
            today -> "until $time"
            today.plusDays(1) -> "until tomorrow at $time"
            else -> "until " + DateTimeFormatter.ofPattern("MMM d, ", locale).format(end) + time
        }
    }
}
