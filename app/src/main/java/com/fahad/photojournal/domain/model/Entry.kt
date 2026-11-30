package com.fahad.photojournal.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * ذكرى واحدة في المفكرة.
 * كل المسارات محلية داخل مساحة التطبيق الخاصة، والموقع اختياري تماماً.
 */
data class Entry(
    val id: Long = 0L,
    val title: String,
    val note: String? = null,
    val photoPaths: List<String> = emptyList(),
    val mood: Mood = Mood.CALM,
    val date: LocalDate = LocalDate.now(),
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    /** null = العام. */
    val tripId: Long? = null,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
    val hasPhotos: Boolean get() = photoPaths.isNotEmpty()
}
