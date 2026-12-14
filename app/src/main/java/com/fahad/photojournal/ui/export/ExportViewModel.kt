package com.fahad.photojournal.ui.export

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.export.ExportOptions
import com.fahad.photojournal.data.export.ExportRunner
import com.fahad.photojournal.data.export.ExportScope
import com.fahad.photojournal.data.export.dateRange
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** النطاقات المعروضة في ورقة التصدير. */
enum class ScopeKind { TRIP, MONTH, YEAR }

data class ExportUiState(
    val kind: ScopeKind = ScopeKind.TRIP,
    val trips: List<Trip> = emptyList(),
    val tripId: Long? = null,
    val month: YearMonth = YearMonth.now(),
    val year: Int = LocalDate.now().year,
    val options: ExportOptions = ExportOptions(),
    val entries: List<Entry> = emptyList(),
    val loading: Boolean = true,
) {
    val trip: Trip? get() = trips.firstOrNull { it.id == tripId }
    val photoCount: Int get() = entries.sumOf { it.photoPaths.size }
    val canExport: Boolean get() = entries.isNotEmpty()

    fun scope(): ExportScope = when (kind) {
        ScopeKind.TRIP -> ExportScope.TripScope(tripId)
        ScopeKind.MONTH -> ExportScope.month(month)
        ScopeKind.YEAR -> ExportScope.YearScope(year)
    }
}

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val repository: EntryRepository,
    tripRepository: TripRepository,
    private val runner: ExportRunner,
) : ViewModel() {

    private val _state = MutableStateFlow(ExportUiState())
    val state: StateFlow<ExportUiState> = _state.asStateFlow()

    val running = runner.running
    val result = runner.result

    init {
        viewModelScope.launch {
            tripRepository.observeTrips().collect { trips ->
                _state.update { current ->
                    // النطاق المختار قد يزول (حذف رحلة، أو استعادة نسخة تُعيد المعرّفات)،
                    // فنبقى معلّقين بمعرّف ميت وتظهر الورقة فارغة. نصحّح الانتماء هنا.
                    val stillThere = trips.any { it.id == current.tripId }
                    current.copy(
                        trips = trips,
                        tripId = if (stillThere) {
                            current.tripId
                        } else {
                            trips.firstOrNull { !it.archived }?.id ?: trips.firstOrNull()?.id
                        },
                    )
                }
                reload()
            }
        }
    }

    fun setKind(kind: ScopeKind) {
        _state.update { it.copy(kind = kind) }
        reload()
    }

    fun setTrip(id: Long?) {
        _state.update { it.copy(tripId = id) }
        reload()
    }

    fun previousMonth() {
        _state.update { it.copy(month = it.month.minusMonths(1)) }
        reload()
    }

    fun nextMonth() {
        _state.update { it.copy(month = it.month.plusMonths(1)) }
        reload()
    }

    fun previousYear() {
        _state.update { it.copy(year = it.year - 1) }
        reload()
    }

    fun nextYear() {
        _state.update { it.copy(year = it.year + 1) }
        reload()
    }

    fun setOptions(options: ExportOptions) = _state.update { it.copy(options = options) }

    fun toggleMap() = setOptions(_state.value.options.copy(includeMap = !_state.value.options.includeMap))

    fun toggleStats() = setOptions(_state.value.options.copy(includeStats = !_state.value.options.includeStats))

    fun toggleNotes() = setOptions(_state.value.options.copy(includeNotes = !_state.value.options.includeNotes))

    fun toggleCitiesOnly() = setOptions(_state.value.options.copy(citiesOnly = !_state.value.options.citiesOnly))

    private fun reload() {
        val current = _state.value
        viewModelScope.launch {
            val entries = when (current.kind) {
                ScopeKind.TRIP -> repository.getAllOnce().filter { it.tripId == current.tripId }
                    .sortedWith(compareBy({ it.date }, { it.createdAt }))
                else -> {
                    val (from, to) = current.scope().dateRange()
                    repository.getRange(from, to)
                }
            }
            _state.update { it.copy(entries = entries, loading = false) }
        }
    }

    fun start(target: Uri) {
        val current = _state.value
        runner.export(
            target = target,
            entries = current.entries,
            exportScope = current.scope(),
            trip = current.trip,
            options = current.options,
        )
    }

    fun consume() = runner.consume()

    /** اسم الملف المقترح لمنتقي الملفات. */
    fun suggestedName(): String = when (val scope = _state.value.scope()) {
        // عنوان الرحلة نص حر: ما فيه من / أو : أو * يُفسد اسم الملف عند الحفظ
        is ExportScope.TripScope -> "photojournal-${safeFileName(_state.value.trip?.title)}.html"
        is ExportScope.MonthScope -> "photojournal-${scope.year}-${"%02d".format(scope.month)}.html"
        is ExportScope.YearScope -> "photojournal-${scope.year}.html"
    }

    private fun safeFileName(title: String?): String =
        title.orEmpty()
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")
            .replace(Regex("\\s+"), "-")
            .trim('-')
            .take(40)
            .ifBlank { "general" }
}
