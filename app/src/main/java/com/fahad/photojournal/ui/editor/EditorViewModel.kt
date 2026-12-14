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
import com.fahad.photojournal.domain.photo.PhotoLifecycle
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
    /** الصور المُزالة من الشريط تُحذف عند الحفظ فقط، فلا تُفقد ملفات ذكرى قائمة إن أُلغي التعديل. */
    val removedPhotos: List<String> = emptyList(),
    /** هل تغيّر أي حقل بعد التحميل؟ — لأجل تأكيد الخروج بلا حفظ. */
    val dirty: Boolean = false,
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

    /**
     * معرّف الذكرى حالةً لا ثابتاً: بعد حفظ ذكرى جديدة نصبح في وضع «تعديل» فوراً،
     * فلا يُعاد إنشاء صف ثانٍ ولا تُعاد كتابة المسودة أثناء التحرير (كان عيباً حرجاً).
     */
    private val _entryId = MutableStateFlow(savedStateHandle.get<Long>("entryId") ?: 0L)

    /**
     * النطاق المفتوح وقت الضغط على «إضافة»: ذكرى تُكتب داخل رحلة تنتمي إليها.
     * سالب أو غائب = لم يُحدَّد نطاق، فنعود للانضمام التلقائي بحسب التاريخ.
     */
    private val scopeTripId = savedStateHandle.get<Long>("tripId")?.takeIf { it > 0L }

    private val _state = MutableStateFlow(EditorUiState(isEditing = _entryId.value > 0L))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    /** الصور الأصلية عند فتح ذكرى موجودة — منها نعرف ما صار يتيماً بعد الحفظ. */
    private var originalPhotos: List<String> = emptyList()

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

        // الافتراضي للذكرى الجديدة: النطاق المفتوح، وإلا الرحلة الجارية اليوم، وإلا العام
        if (_entryId.value == 0L) {
            if (scopeTripId != null) {
                tripChosenManually = true
                _state.update { it.copy(tripId = scopeTripId, tripAuto = false) }
            } else {
                viewModelScope.launch {
                    val active = tripRepository.activeOn(_state.value.date)
                    if (active != null && !tripChosenManually) {
                        _state.update {
                            it.copy(tripId = active.id, tripTitle = active.title, tripAuto = true)
                        }
                    }
                }
            }
        }

        if (_entryId.value > 0L) {
            viewModelScope.launch {
                val entry = repository.getEntry(_entryId.value)
                if (entry != null) {
                    originalPhotos = entry.photoPaths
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
                            dirty = false,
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
                                dirty = true,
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
        it.copy(title = value, needContent = false, saveError = false, dirty = true)
    }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value, dirty = true) }

    fun onMoodChange(mood: Mood) = _state.update { it.copy(mood = mood, dirty = true) }

    /**
     * تغيير التاريخ يعيد تقييم الرحلة ما دام الاختيار تلقائياً:
     * ذكرى ٢٠ مارس تنتمي لرحلة مارس، وأخرى في ٥ مايو تنتمي للعام.
     */
    fun onDateChange(date: LocalDate) {
        _state.update { it.copy(date = date, dirty = true) }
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
        _state.update { it.copy(tripId = tripId, tripTitle = title, tripAuto = false, dirty = true) }
    }

    /** بعد إنشاء رحلة من داخل المحرّر: ننضم إليها فوراً. */
    fun onTripCreated(tripId: Long) {
        tripChosenManually = true
        viewModelScope.launch {
            val trip = tripRepository.getTrip(tripId)
            _state.update { it.copy(tripId = tripId, tripTitle = trip?.title, tripAuto = true, dirty = true) }
        }
    }

    // ---------- الصور ----------

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (_state.value.canAddMorePhotos.not()) return
        viewModelScope.launch {
            _state.update { it.copy(importing = true, photoError = false) }
            val room = MAX_PHOTOS - _state.value.photos.size
            val accepted = uris.take(room)
            val imported = accepted.mapNotNull { photoStore.importFromUri(it) }
            _state.update { current ->
                current.copy(
                    photos = (current.photos + imported).take(MAX_PHOTOS),
                    importing = false,
                    photoError = imported.isEmpty(),
                    dirty = current.dirty || imported.isNotEmpty(),
                )
            }
            // لا نستورد ما يتجاوز الحد أصلاً، فلا تُترك ملفات يتيمة
        }
    }

    fun newCaptureFile(): File = photoStore.newCaptureFile()

    fun addCapturedPhoto(file: File) {
        if (_state.value.canAddMorePhotos.not()) {
            viewModelScope.launch { photoStore.delete(file.path) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(importing = true, photoError = false) }
            val path = photoStore.importCapturedFile(file)
            _state.update { current ->
                current.copy(
                    photos = path?.let { (current.photos + it).take(MAX_PHOTOS) } ?: current.photos,
                    importing = false,
                    photoError = path == null,
                    dirty = current.dirty || path != null,
                )
            }
        }
    }

    fun discardCapture(file: File) {
        viewModelScope.launch { photoStore.delete(file.path) }
    }

    fun removePhoto(path: String) {
        _state.update { current ->
            val isNew = path !in originalPhotos
            current.copy(
                photos = current.photos - path,
                // صورة أُضيفت في هذه الجلسة فقط: تُحذف الآن. وصورة الذكرى الأصلية تُحذف عند الحفظ.
                removedPhotos = if (isNew) current.removedPhotos else current.removedPhotos + path,
                dirty = true,
            )
        }
        if (path !in originalPhotos) viewModelScope.launch { photoStore.delete(path) }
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
                            dirty = true,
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
            dirty = true,
        )
    }

    fun clearLocation() = _state.update {
        it.copy(latitude = null, longitude = null, locationName = null, locationError = false, dirty = true)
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
                id = _entryId.value,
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
                if (_entryId.value > 0L) {
                    repository.update(entry)
                    _entryId.value
                } else {
                    val newId = repository.add(entry)
                    // من هذه اللحظة نحن في وضع التعديل: أي حفظ لاحق يحدّث الصف نفسه
                    _entryId.value = newId
                    savedStateHandle["entryId"] = newId
                    newId
                }
            }.onSuccess {
                originalPhotos = current.photos
                // لا نُصفّر removedPhotos هنا: deleteRemovedPhotos يقرأها بعد إغلاق الشاشة،
                // وكان التصفير المبكر يترك صور الذكرى المحذوفة على القرص بلا صف يشير إليها.
                _state.update {
                    it.copy(saving = false, saved = true, isEditing = true, dirty = false)
                }
            }.onFailure {
                _state.update { it.copy(saving = false, saveError = true) }
            }
        }
    }

    /** يُستدعى بعد أن يغلق الشاشة — يحذف الصور التي أزالها المستخدم ثم حفظ. */
    fun deleteRemovedPhotos() {
        val current = _state.value
        val orphans = PhotoLifecycle.orphansAfterSave(current.removedPhotos, current.photos)
        if (orphans.isEmpty()) return
        _state.update { it.copy(removedPhotos = emptyList()) }
        viewModelScope.launch { photoStore.deleteAll(orphans) }
    }

    /**
     * مغادرة بلا حفظ: تُحذف صور هذه الجلسة وحدها (المضافة بعد الفتح)،
     * ولا تُمسّ صور الذكرى الأصلية أبداً — كانت تُحذف فور الإزالة من الشريط.
     */
    fun discardSessionPhotos() {
        // صور هذه الجلسة فقط. أما removedPhotos فهي صور الذكرى الأصلية وقد أُزيلت من الشريط
        // بلا حفظ، فالصف ما زال يشير إليها في القاعدة — حذفها هنا كان يُفسد الذكرى المحفوظة.
        val toDelete = PhotoLifecycle.orphansAfterDiscard(_state.value.photos, originalPhotos)
        if (toDelete.isEmpty()) return
        _state.update { it.copy(removedPhotos = emptyList()) }
        viewModelScope.launch { photoStore.deleteAll(toDelete) }
    }

    companion object {
        const val KEY_PICKED_LAT = "picked_lat"
        const val KEY_PICKED_LNG = "picked_lng"
        const val KEY_PICKED_NAME = "picked_name"
    }
}
