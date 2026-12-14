package com.fahad.photojournal.data.repository

import com.fahad.photojournal.data.local.EntryDao
import com.fahad.photojournal.data.local.EntryEntity
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.EntryFilter
import com.fahad.photojournal.domain.repository.EntryRepository
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** تطبيق المستودع فوق Room، مع تحويل بين صفّ الجدول ونموذج النطاق. */
class EntryRepositoryImpl @Inject constructor(
    private val dao: EntryDao,
) : EntryRepository {

    override fun observeEntries(): Flow<List<Entry>> =
        dao.observeAll().map { rows -> rows.map(EntryEntity::toDomain) }

    override suspend fun getAllOnce(): List<Entry> =
        dao.getAll().map(EntryEntity::toDomain)

    override fun observeInScope(tripId: Long?): Flow<List<Entry>> =
        dao.observeInScope(tripId).map { rows -> rows.map(EntryEntity::toDomain) }

    override fun observeFiltered(filter: EntryFilter, tripId: Long?): Flow<List<Entry>> =
        dao.observeFiltered(
            query = filter.query.trim().escapeLike(),
            mood = filter.mood?.name,
            fromDay = filter.from?.toEpochDay(),
            toDay = filter.to?.toEpochDay(),
            place = filter.place.trim().escapeLike(),
            tripId = tripId,
        ).map { rows -> rows.map(EntryEntity::toDomain) }

    override fun observeLocated(tripId: Long?): Flow<List<Entry>> =
        dao.observeLocated(tripId).map { rows -> rows.map(EntryEntity::toDomain) }

    override suspend fun getScopeAscending(tripId: Long?): List<Entry> =
        dao.observeScopeAscending(tripId).first().map(EntryEntity::toDomain)

    override suspend fun getRange(from: java.time.LocalDate, to: java.time.LocalDate): List<Entry> =
        dao.getRange(from.toEpochDay(), to.toEpochDay()).map(EntryEntity::toDomain)

    override fun observeEntry(id: Long): Flow<Entry?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun getEntry(id: Long): Entry? = dao.getById(id)?.toDomain()

    override suspend fun add(entry: Entry): Long =
        dao.insert(entry.toEntity(id = 0L, updatedAt = Instant.now()))

    override suspend fun update(entry: Entry) =
        dao.update(entry.toEntity(id = entry.id, updatedAt = Instant.now()))

    override suspend fun isPhotoPathUsedElsewhere(path: String, excludeId: Long): Boolean =
        dao.isPhotoPathUsedElsewhere(path, excludeId)

    override suspend fun delete(id: Long) = dao.deleteById(id)
}

/** يهرّب محارف LIKE الخاصة، حتى يبقى '%' و'_' نصاً يبحث عنه المستخدم لا نمطاً. */
private fun String.escapeLike(): String =
    replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

private fun EntryEntity.toDomain(): Entry = Entry(
    id = id,
    title = title,
    note = note,
    photoPaths = photoPaths,
    mood = mood,
    date = LocalDate.ofEpochDay(epochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    tripId = tripId,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
)

private fun Entry.toEntity(id: Long, updatedAt: Instant): EntryEntity = EntryEntity(
    id = id,
    title = title,
    note = note,
    photoPaths = photoPaths,
    mood = mood,
    epochDay = date.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    tripId = tripId,
    locationName = locationName,
    latitude = latitude,
    longitude = longitude,
)
