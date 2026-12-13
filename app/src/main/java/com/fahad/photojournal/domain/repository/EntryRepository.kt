package com.fahad.photojournal.domain.repository

import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.EntryFilter
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** مصدر الحقيقة الوحيد للذكريات. */
interface EntryRepository {
    fun observeEntries(): Flow<List<Entry>>
    /** كل الصفوف مرة واحدة — لخدمات الخلفية التي لا تحتاج مراقبة. */
    suspend fun getAllOnce(): List<Entry>
    /** ذكريات نطاق واحد؛ null = العام. */
    fun observeInScope(tripId: Long?): Flow<List<Entry>>
    fun observeFiltered(filter: EntryFilter, tripId: Long?): Flow<List<Entry>>
    fun observeLocated(tripId: Long?): Flow<List<Entry>>
    /** بتسلسل زمني تصاعدي — لمسار الرحلة والتصدير. */
    suspend fun getScopeAscending(tripId: Long?): List<Entry>
    /** مدى زمني عبر كل النطاقات — لتصدير شهر أو سنة. */
    suspend fun getRange(from: LocalDate, to: LocalDate): List<Entry>
    fun observeEntry(id: Long): Flow<Entry?>
    suspend fun getEntry(id: Long): Entry?
    suspend fun add(entry: Entry): Long
    suspend fun update(entry: Entry)
    /** هل ما زالت الصورة مستخدمة في ذكرى أخرى؟ — تُحمى من الحذف إن شاركتها ذكرتان. */
    suspend fun isPhotoPathUsedElsewhere(path: String, excludeId: Long = -1L): Boolean
    suspend fun delete(id: Long)
}
