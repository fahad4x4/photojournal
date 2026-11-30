package com.fahad.photojournal.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** إدارة ملفات الصور: نسخ إلى مساحة التطبيق + توليد نسخة مصغّرة. */
interface PhotoStore {
    /** ينسخ صورة من المعرض/المحدّد إلى مساحة التطبيق ويعيد مسارها. */
    suspend fun importFromUri(uri: Uri): String?

    /** يجهّز نسخة مصغّرة لصورة التقطتها الكاميرا (الملف موجود مسبقاً). */
    suspend fun importCapturedFile(file: File): String?

    /** ملف جديد فارغ لالتقاط صورة عبر تطبيق الكاميرا. */
    fun newCaptureFile(): File

    /** يبني النسخة المصغّرة لملف موجود (تُستخدم عند الاستعادة من نسخة احتياطية). */
    suspend fun ensureThumbnail(file: File)

    suspend fun delete(path: String)

    suspend fun deleteAll(paths: List<String>)
}

@Singleton
class LocalPhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : PhotoStore {

    override suspend fun importFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(PhotoFiles.photosDir(context), "${UUID.randomUUID()}.jpg")
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied) {
                target.delete()
                null
            } else {
                createThumbnail(target)
                target.path
            }
        }.getOrNull()
    }

    override suspend fun importCapturedFile(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) {
            file.delete()
            null
        } else {
            createThumbnail(file)
            file.path
        }
    }

    override fun newCaptureFile(): File =
        File(PhotoFiles.photosDir(context), "${UUID.randomUUID()}.jpg")

    override suspend fun ensureThumbnail(file: File) = withContext(Dispatchers.IO) {
        if (file.exists()) createThumbnail(file)
    }

    override suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        runCatching {
            File(path).delete()
            PhotoFiles.thumbnailOf(context, path).delete()
        }
        Unit
    }

    override suspend fun deleteAll(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.forEach { path ->
            runCatching {
                File(path).delete()
                PhotoFiles.thumbnailOf(context, path).delete()
            }
        }
        Unit
    }

    /**
     * يقرأ الأبعاد فقط أولاً ثم يفكّ ترميزاً مصغّراً (inSampleSize) لتفادي نفاد الذاكرة،
     * ويصحّح الدوران من بيانات EXIF، ثم يحفظ JPEG بجودة معقولة.
     */
    private fun createThumbnail(source: File) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return

        var sample = 1
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longSide / (sample * 2) >= THUMB_MAX_SIDE) sample *= 2

        val decoded = BitmapFactory.decodeFile(
            source.path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            },
        ) ?: return

        val rotation = source.exifRotation()
        val scaled = if (maxOf(decoded.width, decoded.height) > THUMB_MAX_SIDE) {
            val ratio = THUMB_MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height)
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }

        val upright = if (rotation != 0f) {
            Bitmap.createBitmap(
                scaled,
                0,
                0,
                scaled.width,
                scaled.height,
                Matrix().apply { postRotate(rotation) },
                true,
            )
        } else {
            scaled
        }

        val target = PhotoFiles.thumbnailOf(context, source.path)
        runCatching {
            target.outputStream().use { out ->
                upright.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        }

        if (upright !== decoded) upright.recycle()
        if (scaled !== decoded && scaled !== upright) scaled.recycle()
        decoded.recycle()
    }

    private fun File.exifRotation(): Float = runCatching {
        when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)

    private companion object {
        const val THUMB_MAX_SIDE = 800
    }
}
