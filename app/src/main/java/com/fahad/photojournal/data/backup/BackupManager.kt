package com.fahad.photojournal.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.fahad.photojournal.data.local.EntryDao
import com.fahad.photojournal.data.local.EntryDatabase
import com.fahad.photojournal.data.local.EntryEntity
import com.fahad.photojournal.data.local.TripDao
import com.fahad.photojournal.data.local.TripEntity
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.data.media.PhotoStore
import com.fahad.photojournal.domain.model.Mood
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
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
    private val database: EntryDatabase,
    private val dao: EntryDao,
    private val tripDao: TripDao,
    private val photoStore: PhotoStore,
) : BackupManager {

    override suspend fun export(target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = dao.getAll()
            val trips = tripDao.getAll()
            // الصور: صور الذكريات + أغلفة الرحلات (كانت الأغلفة تُفقد عند الاستعادة)
            val referenced = (entries.flatMap { it.photoPaths } + trips.mapNotNull { it.coverPhotoPath })
                .toSet()
            val photos = referenced.map(::File).filter { it.exists() }

            context.contentResolver.openOutputStream(target)?.use { stream ->
                ZipOutputStream(stream.buffered()).use { zip ->
                    val manifest = JSONObject().apply {
                        put("version", VERSION)
                        put("exportedAt", System.currentTimeMillis())
                        put("entries", JSONArray().apply { entries.forEach { put(it.toJson()) } })
                        // الرحلات تُصدَّر أيضاً؛ من غيرها تعود ذكريات الرحلات «عامة» بعد الاستعادة
                        put("trips", JSONArray().apply { trips.forEach { put(it.toJson()) } })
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

    /**
     * استعادة = استبدال: يُحذف كل ما لدى المستخدم الآن (ذكريات ورحلات وصور) وتُوضع مكانه
     * محتويات النسخة. الترتيب مقصود: نقرأ الـmanifest ونستخرج الصور ونتحقق أولاً،
     * فلا يُمحى شيء إن كان الملف تالفاً أو إصداره غير مدعوم.
     */
    override suspend fun import(source: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val photosDir = PhotoFiles.photosDir(context)
            val restored = mutableMapOf<String, String>()
            val written = mutableListOf<File>()
            var manifestText: String? = null
            var totalBytes = 0L

            context.contentResolver.openInputStream(source)?.use { stream ->
                ZipInputStream(stream.buffered()).use { zip ->
                    var zipEntry = zip.nextEntry
                    while (zipEntry != null) {
                        when {
                            zipEntry.name == MANIFEST -> manifestText = zip.readBytes().decodeToString()

                            zipEntry.name.startsWith("$PHOTOS_DIR/") && !zipEntry.isDirectory -> {
                                val name = File(zipEntry.name).name
                                // اسم جديد لكل صورة، ولا تتكرر الصورة المشتركة بين ذكرتين
                                if (name.isNotBlank() && name !in restored) {
                                    val target = File(photosDir, "${UUID.randomUUID()}.jpg")
                                    target.outputStream().use { output ->
                                        totalBytes += zip.copyToCounting(output)
                                    }
                                    require(totalBytes <= MAX_RESTORE_BYTES) {
                                        "النسخة الاحتياطية أكبر من الحد المسموح"
                                    }
                                    written += target
                                    restored[name] = target.path
                                }
                            }
                        }
                        zip.closeEntry()
                        zipEntry = zip.nextEntry
                    }
                }
            } ?: error("تعذّر قراءة الملف")

            try {
                val payload = manifestText?.let(::JSONObject)
                    ?: error("الملف ليس نسخة احتياطية صالحة")
                require(payload.optInt("version", 0) in 1..VERSION) { "إصدار النسخة غير مدعوم" }

                val tripsJson = payload.optJSONArray("trips").objects()
                val entriesJson = payload.optJSONArray("entries").objects()
                written.forEach { photoStore.ensureThumbnail(it) }

                database.withTransaction {
                    // محتوى النسخة يحلّ محل الحالي بالكامل، في معاملة واحدة
                    dao.clear()
                    tripDao.clear()

                    val tripIdMap = mutableMapOf<Long, Long>()
                    tripsJson.forEach { json ->
                        val sourceId = json.optLong("id")
                        val newId = tripDao.insert(json.toTripEntity(restored))
                        if (sourceId > 0L) tripIdMap[sourceId] = newId
                    }
                    val rows = entriesJson.map { it.toEntity(restored, tripIdMap) }
                    if (rows.isNotEmpty()) dao.insertAll(rows)
                    rows.size
                }.also {
                    // الحذف النهائي: كل ملف لم يعد مذكوراً في القاعدة يُمحى بلا رجعة
                    val keep = restored.values.map { File(it).name }.toSet()
                    photosDir.listFiles()?.forEach { file -> if (file.name !in keep) file.delete() }
                    PhotoFiles.thumbsDir(context).listFiles()?.forEach { file ->
                        if (file.name !in keep) file.delete()
                    }
                }
            } catch (throwable: Throwable) {
                // فشل قبل الحذف: نمحو ما كُتب من صور النسخة، فتبقى البيانات القديمة كما هي
                written.forEach { file ->
                    file.delete()
                    PhotoFiles.thumbnailOf(context, file.path).delete()
                }
                throw throwable
            }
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
        put("tripId", tripId ?: JSONObject.NULL)
    }

    private fun TripEntity.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("subtitleEn", subtitleEn ?: "")
        put("intro", intro ?: "")
        put("coverPhotoPath", coverPhotoPath ?: "")
        put("startDay", startDay)
        put("endDay", endDay)
        put("archived", archived)
        put("createdAt", createdAt)
    }

    /** غلاف الرحلة يُربط بالصورة المستعادة قبل الإدراج، فلا يحتاج تحديثاً لاحقاً. */
    private fun JSONObject.toTripEntity(restored: Map<String, String>): TripEntity = TripEntity(
        id = 0L,
        title = optString("title").ifBlank { "رحلة" },
        subtitleEn = optString("subtitleEn").takeIf { it.isNotBlank() && it != "null" },
        intro = optString("intro").takeIf { it.isNotBlank() && it != "null" },
        coverPhotoPath = restored[File(optString("coverPhotoPath")).name],
        startDay = optLong("startDay"),
        endDay = optLong("endDay").takeIf { it >= 0 } ?: optLong("startDay"),
        archived = optBoolean("archived", false),
        createdAt = optLong("createdAt").takeIf { it > 0 } ?: System.currentTimeMillis(),
    )

    /** نُعيد كتابة مسارات الصور إلى مسار التطبيق الحالي، ونضيف معرّفات جديدة. */
    private fun JSONObject.toEntity(
        restored: Map<String, String>,
        tripIdMap: Map<Long, Long>,
    ): EntryEntity {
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
            tripId = if (isNull("tripId")) null else tripIdMap[optLong("tripId")],
        )
    }

    /** ينسخ مع حساب الحجم، فلا نقبل أرشيفاً يفجّر التخزين. */    private fun java.io.InputStream.copyToCounting(output: java.io.OutputStream): Long {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read <= 0) break
            total += read
            output.write(buffer, 0, read)
        }
        return total
    }

/** قراءة مصفوفة قد تكون غائبة أو تحوي عناصر غير صالحة — نتجاهلها بدل إسقاط النسخة كلها. */
private fun JSONArray?.objects(): List<JSONObject> =
    (0 until (this?.length() ?: 0)).mapNotNull { index ->
        runCatching { this!!.getJSONObject(index) }.getOrNull()
    }

    private companion object {
        const val MANIFEST = "manifest.json"
        const val PHOTOS_DIR = "photos"
        const val VERSION = 2
        /** سقف أعلى يكفي لمكتبة صور كبيرة (٢ جيجابايت) ويحصر ملفاً خبيثاً. */
        const val MAX_RESTORE_BYTES = 2L * 1024 * 1024 * 1024
    }
}
