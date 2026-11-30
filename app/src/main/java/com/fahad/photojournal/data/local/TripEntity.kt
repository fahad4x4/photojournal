package com.fahad.photojournal.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** جدول الرحلات. التواريخ كـ epochDay، والأرشفة تُخفي الرحلة من الرفّ النشط. */
@Entity(
    tableName = "trips",
    indices = [Index("startDay"), Index("endDay")],
)
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subtitleEn: String? = null,
    val intro: String? = null,
    val coverPhotoPath: String? = null,
    val startDay: Long,
    val endDay: Long,
    val archived: Boolean = false,
    val createdAt: Long = 0L,
)
