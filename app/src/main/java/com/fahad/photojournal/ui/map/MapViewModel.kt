package com.fahad.photojournal.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.trips.TripScope
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * ذكريات النطاق الحالي التي لها موقع — null تعني قيد التحميل.
 * داخل رحلة: بترتيب زمني تصاعدي كي يُرسم المسار بالتتابع الصحيح.
 */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModel @Inject constructor(
    repository: EntryRepository,
    tripRepository: TripRepository,
    private val scope: TripScope,
) : ViewModel() {

    val entries: StateFlow<List<Entry>?> = scope.tripId
        .flatMapLatest { id -> repository.observeLocated(id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val trips: StateFlow<List<Trip>> = tripRepository.observeTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentTrip: StateFlow<Trip?> = combine(trips, scope.tripId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tripId: StateFlow<Long?> = scope.tripId

    fun selectTrip(id: Long?) = scope.select(id)
}
