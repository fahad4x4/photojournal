package com.fahad.photojournal.ui.editor

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.location.LocationService
import com.fahad.photojournal.data.location.PlaceSuggestion
import com.fahad.photojournal.data.media.PhotoStore
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Mood
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUiState(
    val isEditing: Boolean = false,
    val title: String = "",
    val note: String = "",
    val photos: List<String> = emptyList(),
    val mood: Mood = Mood.CALM,
    val date: LocalDate = LocalDate.now(),
    val createdAt: Instant? = null,
    // الموقع اختياري بالكامل
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationName: String? = null,
    val locating: Boolean = false,
    val locationError: Boolean = false,
    val permissionDenied: Boolean = false,
    val placeQuery: String = "",
    val placeResults: List<PlaceSuggestion> = emptyList(),
    val searchingPlaces: Boolean = false,
    // الانتماء: null = العام، و auto = لم يختر المستخدم بعد
    val tripId: Long? = null,
    val trips: List<Trip> = emptyList(),
    val tripTitle: String? = null,
    val tripAuto: Boolean = false,
    // الحفظ
    val importing: Boolean = false,
    val saving: Boolean = false,
    val needContent: Boolean = false,
    val photoError: Boolean = false,
    val saveError: Boolean = false,
    val saved: Boolean = false,
    val notFound: Boolean = false,
) {
    val canAddMorePhotos: Boolean get() = photos.size < MAX_PHOTOS
    val hasLocation: Boolean get() = latitude != null && longitude != null
}

const val MAX_PHOTOS = 6

/**
 * حالة المحرّر (إضافة/تعديل): الصور، النص، المزاج، التاريخ، والموقع.
 * الموقع لا يُحفظ تلقائياً — يبقى في المسودة حتى يضغط المستخدم "حفظ".
 */
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: EntryRepository,
    private val tripRepository: TripRepository,
    private val photoStore: PhotoStore,
    private val locationService: LocationService,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val entryId: Long = savedStateHandle.get<Long>("entryId") ?: 0L

    private val _state = MutableStateFlow(EditorUiState(isEditing = entryId > 0L))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var placeSearchJob: Job? = null

    /** المستخدم لم يختر يدوياً؟ إذن التاريخ هو ما يُحدّد الرحلة. */
    private var tripChosenManually = false

    init {
        // الرحلات متاحة دائماً لاختيار يدوي، وتُقرأ مرة واحدة لكل جلسة تحرير
        viewModelScope.launch {
            tripRepository.observeTrips().collect { trips ->
                if (_state.value.trips != trips) {
                    val current = _state.value
                    val title = trips.firstOrNull { it.id == current.tripId }?.title
                    _state.update { it.copy(trips = trips, tripTitle = title) }
                }
            }
        }

        // الافتراضي للذكرى الجديدة: الرحلة الجارية اليوم، وإلا العام
        if (entryId == 0L) {
            viewModelScope.launch {
                val active = tripRepository.activeOn(_state.value.date)
                if (active != null && !tripChosenManually) {
                    _state.update {
                        it.copy(tripId = active.id, tripTitle = active.title, tripAuto = true)
                    }
                }
            }
        }

        if (entryId > 0L) {
            viewModelScope.launch {
                val entry = repository.getEntry(entryId)
                if (entry == null) {
                    _state.update { it.copy(notFound = true) }
                } else {
                    _state.update {
                        it.copy(
                            title = entry.title,
                            note = entry.note.orEmpty(),
                            photos = entry.photoPaths,
                            mood = entry.mood,
                            date = entry.date,
                            createdAt = entry.createdAt,
                            tripId = entry.tripId,
                            latitude = entry.latitude,
                            longitude = entry.longitude,
                            locationName = entry.locationName,
                        )
                    }
                }
            }
        }

        // نتيجة اختيار الموقع من الخريطة تصل عبر SavedStateHandle ثم تُستهلك مرة واحدة
        viewModelScope.launch {
            savedStateHandle.getStateFlow<Double?>(KEY_PICKED_LAT, null)
                .filterNotNull()
                .collect { latitude ->
                    val longitude = savedStateHandle.get<Double>(KEY_PICKED_LNG)
                    val name = savedStateHandle.get<String>(KEY_PICKED_NAME)
                    if (longitude != null) {
                        _state.update {
                            it.copy(
                                latitude = latitude,
                                longitude = longitude,
                                locationName = name,
                                locationError = false,
                                permissionDenied = false,
                            )
                        }
                    }
                    savedStateHandle.remove<Double>(KEY_PICKED_LAT)
                    savedStateHandle.remove<Double>(KEY_PICKED_LNG)
                    savedStateHandle.remove<String>(KEY_PICKED_NAME)
                }
        }
    }

    // ---------- النصوص والمزاج ----------

    fun onTitleChange(value: String) = _state.update {
        it.copy(title = value, needContent = false, saveError = false)
    }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value) }

    fun onMoodChange(mood: Mood) = _state.update { it.copy(mood = mood) }

    /**
     * تغيير التاريخ يعيد تقييم الرحلة ما دام الاختيار تلقائياً:
     * ذكرى ٢٠ مارس تنتمي لرحلة مارس، وأخرى في ٥ مايو تنتمي للعام.
     */
    fun onDateChange(date: LocalDate) {
        _state.update { it.copy(date = date) }
        if (tripChosenManually) return
        viewModelScope.launch {
            val active = tripRepository.activeOn(date)
            _state.update {
                it.copy(tripId = active?.id, tripTitle = active?.title, tripAuto = active != null)
            }
        }
    }

    /** اختيار يدوي صريح: العام أو رحلة بعينها. */
    fun onTripChange(tripId: Long?) {
        tripChosenManually = true
        val title = _state.value.trips.firstOrNull { it.id == tripId }?.title
        _state.update { it.copy(tripId = tripId, tripTitle = title, tripAuto = false) }
    }

    /** بعد إنشاء رحلة من داخل المحرّر: ننضم إليها فوراً. */
    fun onTripCreated(tripId: Long) {
        tripChosenManually = true
        viewModelScope.launch {
            val trip = tripRepository.getTrip(tripId)
            _state.update { it.copy(tripId = tripId, tripTitle = trip?.title, tripAuto = true) }
        }
    }

    // ---------- الصور ----------

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(importing = true, photoError = false) }
            val imported = uris.mapNotNull { photoStore.importFromUri(it) }
            _state.update { current ->
                current.copy(
                    photos = (current.photos + imported).take(MAX_PHOTOS),
                    importing = false,
                    photoError = imported.isEmpty(),
                )
            }
        }
    }

    fun newCaptureFile(): File = photoStore.newCaptureFile()

    fun addCapturedPhoto(file: File) {
        viewModelScope.launch {
            _state.update { it.copy(importing = true, photoError = false) }
            val path = photoStore.importCapturedFile(file)
            _state.update { current ->
                current.copy(
                    photos = path?.let { (current.photos + it).take(MAX_PHOTOS) } ?: current.photos,
                    importing = false,
                    photoError = path == null,
                )
            }
        }
    }

    fun discardCapture(file: File) {
        viewModelScope.launch { photoStore.delete(file.path) }
    }

    fun removePhoto(path: String) {
        _state.update { it.copy(photos = it.photos - path) }
        viewModelScope.launch { photoStore.delete(path) }
    }

    // ---------- الموقع ----------

    /** يُستدعى فقط بعد التأكد من الإذن في الواجهة. */
    fun fetchCurrentLocation() {
        viewModelScope.launch {
            _state.update { it.copy(locating = true, locationError = false, permissionDenied = false) }
            locationService.currentLocation()
                .onSuccess { point ->
                    _state.update {
                        it.copy(
                            locating = false,
                            latitude = point.latitude,
                            longitude = point.longitude,
                            locationName = point.name,
                        )
                    }
                }
                .onFailure {
                    _state.update { it.copy(locating = false, locationError = true) }
                }
        }
    }

    fun onLocationPermissionDenied() =
        _state.update { it.copy(permissionDenied = true, locating = false) }

    fun setLocation(latitude: Double, longitude: Double, name: String?) = _state.update {
        it.copy(
            latitude = latitude,
            longitude = longitude,
            locationName = name,
            locationError = false,
            permissionDenied = false,
        )
    }

    fun clearLocation() = _state.update {
        it.copy(latitude = null, longitude = null, locationName = null, locationError = false)
    }

    fun onPlaceQueryChange(query: String) {
        _state.update { it.copy(placeQuery = query) }
        placeSearchJob?.cancel()
        if (query.isBlank()) {
            _state.update { it.copy(placeResults = emptyList(), searchingPlaces = false) }
            return
        }
        placeSearchJob = viewModelScope.launch {
            delay(350) // لا نُغرق خدمة الأسماء مع كل حرف
            _state.update { it.copy(searchingPlaces = true) }
            val results = locationService.searchByName(query)
            _state.update { it.copy(searchingPlaces = false, placeResults = results) }
        }
    }

    // ---------- الحفظ ----------

    fun save() {
        val current = _state.value
        if (current.saving) return
        if (current.title.isBlank() && current.photos.isEmpty()) {
            _state.update { it.copy(needContent = true) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, saveError = false, needContent = false) }
            val now = Instant.now()
            val entry = Entry(
                id = if (entryId > 0L) entryId else 0L,
                title = current.title.trim().ifBlank { "بدون عنوان" },
                note = current.note.trim().ifBlank { null },
                photoPaths = current.photos,
                mood = current.mood,
                date = current.date,
                createdAt = current.createdAt ?: now,
                updatedAt = now,
                tripId = current.tripId,
                locationName = current.locationName,
                latitude = current.latitude,
                longitude = current.longitude,
            )
            runCatching {
                if (entryId > 0L) repository.update(entry) else repository.add(entry)
            }.onSuccess {
                _state.update { it.copy(saving = false, saved = true) }
            }.onFailure {
                _state.update { it.copy(saving = false, saveError = true) }
            }
        }
    }

    companion object {
        const val KEY_PICKED_LAT = "picked_lat"
        const val KEY_PICKED_LNG = "picked_lng"
        const val KEY_PICKED_NAME = "picked_name"
    }
}
