package com.fahad.photojournal.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.media.PhotoStore
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.repository.EntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data class Ready(val entry: Entry) : DetailUiState
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: EntryRepository,
    private val photoStore: PhotoStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val entryId: Long = savedStateHandle.get<Long>("entryId") ?: 0L

    val state: StateFlow<DetailUiState> = repository.observeEntry(entryId)
        .map { entry -> if (entry == null) DetailUiState.NotFound else DetailUiState.Ready(entry) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetailUiState.Loading,
        )

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    /**
     * حذف الذكرى: الملفات أولاً ثم الصف، حتى لا تبقى صور يتيمة —
     * لكن لا نحذف صورة تشترك فيها ذكرى أخرى (قد يحدث بعد استعادة نسخة احتياطية).
     */
    fun deleteEntry() {
        viewModelScope.launch {
            val entry = repository.getEntry(entryId)
            if (entry != null) {
                // لا نحذف صورة قد تكون مشتركة مع ذكرى أخرى (مثلاً بعد استعادة نسخة)
                val orphans = entry.photoPaths.filterNot { path ->
                    repository.isPhotoPathUsedElsewhere(path, excludeId = entryId)
                }
                photoStore.deleteAll(orphans)
                repository.delete(entryId)
            }
            _deleted.value = true
        }
    }
}
