package io.github.dasomji.impulsemirror

import org.junit.Assert.assertEquals
import org.junit.Test

class AppInfoTest {
    @Test
    fun nameMatchesUpstreamProduct() {
        assertEquals("Impulse Mirror", AppInfo.NAME)
    }
}
