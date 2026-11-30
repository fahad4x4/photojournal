package com.fahad.photojournal.domain.stats

import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Mood
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** يوم في التقويم: هل سُجّلت فيه ذكرى، وكم، وصورة غلافه. */
data class CalendarDay(
    val date: LocalDate,
    val entryCount: Int,
    val coverPath: String?,
    val mood: Mood?,
    val inCurrentMonth: Boolean = true,
) {
    val hasEntry: Boolean get() = entryCount > 0
}

/** أرقام شاشة الإحصائيات. */
data class EntryStats(
    val totalEntries: Int = 0,
    val recordedDays: Int = 0,
    val totalPhotos: Int = 0,
    val distinctPlaces: Int = 0,
    val longestStreak: Int = 0,
    val currentStreak: Int = 0,
    val moodCounts: List<Pair<Mood, Int>> = emptyList(),
    val topPlaces: List<Pair<String, Int>> = emptyList(),
    /** عدد الذكريات لكل يوم في آخر ١٢ أسبوعاً (الأحد = 0). */
    val activity: List<Int> = emptyList(),
) {
    val isEmpty: Boolean get() = totalEntries == 0
}

/**
 * كل الحسابات هنا خالصة (بلا أندرويد ولا قاعدة بيانات) لتكون قابلة للاختبار وحدها،
 * وتُعاد حسابها من قائمة الذكريات نفسها التي تُعرض في الشاشات.
 */
object StatsCalculator {

    fun compute(entries: List<Entry>, today: LocalDate = LocalDate.now()): EntryStats {
        if (entries.isEmpty()) return EntryStats()

        val daysWithEntries = entries.map { it.date }.distinct().sorted()
        val counts = entries.groupingBy { it.date }.eachCount()

        val moods = entries.groupingBy { it.mood }.eachCount()
            .toList()
            .sortedByDescending { it.second }

        val places = entries
            .mapNotNull { it.locationName?.trim()?.takeIf(String::isNotBlank) }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }
            .take(3)

        return EntryStats(
            totalEntries = entries.size,
            recordedDays = daysWithEntries.size,
            totalPhotos = entries.sumOf { it.photoPaths.size },
            distinctPlaces = placesAll(entries),
            longestStreak = longestStreak(daysWithEntries),
            currentStreak = currentStreak(daysWithEntries, today),
            moodCounts = moods,
            topPlaces = places,
            activity = activityGrid(counts, today),
        )
    }

    /** عدد الأماكن المختلفة فعلياً (لا نكتفي بالثلاثة المعروضة). */
    private fun placesAll(entries: List<Entry>): Int = entries
        .mapNotNull { it.locationName?.trim()?.takeIf(String::isNotBlank) }
        .distinct()
        .size

    /** أطول سلسلة أيام متتالية. */
    fun longestStreak(sortedDays: List<LocalDate>): Int {
        if (sortedDays.isEmpty()) return 0
        var best = 1
        var run = 1
        for (index in 1 until sortedDays.size) {
            run = if (ChronoUnit.DAYS.between(sortedDays[index - 1], sortedDays[index]) == 1L) {
                run + 1
            } else {
                1
            }
            if (run > best) best = run
        }
        return best
    }

    /**
     * السلسلة الحالية: تحسب من اليوم أو أمس (حتى لا تنكسر السلسلة قبل نهاية اليوم)،
     * وتتوقف عند أول يوم ناقص.
     */
    fun currentStreak(sortedDays: List<LocalDate>, today: LocalDate): Int {
        if (sortedDays.isEmpty()) return 0
        val set = sortedDays.toHashSet()
        var cursor = when {
            set.contains(today) -> today
            set.contains(today.minusDays(1)) -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (set.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** شبكة نشاط ١٢ أسبوعاً: ٨٤ خانة، آخر خانة = اليوم. */
    fun activityGrid(counts: Map<LocalDate, Int>, today: LocalDate): List<Int> {
        val end = today
        val start = end.minusDays(ACTIVITY_DAYS - 1L)
        return (0L until ACTIVITY_DAYS).map { offset ->
            counts[start.plusDays(offset)] ?: 0
        }
    }

    /** يبني أيام الشهر مع الأيام الفارغة لتعبئة الشبكة. */
    fun buildMonth(
        month: YearMonth,
        entries: List<Entry>,
        today: LocalDate = LocalDate.now(),
    ): List<CalendarDay> {
        val byDay = entries.groupBy { it.date }
        val firstOfMonth = month.atDay(1)
        // الشبكة تبدأ بالأحد: الأحد=0 … السبت=6
        val leading = firstOfMonth.dayOfWeek.value % 7
        val totalDays = month.lengthOfMonth()
        val cells = ((leading + totalDays + 6) / 7) * 7

        return (0 until cells).map { index ->
            val dayNumber = index - leading + 1
            if (dayNumber in 1..totalDays) {
                val date = month.atDay(dayNumber)
                val dayEntries = byDay[date].orEmpty()
                CalendarDay(
                    date = date,
                    entryCount = dayEntries.size,
                    coverPath = dayEntries.firstOrNull()?.photoPaths?.firstOrNull(),
                    mood = dayEntries.firstOrNull()?.mood,
                    inCurrentMonth = true,
                )
            } else {
                // خانات فارغة قبل/بعد الشهر (تبقى محجوزة للحفاظ على الشبكة)
                CalendarDay(
                    date = if (dayNumber < 1) month.minusMonths(1).atEndOfMonth().plusDays(dayNumber.toLong())
                    else month.plusMonths(1).atDay(dayNumber - totalDays),
                    entryCount = 0,
                    coverPath = null,
                    mood = null,
                    inCurrentMonth = false,
                )
            }
        }
    }

    private const val ACTIVITY_DAYS = 84L
}
