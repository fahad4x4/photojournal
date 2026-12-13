package com.fahad.photojournal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** عدد ذكريات كل نطاق (رحلة أو العام) — يُستخدم في بطاقات الرفّ. */
data class ScopeCount(
    val tripId: Long?,
    val count: Int,
    val firstDay: Long,
    val lastDay: Long,
)

@Dao
interface TripDao {

    @Query("SELECT * FROM trips ORDER BY archived ASC, startDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun getById(id: Long): TripEntity?

    /** قراءة واحدة غير مُراقَبة — للانضمام التلقائي في المحرّر. */
    @Query("SELECT * FROM trips ORDER BY archived ASC, startDay DESC, createdAt DESC")
    suspend fun getAll(): List<TripEntity>

    @Query("SELECT * FROM trips WHERE id = :id")
    fun observeById(id: Long): Flow<TripEntity?>

    @Insert
    suspend fun insert(entity: TripEntity): Long

    @Update
    suspend fun update(entity: TripEntity)

    /** حذف الرحلة لا يحذف ذكرياتها: تعود إلى العام أولاً. */
    @Query("UPDATE entries SET tripId = NULL WHERE tripId = :id")
    suspend fun releaseEntries(id: Long)

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        SELECT tripId AS tripId, COUNT(*) AS count,
               MIN(epochDay) AS firstDay, MAX(epochDay) AS lastDay
        FROM entries
        GROUP BY tripId
        """
    )
    fun observeCounts(): Flow<List<ScopeCount>>
}
