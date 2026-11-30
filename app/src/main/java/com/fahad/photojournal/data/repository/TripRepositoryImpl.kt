package com.fahad.photojournal.data.repository

import com.fahad.photojournal.data.local.TripDao
import com.fahad.photojournal.data.local.TripEntity
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.domain.repository.ScopeStat
import com.fahad.photojournal.domain.repository.TripRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TripRepositoryImpl @Inject constructor(
    private val dao: TripDao,
) : TripRepository {

    override fun observeTrips(): Flow<List<Trip>> =
        dao.observeAll().map { rows -> rows.map(TripEntity::toDomain) }

    override fun observeTrip(id: Long): Flow<Trip?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun getTrip(id: Long): Trip? = dao.getById(id)?.toDomain()

    override suspend fun add(trip: Trip): Long =
        dao.insert(trip.toEntity(createdAt = System.currentTimeMillis()))

    override suspend fun update(trip: Trip) {
        // نحافظ على تاريخ الإنشاء الأصلي حتى لا يتغيّر ترتيب الرفّ بعد التعديل
        val createdAt = dao.getById(trip.id)?.createdAt ?: System.currentTimeMillis()
        dao.update(trip.toEntity(createdAt = createdAt))
    }

    override suspend fun delete(id: Long) {
        // الذكريات تعود إلى العام قبل حذف الحاوية
        dao.releaseEntries(id)
        dao.deleteById(id)
    }

    override fun observeScopeStats(): Flow<List<ScopeStat>> =
        dao.observeCounts().map { rows ->
            rows.map { ScopeStat(it.tripId, it.count, it.firstDay, it.lastDay) }
        }

    override suspend fun activeOn(date: LocalDate): Trip? =
        dao.observeAll()
            .first()
            .map(TripEntity::toDomain)
            .filter { it.contains(date) }
            // لو تداخلت رحلتان، الأقصر مدىً هي المُرادة
            .minByOrNull { it.days }
}

private fun TripEntity.toDomain(): Trip = Trip(
    id = id,
    title = title,
    subtitleEn = subtitleEn,
    intro = intro,
    coverPhotoPath = coverPhotoPath,
    startDate = LocalDate.ofEpochDay(startDay),
    endDate = LocalDate.ofEpochDay(endDay),
    archived = archived,
)

private fun Trip.toEntity(createdAt: Long): TripEntity = TripEntity(
    id = id,
    title = title,
    subtitleEn = subtitleEn,
    intro = intro,
    coverPhotoPath = coverPhotoPath,
    startDay = startDate.toEpochDay(),
    endDay = endDate.toEpochDay(),
    archived = archived,
    createdAt = createdAt,
)
