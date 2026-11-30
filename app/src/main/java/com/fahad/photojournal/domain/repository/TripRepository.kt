package com.fahad.photojournal.domain.repository

import com.fahad.photojournal.domain.model.Trip
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** نطاق عدّ الذكريات: رحلة بعينها أو العام. */
data class ScopeStat(val tripId: Long?, val count: Int, val firstDay: Long, val lastDay: Long)

interface TripRepository {
    fun observeTrips(): Flow<List<Trip>>
    fun observeTrip(id: Long): Flow<Trip?>
    suspend fun getTrip(id: Long): Trip?
    suspend fun add(trip: Trip): Long
    suspend fun update(trip: Trip)
    /** حذف الرحلة يُفرغ ذكرياتها إلى العام، ولا يحذفها. */
    suspend fun delete(id: Long)

    /** عدّ الذكريات لكل نطاق — للرفّ. */
    fun observeScopeStats(): Flow<List<ScopeStat>>

    /** الرحلة الجارية اليوم (غير المؤرشفة) — للانضمام التلقائي. */
    suspend fun activeOn(date: LocalDate): Trip?
}
