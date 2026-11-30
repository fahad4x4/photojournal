package com.fahad.photojournal.data.export

import com.fahad.photojournal.domain.model.Trip
import java.time.LocalDate
import java.time.YearMonth

/** ما يحتويه ملف المجلة. */
sealed interface ExportScope {
    val id: String

    data class TripScope(val tripId: Long?) : ExportScope {
        override val id: String get() = "trip-${tripId ?: "general"}"
    }

    data class MonthScope(val year: Int, val month: Int) : ExportScope {
        override val id: String get() = "month-$year-$month"
        val yearMonth: YearMonth get() = YearMonth.of(year, month)
    }

    data class YearScope(val year: Int) : ExportScope {
        override val id: String get() = "year-$year"
    }

    companion object {
        fun month(month: YearMonth): ExportScope = MonthScope(month.year, month.monthValue)
        fun trip(trip: Trip?): ExportScope = TripScope(trip?.id)
    }
}

/** خيارات المحتوى التي يراها المستخدم قبل التصدير. */
data class ExportOptions(
    val includeMap: Boolean = true,
    val includeStats: Boolean = true,
    val includeNotes: Boolean = true,
    val citiesOnly: Boolean = true,
)

/** نطاق التاريخ المطلوب من قاعدة البيانات. */
fun ExportScope.dateRange(): Pair<LocalDate, LocalDate> = when (this) {
    is ExportScope.MonthScope -> yearMonth.atDay(1) to yearMonth.atEndOfMonth()
    is ExportScope.YearScope -> LocalDate.of(year, 1, 1) to LocalDate.of(year, 12, 31)
    is ExportScope.TripScope -> LocalDate.of(1900, 1, 1) to LocalDate.of(2200, 1, 1)
}
