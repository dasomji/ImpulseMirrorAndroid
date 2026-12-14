package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerTest {
    @Test fun `search folds case and accents`() {
        assertTrue(AppSearch.matches("Café Reader", "cafe"))
        assertTrue(AppSearch.matches("YouTube", "TUBE"))
        assertTrue(AppSearch.matches("Anything", "  "))
        assertFalse(AppSearch.matches("Reddit", "insta"))
    }

    @Test fun `suggestions rank by list order`() {
        assertEquals(0, SuggestedApps.rank("com.instagram.android"))
        assertNull(SuggestedApps.rank("com.example.calculator"))
        assertEquals(SuggestedApps.packages.size, SuggestedApps.packages.toSet().size)
    }
}
