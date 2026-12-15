package io.github.dasomji.impulsemirror.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The reflections export, byte-compatible in shape with iOS `ReflectionsExport` schemaVersion 8: the whole
 * reach log plus per-app observation periods and a per-day grid, so a file from either platform reads the
 * same way. Field order is alphabetical to match iOS's sorted keys; nulls are written explicitly.
 */
@OptIn(ExperimentalSerializationApi::class)
object ReflectionsExport {
    const val SCHEMA_VERSION = 8
    const val NO_WORDS = "none"
    const val UNKNOWN_INPUT = "unknown"

    /** One reach as the app stores it. */
    data class Source(
        val id: String,
        val at: Instant,
        val app: String,
        val appKey: String?,
        val surface: String,
        val intercepted: Boolean,
        val reflection: String?,
        val inputMethod: String?
    )

    data class SourceApp(val app: String, val appKey: String, val periods: List<Pair<Instant, Instant?>>)

    @Serializable
    data class Row(
        @EncodeDefault val app: String,
        @EncodeDefault val appKey: String?,
        @EncodeDefault val counted: Boolean,
        @EncodeDefault val event: String,
        @EncodeDefault val id: String,
        @EncodeDefault val inputMethod: String,
        @EncodeDefault val intercepted: Boolean,
        @EncodeDefault val text: String?,
        @EncodeDefault val timestamp: String,
        @EncodeDefault val trigger: String,
        @EncodeDefault val wordCount: Int
    )

    @Serializable
    data class Period(@EncodeDefault val from: String, @EncodeDefault val to: String?)

    @Serializable
    data class App(@EncodeDefault val app: String, @EncodeDefault val appKey: String?, @EncodeDefault val periods: List<Period>)

    @Serializable
    data class Day(
        @EncodeDefault val app: String,
        @EncodeDefault val appKey: String?,
        @EncodeDefault val date: String,
        @EncodeDefault val partial: Boolean,
        @EncodeDefault val reaches: Int,
        @EncodeDefault val reflections: Int
    )

    @Serializable
    data class Payload(
        @EncodeDefault val apps: List<App>,
        @EncodeDefault val days: List<Day>,
        @EncodeDefault val exportedAt: String,
        @EncodeDefault val reaches: List<Row>,
        @EncodeDefault val schemaVersion: Int,
        @EncodeDefault val timeZone: String
    )

    private val json = Json {
        prettyPrint = true
        explicitNulls = true
    }

    private fun iso(i: Instant) = DateTimeFormatter.ISO_INSTANT.format(i.truncatedTo(java.time.temporal.ChronoUnit.SECONDS))

    fun triggerName(surface: String): String = when (Surface.from(surface)) {
        Surface.AppOpen -> "reached for app"
        Surface.Website -> "website"
        Surface.Manual -> "self-started"
        null -> surface.ifEmpty { "unknown" }
    }

    fun build(reaches: List<Source>, apps: List<SourceApp>, zone: ZoneId, now: Instant): Payload {
        val rows = reaches.sortedByDescending { it.at }.map { r ->
            val words = r.reflection?.trim().orEmpty()
            Row(
                app = r.app,
                appKey = r.appKey,
                counted = r.surface !in Surface.uncounted,
                event = Surface.from(r.surface)?.eventClass ?: "open",
                id = r.id,
                inputMethod = if (words.isEmpty()) NO_WORDS else r.inputMethod ?: UNKNOWN_INPUT,
                intercepted = r.intercepted,
                text = words.ifEmpty { null },
                timestamp = iso(r.at),
                trigger = triggerName(r.surface),
                wordCount = if (words.isEmpty()) 0 else words.split(Regex("\\s+")).size
            )
        }
        val appBlocks = apps.filter { it.periods.isNotEmpty() }.sortedBy { it.app }.map { a ->
            App(a.app, a.appKey, a.periods.sortedBy { it.first }.map { (from, to) -> Period(iso(from), to?.let(::iso)) })
        }
        return Payload(
            apps = appBlocks,
            days = dayGrid(reaches, apps, zone, now),
            exportedAt = iso(now),
            reaches = rows,
            schemaVersion = SCHEMA_VERSION,
            timeZone = zone.id
        )
    }

    fun encode(payload: Payload): String = json.encodeToString(Payload.serializer(), payload)

    private fun dayGrid(reaches: List<Source>, apps: List<SourceApp>, zone: ZoneId, now: Instant): List<Day> {
        val counted = reaches.filter { it.surface !in Surface.uncounted }
        val byKey = counted.groupBy { (it.appKey ?: it.app) to it.at.atZone(zone).toLocalDate() }
        return apps.filter { it.periods.isNotEmpty() }.flatMap { app ->
            coverage(app.periods, zone, now).map { (day, covered) ->
                val hits = byKey[app.appKey to day].orEmpty()
                val whole = Duration.between(day.atStartOfDay(zone), day.plusDays(1).atStartOfDay(zone))
                Day(
                    app = app.app,
                    appKey = app.appKey,
                    date = day.toString(),
                    partial = covered < whole.minusMillis(500),
                    reaches = hits.size,
                    reflections = hits.count { !it.reflection.isNullOrBlank() }
                )
            }
        }.sortedWith(compareBy({ it.date }, { it.app }))
    }

    /** Observed time per local day, across all of an app's tracking periods. */
    private fun coverage(periods: List<Pair<Instant, Instant?>>, zone: ZoneId, now: Instant): List<Pair<LocalDate, Duration>> {
        val out = sortedMapOf<LocalDate, Duration>()
        for ((from, to) in periods) {
            val close = minOf(to ?: now, now)
            if (close.isBefore(from)) continue
            var day = from.atZone(zone).toLocalDate()
            val last = close.atZone(zone).toLocalDate()
            while (!day.isAfter(last)) {
                val start = maxOf(from, day.atStartOfDay(zone).toInstant())
                val end = minOf(close, day.plusDays(1).atStartOfDay(zone).toInstant())
                out[day] = (out[day] ?: Duration.ZERO) + Duration.between(start, end).coerceAtLeast(Duration.ZERO)
                day = day.plusDays(1)
            }
        }
        return out.toList()
    }

    private fun Duration.coerceAtLeast(min: Duration) = if (this < min) min else this
}
