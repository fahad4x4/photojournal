package com.fahad.photojournal.data.media

import android.content.Context
import java.io.File

/**
 * اتفاقية واحدة لأماكن الصور:
 * - الأصل في files/photos
 * - النسخة المصغّرة في files/thumbs بنفس اسم الملف
 * هذا يسمح بحساب المصغّرة من المسار دون عمود إضافي في قاعدة البيانات.
 */
object PhotoFiles {

    fun photosDir(context: Context): File = File(context.filesDir, "photos").apply { mkdirs() }

    fun thumbsDir(context: Context): File = File(context.filesDir, "thumbs").apply { mkdirs() }

    fun thumbnailOf(context: Context, photoPath: String): File =
        File(thumbsDir(context), File(photoPath).name)

    /** أفضل ملف للعرض: المصغّرة إن وُجدت، وإلا الأصل. */
    fun previewOf(context: Context, photoPath: String): File {
        val thumb = thumbnailOf(context, photoPath)
        return if (thumb.exists()) thumb else File(photoPath)
    }

    fun exists(photoPath: String): Boolean = File(photoPath).exists()
}
