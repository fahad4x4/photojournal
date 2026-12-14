package com.fahad.photojournal.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.stats.EntryStats
import com.fahad.photojournal.domain.stats.StatsCalculator
import com.fahad.photojournal.domain.time.todayFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel @Inject constructor(
    repository: EntryRepository,
    private val scope: com.fahad.photojournal.data.trips.TripScope,
) : ViewModel() {

    val tripId: kotlinx.coroutines.flow.StateFlow<Long?> = scope.tripId

    fun selectTrip(id: Long?) = scope.select(id)

    /** null تعني قيد التحميل. */
    val stats: StateFlow<EntryStats?> = combine(
        scope.tripId.flatMapLatest { id -> repository.observeInScope(id) },
        // السلاسل والنشاط تعتمد على «اليوم»، فتبدّل التاريخ مساءً يجب أن ينعكس فوراً
        todayFlow(),
    ) { entries, today: LocalDate -> StatsCalculator.compute(entries, today) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )
}
