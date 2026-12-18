package io.github.dasomji.impulsemirror.domain

import java.text.Collator
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MirrorSortTest {
    private data class Row(val name: String, val today: Int, val total: Int)

    private val rows = listOf(Row("youtube.com", 1, 9), Row("Instagram", 4, 4), Row("Ärzte", 1, 2), Row("bluesky", 1, 9))

    private fun MirrorSort.names() =
        sort(rows, { it.name }, { it.today }, { it.total }, Collator.getInstance(Locale.GERMAN)).map { it.name }

    @Test
    fun mostOpenedIsTheDefault() {
        assertEquals(MirrorSort.Opens, MirrorSort.from(null))
        assertEquals(MirrorSort.Name, MirrorSort.from("name"))
    }

    @Test
    fun mostOpenedRanksTheDayThenTheFortnightThenTheName() {
        assertEquals(listOf("Instagram", "bluesky", "youtube.com", "Ärzte"), MirrorSort.Opens.names())
    }

    @Test
    fun byNameIgnoresCaseAndAccents() {
        assertEquals(listOf("Ärzte", "bluesky", "Instagram", "youtube.com"), MirrorSort.Name.names())
    }
}
