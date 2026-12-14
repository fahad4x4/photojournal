package com.fahad.photojournal.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.stats.CalendarDay
import com.fahad.photojournal.domain.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** بيانات التقويم: الشهر المعروض + الذكريات + اليوم المختار. */
data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val days: List<CalendarDay> = StatsCalculator.buildMonth(YearMonth.now(), emptyList()),
    val monthEntryCount: Int = 0,
    val selectedDate: LocalDate? = null,
    val selectedEntries: List<Entry> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel @Inject constructor(
    repository: EntryRepository,
    private val scope: com.fahad.photojournal.data.trips.TripScope,
) : ViewModel() {

    val tripId: kotlinx.coroutines.flow.StateFlow<Long?> = scope.tripId

    fun selectTrip(id: Long?) = scope.select(id)

    private val month = MutableStateFlow(YearMonth.now())
    private val selected = MutableStateFlow<LocalDate?>(null)

    val state: StateFlow<CalendarUiState> = combine(
        scope.tripId.flatMapLatest { id -> repository.observeInScope(id) },
        month,
        selected,
    ) { entries, currentMonth, selectedDate ->
        val days = StatsCalculator.buildMonth(currentMonth, entries)
        CalendarUiState(
            month = currentMonth,
            days = days,
            monthEntryCount = days.sumOf { it.entryCount },
            selectedDate = selectedDate,
            selectedEntries = selectedDate?.let { date -> entries.filter { it.date == date } }.orEmpty(),
            loading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { it.plusMonths(1) }

    fun goToToday() {
        month.value = YearMonth.now()
        selected.value = LocalDate.now()
    }

    fun selectDate(date: LocalDate?) {
        selected.value = if (selected.value == date) null else date
    }

    fun dismissSelection() {
        selected.value = null
    }
}
