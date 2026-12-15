package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportTest {
    private val pkg = "com.example.feed"
    private val start = at(2026, 12, 13, 12, 0)
    private val now = at(2026, 12, 14, 18, 0)

    private fun src(id: String, h: Int, words: String? = null, surface: String = Surface.AppOpen.raw, method: String? = null) =
        ReflectionsExport.Source(
            id,
            at(2026, 12, 14, h, 0),
            "Feed",
            pkg,
            surface,
            intercepted = true,
            reflection = words,
            inputMethod = method
        )

    private val payload = ReflectionsExport.build(
        reaches = listOf(
            src("a", 9),
            src("b", 10, "  bored  again ", method = "typed"),
            src("c", 11, "note", Surface.Manual.raw, "spoken")
        ),
        apps = listOf(ReflectionsExport.SourceApp("Feed", pkg, listOf(start to null))),
        zone = zone,
        now = now
    )

    @Test fun `rows are newest first and carry iOS vocabulary`() {
        assertEquals(listOf("c", "b", "a"), payload.reaches.map { it.id })
        val note = payload.reaches[0]
        assertFalse(note.counted)
        assertEquals("journal", note.event)
        assertEquals("self-started", note.trigger)
        val typed = payload.reaches[1]
        assertEquals("bored  again", typed.text)
        assertEquals(2, typed.wordCount)
        assertEquals("typed", typed.inputMethod)
        val skipped = payload.reaches[2]
        assertNull(skipped.text)
        assertEquals(ReflectionsExport.NO_WORDS, skipped.inputMethod)
        assertEquals("reached for app", skipped.trigger)
    }

    @Test fun `website reaches count and carry the iOS trigger name`() {
        val row = ReflectionsExport.build(listOf(src("w", 9, surface = Surface.Website.raw)), emptyList(), zone, now).reaches.single()
        assertTrue(row.counted)
        assertEquals("open", row.event)
        assertEquals("website", row.trigger)
    }

    @Test fun `day grid marks partial days and counts only reaches`() {
        assertEquals(2, payload.days.size)
        val (first, today) = payload.days
        assertEquals("2026-12-13", first.date)
        assertTrue(first.partial)
        assertEquals(0, first.reaches)
        assertEquals("2026-12-14", today.date)
        assertEquals(2, today.reaches)
        assertEquals(1, today.reflections)
        assertTrue(today.partial)
    }

    @Test fun `json keeps explicit nulls and the schema version`() {
        val json = ReflectionsExport.encode(payload)
        assertTrue(json.contains("\"schemaVersion\": 8"))
        assertTrue(json.contains("\"text\": null"))
        assertTrue(json.contains("\"to\": null"))
        assertTrue(json.contains("\"timeZone\": \"Europe/Berlin\""))
    }
}
