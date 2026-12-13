package com.fahad.photojournal.domain.stats

import com.fahad.photojournal.domain.model.Entry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceStatsTest {

    private fun entry(place: String?) = Entry(
        title = "t",
        date = LocalDate.of(2026, 3, 1),
        locationName = place,
    )

    @Test
    fun `groups variants of the same place`() {
        val places = PlaceStats.aggregate(
            listOf(entry("جدة"), entry("جدة "), entry("جده")),
        )
        assertEquals(1, places.size)
        assertEquals(3, places.first().count)
    }

    @Test
    fun `keeps the most frequent spelling as label`() {
        val places = PlaceStats.aggregate(
            listOf(entry("الرياض"), entry("الرياض"), entry("الريّاض")),
        )
        assertEquals("الرياض", places.first().label)
    }

    @Test
    fun `ignores blank and null names`() {
        val places = PlaceStats.aggregate(listOf(entry(null), entry(""), entry("   ")))
        assertTrue(places.isEmpty())
    }

    @Test
    fun `sorts by count then label`() {
        val places = PlaceStats.aggregate(
            listOf(entry("ب"), entry("ب"), entry("أ"), entry("ج")),
        )
        assertEquals("ب", places.first().label)
        assertEquals(3, places.size)
        // المتساويان في العدّ يُرتَّبان أبجدياً
        assertEquals(listOf("أ", "ج"), places.drop(1).map { it.label })
    }

    @Test
    fun `take limits results without affecting counts`() {
        val places = PlaceStats.aggregate(
            listOf(entry("أ"), entry("ب"), entry("ج"), entry("د")),
            take = 2,
        )
        assertEquals(2, places.size)
    }
}
