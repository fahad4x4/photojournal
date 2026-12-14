package com.fahad.photojournal.ui.trips

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.media.PhotoStore
import com.fahad.photojournal.data.trips.TripScope
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** بطاقة في رفّ الرحلات: الرحلة + عدد ذكرياتها. */
data class TripCard(
    val trip: Trip,
    val count: Int,
)

@HiltViewModel
class TripsViewModel @Inject constructor(
    private val repository: TripRepository,
    private val entryRepository: EntryRepository,
    private val photoStore: PhotoStore,
    private val scope: TripScope,
) : ViewModel() {

    /** الرفّ: الرحلات غير المؤرشفة أولاً، وكل واحدة بعدد ذكرياتها. */
    val cards: StateFlow<List<TripCard>> = combine(
        repository.observeTrips(),
        repository.observeScopeStats(),
    ) { trips, stats ->
        val counts = stats.associate { it.tripId to it.count }
        trips.map { TripCard(it, counts[it.id] ?: 0) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** عدد ذكريات العام — بطاقة دائمة في مقدمة الرفّ. */
    val generalCount: StateFlow<Int> = repository.observeScopeStats()
        .let { stats ->
            combine(stats, scope.tripId) { list, _ -> list.firstOrNull { it.tripId == null }?.count ?: 0 }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun create(
        title: String,
        subtitleEn: String?,
        intro: String?,
        coverPhotoPath: String?,
        start: LocalDate,
        end: LocalDate,
        thenSelect: Boolean = true,
        onCreated: ((Long) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val id = repository.add(
                Trip(
                    title = title.trim(),
                    subtitleEn = subtitleEn?.trim()?.takeIf { it.isNotBlank() },
                    intro = intro?.trim()?.takeIf { it.isNotBlank() },
                    coverPhotoPath = coverPhotoPath,
                    startDate = minOf(start, end),
                    endDate = maxOf(start, end),
                ),
            )
            if (thenSelect) scope.select(id)
            onCreated?.invoke(id)
        }
    }

    fun update(trip: Trip) = viewModelScope.launch {
        val previousCover = repository.getTrip(trip.id)?.coverPhotoPath
        repository.update(trip)
        // الغطاء القديم يُمسح نهائياً إن اسْتُبدِل ولم يبقَ مستخدماً في ذكرى
        if (previousCover != null && previousCover != trip.coverPhotoPath) {
            deleteCoverIfUnused(previousCover)
        }
    }

    fun archive(trip: Trip, archived: Boolean = true) = viewModelScope.launch {
        repository.update(trip.copy(archived = archived))
    }

    fun delete(trip: Trip) = viewModelScope.launch {
        repository.delete(trip.id)
        // الحذف نهائي: الملف لا يبقى يتيماً على الجهاز
        trip.coverPhotoPath?.let { deleteCoverIfUnused(it) }
        scope.dropIfSelected(trip.id)
    }

    /** الصورة المشتركة مع ذكرى أخرى لا تُمحى، وإلا كسرنا تلك الذكرى. */
    private suspend fun deleteCoverIfUnused(path: String) {
        if (!entryRepository.isPhotoPathUsedElsewhere(path, excludeId = -1L)) {
            photoStore.delete(path)
        }
    }

    /** يحوّل صورة الغلاف المختارة إلى ملف داخل التطبيق. */
    fun pickCover(uri: Uri, onPicked: (String) -> Unit) = viewModelScope.launch {
        photoStore.importFromUri(uri)?.let(onPicked)
    }

    fun selectTrip(id: Long?) = scope.select(id)
}
