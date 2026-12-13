package com.fahad.photojournal.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryFilterTest {

    @Test
    fun `all preset has no bounds`() {
        val filter = EntryFilter(preset = DatePreset.ALL)
        assertNull(filter.from)
        assertNull(filter.to)
        assertFalse(filter.isActive)
    }

    @Test
    fun `week preset starts six days ago`() {
        val filter = EntryFilter(preset = DatePreset.WEEK)
        assertEquals(LocalDate.now().minusDays(6), filter.from)
        assertNull(filter.to)
    }

    @Test
    fun `this month starts on the first`() {
        val filter = EntryFilter(preset = DatePreset.THIS_MONTH)
        assertEquals(LocalDate.now().withDayOfMonth(1), filter.from)
    }

    @Test
    fun `custom range uses both ends`() {
        val from = LocalDate.of(2026, 1, 1)
        val to = LocalDate.of(2026, 1, 31)
        val filter = EntryFilter(preset = DatePreset.CUSTOM, customFrom = from, customTo = to)
        assertEquals(from, filter.from)
        assertEquals(to, filter.to)
    }

    @Test
    fun `future entries are never cut off by presets`() {
        val filter = EntryFilter(preset = DatePreset.MONTH)
        assertNull(filter.to)
    }

    @Test
    fun `active flags count mood date and place`() {
        assertFalse(EntryFilter().isActive)
        assertEquals(0, EntryFilter().activeCount)
        assertTrue(EntryFilter(mood = Mood.HAPPY).isActive)
        assertEquals(1, EntryFilter(mood = Mood.HAPPY).activeCount)
        assertEquals(
            3,
            EntryFilter(
                mood = Mood.HAPPY,
                preset = DatePreset.WEEK,
                place = "جدة",
            ).activeCount,
        )
    }

    @Test
    fun `blank place is not active`() {
        assertFalse(EntryFilter(place = "   ").isActive)
    }
}
