package com.fahad.photojournal.domain.model

import java.time.LocalDate

/**
 * رحلة: حاوية مستقلة لذكريات فترةٍ ما، منفصلة عن «العام».
 * المدى الزمني هو ما يجعل الانضمام تلقائياً: أي ذكرى داخل المدى تنتمي إليها
 * ما لم يختر المستخدم غير ذلك.
 */
data class Trip(
    val id: Long = 0L,
    val title: String,
    /** سطر إنجليزي يظهر في التصدير بخط مائل — «Morocco, 2025». */
    val subtitleEn: String? = null,
    /** نص تقديمي تكتبه بنفسك، يفتح به ملف التصدير. */
    val intro: String? = null,
    val coverPhotoPath: String? = null,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = LocalDate.now(),
    val archived: Boolean = false,
) {
    val days: Long get() = (endDate.toEpochDay() - startDate.toEpochDay() + 1).coerceAtLeast(1)

    fun contains(date: LocalDate): Boolean =
        !date.isBefore(startDate) && !date.isAfter(endDate)
}
