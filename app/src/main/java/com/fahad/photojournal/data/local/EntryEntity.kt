package com.fahad.photojournal.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fahad.photojournal.domain.model.Mood

/**
 * جدول الذكريات. التاريخ يُخزَّن كـ epochDay (رقم اليوم) لأن الترتيب
 * والاستعلام الشهري يصبحان مباشرين وسريعين.
 */
@Entity(
    tableName = "entries",
    indices = [Index("epochDay"), Index("mood"), Index("createdAt"), Index("tripId")],
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val note: String? = null,
    val photoPaths: List<String> = emptyList(),
    val mood: Mood = Mood.CALM,
    val epochDay: Long,
    val createdAt: Long,
    val updatedAt: Long,
    /** null = العام. كل ذكرى تنتمي لنطاق واحد فقط. */
    val tripId: Long? = null,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)
