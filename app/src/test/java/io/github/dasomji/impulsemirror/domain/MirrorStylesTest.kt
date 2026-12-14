package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MirrorStylesTest {
    @Test
    fun noMirrorsHasNoSummary() {
        assertNull(MirrorStyles.summary(emptyList()))
    }

    @Test
    fun oneStyleEverywhereNamesIt() {
        assertEquals("Silent for every mirror", MirrorStyles.summary(listOf(MirrorStyle.Count, MirrorStyle.Count)))
    }

    @Test
    fun mixedStylesCountEachInDisplayOrder() {
        val styles = listOf(MirrorStyle.Count, MirrorStyle.Screen, MirrorStyle.Screen)
        assertEquals("2 Standard, 1 Silent", MirrorStyles.summary(styles))
    }
}
