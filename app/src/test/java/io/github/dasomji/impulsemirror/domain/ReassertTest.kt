package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReassertTest {
    private val shown = ReassertGuard.Shown("com.example.feed", targetId = 1, reachId = 7, atMillis = 1_000)

    @Test fun `guarded app jumping over an unanswered reflection brings it back`() {
        val g = ReassertGuard().apply { shown(shown) }
        assertEquals(shown, g.reassert("com.example.feed", 2_000))
    }

    @Test fun `other apps, answered reflections and late arrivals are left alone`() {
        val g = ReassertGuard().apply { shown(shown) }
        assertNull(g.reassert("com.example.other", 2_000))
        assertNull(g.reassert("com.example.feed", 1_000 + ReassertGuard.WINDOW_MILLIS))
        assertNull(g.reassert("com.example.feed", 500))
        g.resolved(reachId = 8)
        assertEquals(shown, g.reassert("com.example.feed", 2_000))
        g.resolved(reachId = 7)
        assertNull(g.reassert("com.example.feed", 2_000))
    }
}
