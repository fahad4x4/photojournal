package com.fahad.photojournal.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * الصور تُدمج داخل ملف HTML بصيغة base64.
 * نُصغّرها إلى 1600 بكسل قبل الترميز: صور الهاتف الأصلية تُضخّم الملف
 * خمسة أضعاف بلا فائدة تُذكر على الشاشة أو الورق.
 */
object ExportImages {

    suspend fun dataUri(
        context: Context,
        path: String,
        maxSide: Int = 1600,
        quality: Int = 82,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists()) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0) return@runCatching null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2

            val decoded = BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                },
            ) ?: return@runCatching null

            val longSide = maxOf(decoded.width, decoded.height)
            val scaled = if (longSide > maxSide) {
                val ratio = maxSide.toFloat() / longSide
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }

            // الدوران من EXIF، وإلا ظهرت الصور مائلة في المجلة
            val upright = rotateIfNeeded(path, scaled)

            val bytes = ByteArrayOutputStream().use { out ->
                upright.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }

            if (upright !== decoded) upright.recycle()
            decoded.recycle()

            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun rotateIfNeeded(path: String, bitmap: Bitmap): Bitmap {
        val degrees = runCatching {
            when (
                androidx.exifinterface.media.ExifInterface(path)
                    .getAttributeInt(
                        androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                        androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL,
                    )
            ) {
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        if (degrees == 0f) return bitmap
        return Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            Matrix().apply { postRotate(degrees) },
            true,
        )
    }
}
