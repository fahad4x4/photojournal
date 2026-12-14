package com.fahad.photojournal.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.trips.TripScope
import com.fahad.photojournal.domain.model.DatePreset
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.EntryFilter
import com.fahad.photojournal.domain.model.Mood
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * حالة الرئيسية: النطاق (رحلة أو العام) + معايير التصفية + النتائج.
 * null تعني "قيد التحميل"، والقائمة الفارغة تعني "لا نتائج".
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: EntryRepository,
    tripRepository: TripRepository,
    private val scope: TripScope,
) : ViewModel() {

    private val _filter = MutableStateFlow(EntryFilter())
    val filter: StateFlow<EntryFilter> = _filter.asStateFlow()

    /** النطاق المعروض: null = العام. */
    val tripId: StateFlow<Long?> = scope.tripId

    val trips: StateFlow<List<Trip>> = tripRepository.observeTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** الرحلة المعروضة الآن (إن كنا داخل رحلة). */
    val currentTrip: StateFlow<Trip?> = combine(trips, tripId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<Entry>?> = run {
        // النص يُؤجَّل ٢٠٠ مللي ثانية، أما المزاج/التاريخ/المكان والنطاق فتستجيب فوراً
        val queryDebounced = _filter
            .map { it.query }
            .debounce { query -> if (query.isBlank()) 0L else DEBOUNCE_QUERY_MS }
            .distinctUntilChanged()
        combine(queryDebounced, _filter, tripId) { query, filter, id ->
            // نص البحث المؤجَّل هو المصدر، وليس نص الحقل مباشرةً — وإلا أُعيد الاشتراك مع كل حرف
            filter.copy(query = query) to id
        }
            // نتيجة البحث تُعلَّق أثناء الكتابة حتى لا تختفي البطاقات كلَّ حرف (وميض)
            .flatMapLatest { (current, id) -> repository.observeFiltered(current, id) }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private companion object {
        const val DEBOUNCE_QUERY_MS = 200L
    }

    fun onQueryChange(value: String) = _filter.update { it.copy(query = value) }

    fun onMoodChange(mood: Mood?) = _filter.update { it.copy(mood = mood) }

    fun onPresetChange(preset: DatePreset) = _filter.update { it.copy(preset = preset) }

    fun onCustomFromChange(date: LocalDate) = _filter.update { it.copy(customFrom = date) }

    fun onCustomToChange(date: LocalDate) = _filter.update { it.copy(customTo = date) }

    fun onPlaceChange(place: String) = _filter.update { it.copy(place = place) }

    /** يمسح التصفية ويحتفظ بنص البحث. */
    fun clearFilters() = _filter.update { EntryFilter(query = it.query) }

    fun clearAll() {
        _filter.value = EntryFilter()
    }

    fun selectTrip(id: Long?) {
        scope.select(id)
        _filter.value = EntryFilter()
    }
}
