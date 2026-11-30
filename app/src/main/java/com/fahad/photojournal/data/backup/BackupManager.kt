package com.fahad.photojournal.data.backup

import android.content.Context
import android.net.Uri
import com.fahad.photojournal.data.local.EntryDao
import com.fahad.photojournal.data.local.EntryEntity
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.data.media.PhotoStore
import com.fahad.photojournal.domain.model.Mood
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * نسخ احتياطي محلي: أرشيف zip واحد فيه manifest.json + مجلد الصور.
 * لا يمرّ أي شيء عبر الشبكة — المستخدم يختار المكان بنفسه (تخزين الجهاز أو مشاركته).
 */
interface BackupManager {
    suspend fun export(target: Uri): Result<Int>
    suspend fun import(source: Uri): Result<Int>
}

@Singleton
class JsonZipBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: EntryDao,
    private val photoStore: PhotoStore,
) : BackupManager {

    override suspend fun export(target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = dao.getAll()
            val photos = PhotoFiles.photosDir(context).listFiles().orEmpty()

            context.contentResolver.openOutputStream(target)?.use { stream ->
                ZipOutputStream(stream.buffered()).use { zip ->
                    val manifest = JSONObject().apply {
                        put("version", VERSION)
                        put("exportedAt", System.currentTimeMillis())
                        put("entries", JSONArray().apply { entries.forEach { put(it.toJson()) } })
                    }
                    zip.putNextEntry(ZipEntry(MANIFEST))
                    zip.write(manifest.toString().toByteArray())
                    zip.closeEntry()

                    photos.forEach { file ->
                        zip.putNextEntry(ZipEntry("$PHOTOS_DIR/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            } ?: error("تعذّر فتح ملف الوجهة")

            entries.size
        }
    }

    override suspend fun import(source: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var manifest: JSONObject? = null
            val photosDir = PhotoFiles.photosDir(context)
            // اسم جديد لكل صورة مستعادة: لا نتشارك ملفاً مع ذكرى موجودة
            val restored = mutableMapOf<String, String>()
            val thumbsToCreate = mutableListOf<File>()

            context.contentResolver.openInputStream(source)?.use { stream ->
                ZipInputStream(stream.buffered()).use { zip ->
                    var zipEntry = zip.nextEntry
                    while (zipEntry != null) {
                        when {
                            zipEntry.name == MANIFEST ->
                                manifest = JSONObject(zip.readBytes().decodeToString())

                            zipEntry.name.startsWith("$PHOTOS_DIR/") && !zipEntry.isDirectory -> {
                                val original = File(zipEntry.name).name
                                val fresh = "${java.util.UUID.randomUUID()}.jpg"
                                val target = File(photosDir, fresh)
                                target.outputStream().use { output -> zip.copyTo(output) }
                                restored[original] = target.path
                                thumbsToCreate += target
                            }
                        }
                        zip.closeEntry()
                        zipEntry = zip.nextEntry
                    }
                }
            } ?: error("تعذّر قراءة الملف")

            thumbsToCreate.forEach { photoStore.ensureThumbnail(it) }

            val payload = manifest ?: error("الملف ليس نسخة احتياطية صالحة")
            val array = payload.optJSONArray("entries") ?: JSONArray()
            val rows = (0 until array.length()).mapNotNull { index ->
                runCatching { array.getJSONObject(index).toEntity(photosDir, restored) }.getOrNull()
            }
            if (rows.isNotEmpty()) dao.insertAll(rows)
            rows.size
        }
    }

    private fun EntryEntity.toJson(): JSONObject = JSONObject().apply {
        put("title", title)
        put("note", note ?: "")
        put("photoPaths", JSONArray(photoPaths))
        put("mood", mood.name)
        put("epochDay", epochDay)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("locationName", locationName ?: "")
        put("latitude", latitude ?: JSONObject.NULL)
        put("longitude", longitude ?: JSONObject.NULL)
    }

    /** نُعيد كتابة مسارات الصور إلى مسار التطبيق الحالي، ونضيف معرّفات جديدة. */
    private fun JSONObject.toEntity(photosDir: File, restored: Map<String, String>): EntryEntity {
        val paths = optJSONArray("photoPaths")?.let { list ->
            (0 until list.length()).mapNotNull { i ->
                val name = File(list.optString(i)).name
                restored[name]
            }
        }.orEmpty()

        return EntryEntity(
            id = 0L,
            title = optString("title").ifBlank { "بدون عنوان" },
            note = optString("note").takeIf { it.isNotBlank() && it != "null" },
            photoPaths = paths,
            mood = runCatching { Mood.valueOf(optString("mood")) }.getOrDefault(Mood.CALM),
            epochDay = optLong("epochDay"),
            createdAt = optLong("createdAt").takeIf { it > 0 } ?: System.currentTimeMillis(),
            updatedAt = optLong("updatedAt").takeIf { it > 0 } ?: System.currentTimeMillis(),
            locationName = optString("locationName").takeIf { it.isNotBlank() && it != "null" },
            latitude = if (isNull("latitude")) null else optDouble("latitude").takeIf { !it.isNaN() },
            longitude = if (isNull("longitude")) null else optDouble("longitude").takeIf { !it.isNaN() },
        )
    }

    private companion object {
        const val MANIFEST = "manifest.json"
        const val PHOTOS_DIR = "photos"
        const val VERSION = 1
    }
}
