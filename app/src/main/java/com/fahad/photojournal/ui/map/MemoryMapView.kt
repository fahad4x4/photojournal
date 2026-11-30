package com.fahad.photojournal.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fahad.photojournal.data.media.PhotoFiles
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.plugins.annotation.SymbolManager
import org.maplibre.android.plugins.annotation.SymbolOptions

/** نمط الخريطة: OpenFreeMap (بلاطات مفتوحة، بلا مفتاح ولا حساب). */
const val MEMORY_MAP_STYLE = "https://tiles.openfreemap.org/styles/liberty"

/** مركز افتراضي عند عدم وجود أي ذكرى بموقع (الرياض). */
val DefaultMapCenter = LatLng(24.7136, 46.6753)

/** دبوس ذكرى على الخريطة. */
data class MapMarker(
    val id: Long,
    val latitude: Double,
    val longitude: Double,
    val thumbPath: String?,
    val accent: Color,
)

/**
 * غلاف Compose حول MapView.
 * الدبابيس تُرسم بطبقة الرموز الأصلية في MapLibre (SymbolManager) لا بإسقاط يدوي،
 * فتبقى ملتصقة بالأرض تماماً أثناء السحب والتقريب، وتُلتقط نقراتها من الخريطة نفسها.
 */
@Composable
fun MemoryMapView(
    markers: List<MapMarker>,
    initialCenter: LatLng,
    initialZoom: Double,
    modifier: Modifier = Modifier,
    selectedId: Long? = null,
    fitToMarkers: Boolean = true,
    /** يربط الدبابيس بخط مسار — يُفعّل داخل رحلة. */
    showRoute: Boolean = false,
    onMarkerClick: (MapMarker) -> Unit = {},
    onMapClick: () -> Unit = {},
    onCameraIdle: (MapLibreMap) -> Unit = {},
    onReady: (MapLibreMap) -> Unit = {},
    onLoadFailed: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val routeColorHex = "#C05A33"

    val mapView = remember { MapView(context).apply { onCreate(null) } }
    var style by remember { mutableStateOf<Style?>(null) }
    var symbolManager by remember { mutableStateOf<SymbolManager?>(null) }
    var lineManager by remember { mutableStateOf<org.maplibre.android.plugins.annotation.LineManager?>(null) }

    // مراجع محدّثة تصلح لالتقاطها في مستمعات MapLibre الطويلة العمر
    val currentMarkers by rememberUpdatedState(markers)
    val currentMarkerClick by rememberUpdatedState(onMarkerClick)
    val symbolToEntry = remember { mutableMapOf<Long, Long>() }
    val addedImages = remember { mutableSetOf<String>() }

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            runCatching {
                lineManager?.onDestroy()
                symbolManager?.onDestroy()
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener { onLoadFailed() }
        mapView.getMapAsync { loaded ->
            loaded.setStyle(Style.Builder().fromUri(MEMORY_MAP_STYLE)) { loadedStyle ->
                style = loadedStyle

                val manager = SymbolManager(mapView, loaded, loadedStyle).apply {
                    iconAllowOverlap = true
                    iconIgnorePlacement = true
                    textAllowOverlap = true
                }
                manager.addClickListener { symbol ->
                    symbolToEntry[symbol.id]?.let { entryId ->
                        currentMarkers.firstOrNull { it.id == entryId }?.let(currentMarkerClick)
                    }
                    true
                }
                symbolManager = manager

                // مسار الرحلة: خط رفيع بلون التطبيق يُرسم فوق البلاطات
                lineManager = org.maplibre.android.plugins.annotation.LineManager(mapView, loaded, loadedStyle)
            }

            loaded.cameraPosition = CameraPosition.Builder()
                .target(initialCenter)
                .zoom(initialZoom)
                .build()
            loaded.uiSettings.apply {
                isCompassEnabled = false
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isAttributionEnabled = true
                isLogoEnabled = false
            }
            loaded.addOnCameraIdleListener { onCameraIdle(loaded) }
            loaded.addOnMapClickListener {
                onMapClick()
                false
            }
            onReady(loaded)

            // توسيع الرؤية لتشمل كل الدبابيس بعد اكتمال تخطيط الخريطة
            mapView.postDelayed({
                runCatching {
                    if (fitToMarkers && markers.size > 1) {
                        val bounds = LatLngBounds.Builder()
                        markers.forEach { bounds.include(LatLng(it.latitude, it.longitude)) }
                        loaded.animateCamera(
                            CameraUpdateFactory.newLatLngBounds(bounds.build(), 160),
                            700,
                        )
                    } else if (markers.size == 1) {
                        loaded.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(markers.first().latitude, markers.first().longitude),
                                13.0,
                            ),
                            700,
                        )
                    }
                }
            }, 450)
        }
    }

    // إعادة بناء الرموز عند تغيّر البيانات أو الاختيار (أعداد صغيرة، فالتكلفة ضئيلة)
    LaunchedEffect(markers, selectedId, symbolManager, lineManager, style, showRoute) {
        val manager = symbolManager ?: return@LaunchedEffect
        val loadedStyle = style ?: return@LaunchedEffect

        manager.deleteAll()
        symbolToEntry.clear()

        markers.forEach { marker ->
            val imageId = "pin-\${marker.id}"
            if (addedImages.add(imageId)) {
                val bitmap = buildPinBitmap(context, marker)
                if (bitmap != null) runCatching { loadedStyle.addImage(imageId, bitmap) }
            }
            val symbol = runCatching {
                manager.create(
                    SymbolOptions()
                        .withLatLng(LatLng(marker.latitude, marker.longitude))
                        .withIconImage(imageId)
                        .withIconSize(if (marker.id == selectedId) 1.25f else 1f)
                        .withIconAnchor("center"),
                )
            }.getOrNull() ?: return@forEach
            symbolToEntry[symbol.id] = marker.id
        }

        // المسار يُرسم بعد الدبابيس كي لا يغطيها
        lineManager?.deleteAll()
        if (showRoute && markers.size > 1) {
            runCatching {
                lineManager?.create(
                    org.maplibre.android.plugins.annotation.LineOptions()
                        .withLatLngs(markers.map { LatLng(it.latitude, it.longitude) })
                        .withLineColor(routeColorHex)
                        .withLineWidth(2.6f)
                        .withLineJoin("round")
                        .withLineOpacity(0.8f),
                )
            }
        }
    }

    Box(modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * يبني صورة الدبوس: دائرة بصورة مصغّرة، أو بلون المزاج مع إطار أبيض.
 * تُبنى خارج الخيط الرئيسي لأن فك ترميز الصور قد يكون ثقيلاً.
 */
private suspend fun buildPinBitmap(context: Context, marker: MapMarker): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val density = context.resources.displayMetrics.density
            val size = (52 * density).toInt().coerceAtLeast(48)
            val border = 3 * density
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val center = size / 2f
            val radius = center - border

            // إطار أبيض
            canvas.drawCircle(
                center,
                center,
                center - border / 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE },
            )

            val source = marker.thumbPath
                ?.let { path -> PhotoFiles.previewOf(context, path).takeIf(File::exists) }
                ?.let { file ->
                    BitmapFactory.decodeFile(
                        file.path,
                        BitmapFactory.Options().apply { inSampleSize = 2 },
                    )
                }

            if (source != null) {
                val scale = (radius * 2f) / minOf(source.width, source.height)
                val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                        setLocalMatrix(
                            Matrix().apply {
                                postScale(scale, scale)
                                postTranslate(
                                    radius - source.width * scale / 2f,
                                    radius - source.height * scale / 2f,
                                )
                            },
                        )
                    }
                }
                canvas.drawCircle(center, center, radius, shaderPaint)
                source.recycle()
            } else {
                canvas.drawCircle(
                    center,
                    center,
                    radius,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = marker.accent.toArgb() },
                )
                canvas.drawCircle(
                    center,
                    center,
                    radius * 0.28f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.argb(235, 255, 255, 255)
                    },
                )
            }
            bitmap
        }.getOrNull()
    }
