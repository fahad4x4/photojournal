package com.fahad.photojournal.ui.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** تنسيق التواريخ بالعربية في مكان واحد. */
object Dates {
    private val arabic: Locale = Locale.forLanguageTag("ar")
    private val fullFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", arabic)
    private val shortFormatter = DateTimeFormatter.ofPattern("d MMM", arabic)
    private val dayYearFormatter = DateTimeFormatter.ofPattern("d MMMM", arabic)
    private val dayFormatter = DateTimeFormatter.ofPattern("d", arabic)

    fun full(date: LocalDate): String = date.format(fullFormatter)

    /** صيغة موجزة للبطاقات: اليوم / أمس / ٣ يناير */
    fun relative(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "اليوم"
        today.minusDays(1) -> "أمس"
        else -> if (date.year == today.year) date.format(shortFormatter) else date.format(fullFormatter)
    }

    fun dayAndMonth(date: LocalDate): String = date.format(dayYearFormatter)

    /** مدى الرحلة: «٣ – ١٢ مارس ٢٠٢٥» أو «٢٨ فبراير – ٤ مارس ٢٠٢٥». */
    fun range(start: LocalDate, end: LocalDate): String = when {
        start == end -> full(start)
        start.year == end.year && start.month == end.month ->
            "${start.format(dayFormatter)} – ${full(end)}"

        start.year == end.year ->
            "${start.format(shortFormatter)} – ${full(end)}"

        else -> "${full(start)} – ${full(end)}"
    }
}

/** أجزاء التاريخ وأسماء الشهور بالعربية — تُستخدم في المجلة المصدَّرة. */
private val monthFormatter = DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("ar"))
private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("ar"))
private val magazineDayFormatter = DateTimeFormatter.ofPattern("d", Locale.forLanguageTag("ar"))

fun Dates.monthName(date: LocalDate): String = date.format(monthFormatter)

fun Dates.dayNumber(date: LocalDate): String = date.format(magazineDayFormatter)

fun Dates.monthTitle(month: java.time.YearMonth): String = month.format(monthYearFormatter)

fun Dates.yearTitle(year: Int): String = "سنة $year"

fun Dates.monthTitleEn(month: java.time.YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

/** ساعة بصيغة اللغة العربية: ٩:٠٠ م — تُستخدم في الإعدادات والتذكير. */
object ClockFormat {
    private val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(Locale.forLanguageTag("ar"))

    fun short(hour: Int, minute: Int): String =
        java.time.LocalTime.of(hour, minute).format(formatter)
}
