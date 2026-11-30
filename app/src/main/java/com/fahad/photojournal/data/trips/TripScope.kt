package com.fahad.photojournal.data.trips

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * النطاق الحالي للتطبيق: رحلة بعينها أو «العام» (null).
 * كائن واحد يقرأه كل الشاشات، فتبديل النطاق من المفكرة يُغيّر
 * التقويم والخريطة والإحصاء معه — بلا تنقّل ولا حوارات.
 */
@Singleton
class TripScope @Inject constructor() {

    private val _tripId = MutableStateFlow<Long?>(null)
    val tripId: StateFlow<Long?> = _tripId.asStateFlow()

    fun select(id: Long?) {
        _tripId.value = id
    }

    fun toGeneral() {
        _tripId.value = null
    }

    /** إن حُذفت الرحلة المعروضة نعود إلى العام بدل عرض شاشة فارغة. */
    fun dropIfSelected(id: Long) {
        if (_tripId.value == id) _tripId.value = null
    }
}
