package com.fahad.photojournal.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** نقطة جغرافية مع اسم اختياري للعرض فقط. */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val name: String? = null,
)

/** اقتراح مكان من البحث بالاسم. */
data class PlaceSuggestion(
    val latitude: Double,
    val longitude: Double,
    val label: String,
)

/**
 * كل ما يتعلّق بالموقع في مكان واحد: الموقع الحالي، الاسم، والبحث.
 * لا شيء يُحفظ هنا — الحفظ قرار الواجهة عند الضغط على "حفظ".
 */
interface LocationService {
    suspend fun currentLocation(): Result<GeoPoint>
    suspend fun describe(latitude: Double, longitude: Double): String?
    suspend fun searchByName(query: String): List<PlaceSuggestion>
}

@Singleton
class AndroidLocationService @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationService {

    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }
    private val geocoder: Geocoder? get() = runCatching {
        if (Geocoder.isPresent()) Geocoder(context, Locale.forLanguageTag("ar")) else null
    }.getOrNull()

    @SuppressLint("MissingPermission") // الإذن يُفحص في الواجهة قبل الاستدعاء
    override suspend fun currentLocation(): Result<GeoPoint> = withContext(Dispatchers.IO) {
        runCatching {
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setMaxUpdateAgeMillis(60_000)
                .setDurationMillis(12_000)
                .build()

            val location = withTimeoutOrNull(15_000) {
                suspendCancellableCoroutine<android.location.Location?> { continuation ->
                    client.getCurrentLocation(request, null)
                        .addOnSuccessListener { result ->
                            if (continuation.isActive) continuation.resume(result)
                        }
                        .addOnFailureListener { error ->
                            if (continuation.isActive) continuation.resumeWith(Result.failure(error))
                        }
                }
            } ?: error("انتهت مهلة تحديد الموقع")

            val name = describe(location.latitude, location.longitude)
            GeoPoint(location.latitude, location.longitude, name)
        }
    }

    override suspend fun describe(latitude: Double, longitude: Double): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                geocoder?.getFromLocation(latitude, longitude, 1)?.firstOrNull()?.let { address ->
                    buildList {
                        address.thoroughfare?.let(::add)
                        address.locality?.let(::add)
                        address.subAdminArea?.let(::add)
                        address.adminArea?.let(::add)
                    }.distinct().take(2).joinToString("، ").ifBlank {
                        address.getAddressLine(0)
                    }
                }
            }.getOrNull()
        }

    override suspend fun searchByName(query: String): List<PlaceSuggestion> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            runCatching {
                @Suppress("DEPRECATION")
                geocoder?.getFromLocationName(query, 6).orEmpty().mapNotNull { address ->
                    val lat = address.latitude
                    val lng = address.longitude
                    val label = address.getAddressLine(0)
                        ?: listOfNotNull(address.featureName, address.locality, address.adminArea)
                            .joinToString("، ")
                    if (label.isBlank()) null else PlaceSuggestion(lat, lng, label)
                }
            }.getOrDefault(emptyList())
        }
}
