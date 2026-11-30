package com.fahad.photojournal.domain.model

import java.time.LocalDate

/** نطاقات التاريخ الجاهزة في شاشة التصفية. */
enum class DatePreset { ALL, WEEK, MONTH, THIS_MONTH, CUSTOM }

/**
 * معايير البحث والتصفية. كلها اختيارية، وتُدمج معاً بعلامة "و".
 * القيم المشتقة (from/to) تُحسب هنا حتى تبقى الواجهة بسيطة.
 */
data class EntryFilter(
    val query: String = "",
    val mood: Mood? = null,
    val preset: DatePreset = DatePreset.ALL,
    val customFrom: LocalDate = LocalDate.now().minusMonths(1),
    val customTo: LocalDate = LocalDate.now(),
    val place: String = "",
) {
    val from: LocalDate?
        get() = when (preset) {
            DatePreset.ALL -> null
            DatePreset.WEEK -> LocalDate.now().minusDays(6)
            DatePreset.MONTH -> LocalDate.now().minusDays(29)
            DatePreset.THIS_MONTH -> LocalDate.now().withDayOfMonth(1)
            DatePreset.CUSTOM -> customFrom
        }

    /** لا حدّ أعلى إلا في المدى المحدّد، حتى لا تختفي ذكريات المستقبل. */
    val to: LocalDate?
        get() = if (preset == DatePreset.CUSTOM) customTo else null

    val isActive: Boolean
        get() = mood != null || preset != DatePreset.ALL || place.isNotBlank()

    val activeCount: Int
        get() = (if (mood != null) 1 else 0) +
            (if (preset != DatePreset.ALL) 1 else 0) +
            (if (place.isNotBlank()) 1 else 0)
}
