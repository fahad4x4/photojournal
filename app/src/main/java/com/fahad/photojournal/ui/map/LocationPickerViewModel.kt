package com.fahad.photojournal.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.location.GeoPoint
import com.fahad.photojournal.data.location.LocationService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** يبحث عن اسم المكان المختار من الخريطة قبل إعادته للمحرّر. */
@HiltViewModel
class LocationPickerViewModel @Inject constructor(
    private val locationService: LocationService,
) : ViewModel() {

    private val _picked = MutableStateFlow<GeoPoint?>(null)
    val picked: StateFlow<GeoPoint?> = _picked.asStateFlow()

    private val _resolving = MutableStateFlow(false)
    val resolving: StateFlow<Boolean> = _resolving.asStateFlow()

    fun confirm(latitude: Double, longitude: Double) {
        if (_resolving.value) return
        viewModelScope.launch {
            _resolving.value = true
            val name = locationService.describe(latitude, longitude)
            _resolving.value = false
            _picked.value = GeoPoint(latitude, longitude, name)
        }
    }
}
