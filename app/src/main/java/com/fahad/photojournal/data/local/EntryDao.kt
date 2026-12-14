package com.fahad.photojournal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query("SELECT * FROM entries ORDER BY epochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<EntryEntity>>

    /**
     * ذكريات نطاق واحد: `tripId IS :tripId` تعني «العام» عند null،
     * وتعمل بمعامل واحد بلا فرعين في الكود.
     */
    @Query("SELECT * FROM entries WHERE tripId IS :tripId ORDER BY epochDay DESC, createdAt DESC")
    fun observeInScope(tripId: Long?): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE id = :id")
    fun observeById(id: Long): Flow<EntryEntity?>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getById(id: Long): EntryEntity?

    /**
     * بحث وتصفية في استعلام واحد: نص حر + مزاج + مدى تاريخ + مكان.
     * كل معيار اختياري، فيمكن تمرير null للتجاهله.
     * ESCAPE ضروري: بلا تهرّب '%' يجعل كلمة البحث مطابقة لكل الصفوف.
     */
    @Query(
        """
        SELECT * FROM entries
        WHERE (:query = ''
               OR title LIKE '%' || :query || '%' ESCAPE '\'
               OR IFNULL(note, '') LIKE '%' || :query || '%' ESCAPE '\'
               OR IFNULL(locationName, '') LIKE '%' || :query || '%' ESCAPE '\')
          AND (:mood IS NULL OR mood = :mood)
          AND (:fromDay IS NULL OR epochDay >= :fromDay)
          AND (:toDay IS NULL OR epochDay <= :toDay)
          AND (:place = '' OR IFNULL(locationName, '') LIKE '%' || :place || '%' ESCAPE '\')
          AND (tripId IS :tripId)
        ORDER BY epochDay DESC, createdAt DESC
        """
    )
    fun observeFiltered(
        query: String,
        mood: String?,
        fromDay: Long?,
        toDay: Long?,
        place: String,
        tripId: Long?,
    ): Flow<List<EntryEntity>>

    /** الذكريات التي لها موقع — تُستخدم في الخريطة. */
    @Query(
        """
        SELECT * FROM entries
        WHERE latitude IS NOT NULL AND longitude IS NOT NULL AND (tripId IS :tripId)
        ORDER BY epochDay ASC, createdAt ASC
        """
    )
    fun observeLocated(tripId: Long?): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE epochDay BETWEEN :from AND :to ORDER BY epochDay ASC, createdAt ASC")
    suspend fun getRange(from: Long, to: Long): List<EntryEntity>

    /** المرتبة زمنياً تصاعدياً — لمسار الخريطة والتصدير. */
    @Query("SELECT * FROM entries WHERE tripId IS :tripId ORDER BY epochDay ASC, createdAt ASC")
    fun observeScopeAscending(tripId: Long?): Flow<List<EntryEntity>>

    /** كل الصفوف مرة واحدة — للنسخ الاحتياطي فقط. */
    @Query("SELECT * FROM entries ORDER BY epochDay DESC, createdAt DESC")
    suspend fun getAll(): List<EntryEntity>

    @Insert
    suspend fun insert(entity: EntryEntity): Long

    @Insert
    suspend fun insertAll(entities: List<EntryEntity>)

    @Update
    suspend fun update(entity: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM entries")
    suspend fun count(): Int

    /** استبدال كامل عند الاستعادة: لا يحذف الملفات، فذلك مسؤولية مدير النسخ. */
    @Query("DELETE FROM entries")
    suspend fun clear()

    /**
     * هل تُستخدم هذه الصورة في أي ذكرى أخرى؟ يُستخدم عند الحذف بدل قراءة كل الصفوف
     * في الذاكرة، فتبقى التكلفة على قاعدة البيانات وحدها.
     */
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM entries
            WHERE id != :excludeId AND instr(photoPaths, :path) > 0
        )
        """
    )
    suspend fun isPhotoPathUsedElsewhere(path: String, excludeId: Long): Boolean
}
