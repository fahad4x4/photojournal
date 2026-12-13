package com.fahad.photojournal.domain.stats

import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Mood
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsCalculatorTest {

    private val today = LocalDate.of(2026, 3, 15)

    private fun entry(
        day: LocalDate,
        mood: Mood = Mood.CALM,
        place: String? = null,
        photos: List<String> = emptyList(),
    ) = Entry(
        id = 0L,
        title = "t",
        mood = mood,
        date = day,
        photoPaths = photos,
        locationName = place,
    )

    @Test
    fun `empty list gives empty stats`() {
        val stats = StatsCalculator.compute(emptyList(), today)
        assertTrue(stats.isEmpty)
        assertEquals(0, stats.longestStreak)
        assertEquals(0, stats.currentStreak)
    }

    @Test
    fun `longest streak counts consecutive days only`() {
        val days = listOf(1, 2, 3, 5, 6).map { LocalDate.of(2026, 3, it) }
        assertEquals(3, StatsCalculator.longestStreak(days))
    }

    @Test
    fun `longest streak is one for a single day`() {
        assertEquals(1, StatsCalculator.longestStreak(listOf(today)))
    }

    @Test
    fun `longest streak survives duplicate source days`() {
        val days = listOf(1, 1, 2).map { LocalDate.of(2026, 3, it) }.distinct()
        assertEquals(2, StatsCalculator.longestStreak(days))
    }

    @Test
    fun `current streak counts back from today`() {
        val days = listOf(1, 2, 3, 4).map { LocalDate.of(2026, 3, it) }
        // اليوم = ٤ مارس؟ لا: today = ١٥ مارس، فآخر يوم في القائمة ليس اليوم
        assertEquals(0, StatsCalculator.currentStreak(days, today))
    }

    @Test
    fun `current streak ends today`() {
        val days = listOf(13, 14, 15).map { LocalDate.of(2026, 3, it) }
        assertEquals(3, StatsCalculator.currentStreak(days, today))
    }

    @Test
    fun `current streak does not break before the day ends`() {
        // آخر ذكرى أمس: السلسلة ما زالت قائمة حتى نهاية اليوم
        val days = listOf(13, 14).map { LocalDate.of(2026, 3, it) }
        assertEquals(2, StatsCalculator.currentStreak(days, today))
    }

    @Test
    fun `current streak is zero when the last gap is two days`() {
        val days = listOf(12, 13).map { LocalDate.of(2026, 3, it) }
        assertEquals(0, StatsCalculator.currentStreak(days, today))
    }

    @Test
    fun `mood distribution is sorted descending`() {
        val entries = listOf(
            entry(today, Mood.HAPPY),
            entry(today, Mood.HAPPY),
            entry(today, Mood.SAD),
        )
        val stats = StatsCalculator.compute(entries, today)
        assertEquals(Mood.HAPPY to 2, stats.moodCounts.first())
        assertEquals(3, stats.totalEntries)
    }

    @Test
    fun `places are normalized and counted once`() {
        val entries = listOf(
            entry(today, place = "الرياض"),
            entry(today, place = "الرياض "),
            entry(today, place = "الرّياض"),
            entry(today, place = "جدة"),
        )
        val stats = StatsCalculator.compute(entries, today)
        assertEquals(2, stats.distinctPlaces)
        assertEquals("الرياض" to 3, stats.topPlaces.first())
    }

    @Test
    fun `top places caps at three`() {
        val entries = listOf("أ", "ب", "ج", "د").map { entry(today, place = it) }
        assertEquals(3, StatsCalculator.compute(entries, today).topPlaces.size)
    }

    @Test
    fun `photos and recorded days are summed`() {
        val entries = listOf(
            entry(today, photos = listOf("a", "b")),
            entry(today.minusDays(1), photos = listOf("c")),
        )
        val stats = StatsCalculator.compute(entries, today)
        assertEquals(3, stats.totalPhotos)
        assertEquals(2, stats.recordedDays)
    }

    @Test
    fun `activity grid always has 84 cells and ends today`() {
        val grid = StatsCalculator.activityGrid(mapOf(today to 2), today)
        assertEquals(84, grid.size)
        assertEquals(2, grid.last())
        assertEquals(0, grid.first())
    }

    @Test
    fun `month grid starts on sunday and fills full weeks`() {
        val days = StatsCalculator.buildMonth(YearMonth.of(2026, 3), emptyList(), today)
        assertEquals(0, days.size % 7)
        // ١ مارس ٢٠٢٦ يوم أحد → أول خانة في الشهر
        assertEquals(LocalDate.of(2026, 3, 1), days.first().date)
        assertEquals(LocalDate.of(2026, 3, 1), days.first().date)
    }

    @Test
    fun `out of month cells are marked and blank`() {
        val days = StatsCalculator.buildMonth(YearMonth.of(2026, 3), emptyList(), today)
        val outside = days.filterNot { it.inCurrentMonth }
        outside.forEach {
            assertEquals(0, it.entryCount)
            assertNull(it.coverPath)
        }
    }

    @Test
    fun `month grid shows cover and mood of first entry`() {
        val entries = listOf(
            entry(LocalDate.of(2026, 3, 7), Mood.HAPPY, photos = listOf("p.jpg")),
            entry(LocalDate.of(2026, 3, 7), Mood.SAD),
        )
        val days = StatsCalculator.buildMonth(YearMonth.of(2026, 3), entries, today)
        val seventh = days.first { it.date == LocalDate.of(2026, 3, 7) }
        assertEquals(2, seventh.entryCount)
        assertEquals("p.jpg", seventh.coverPath)
        assertEquals(Mood.HAPPY, seventh.mood)
    }
}
