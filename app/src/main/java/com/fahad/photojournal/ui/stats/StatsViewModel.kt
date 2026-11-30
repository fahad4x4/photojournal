package com.fahad.photojournal.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.stats.EntryStats
import com.fahad.photojournal.domain.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsViewModel @Inject constructor(
    repository: EntryRepository,
    private val scope: com.fahad.photojournal.data.trips.TripScope,
) : ViewModel() {

    val tripId: kotlinx.coroutines.flow.StateFlow<Long?> = scope.tripId

    fun selectTrip(id: Long?) = scope.select(id)

    /** null تعني قيد التحميل. */
    val stats: StateFlow<EntryStats?> = scope.tripId
        .flatMapLatest { id -> repository.observeInScope(id) }
        .map { entries -> StatsCalculator.compute(entries) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )
}
