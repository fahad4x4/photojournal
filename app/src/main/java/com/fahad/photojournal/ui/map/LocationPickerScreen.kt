package com.fahad.photojournal.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahad.photojournal.R
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.PillButton
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/**
 * اختيار موقع من الخريطة: علامة تصويب في المنتصف، والمستخدم يحرّك الخريطة.
 * عند التأكيد نقرأ إحداثيات المركز ونحاول معرفة اسم المكان.
 */
@Composable
fun LocationPickerScreen(
    onBack: () -> Unit,
    onConfirm: (latitude: Double, longitude: Double, name: String?) -> Unit,
    initialLatitude: Double? = null,
    initialLongitude: Double? = null,
    modifier: Modifier = Modifier,
    viewModel: LocationPickerViewModel = hiltViewModel(),
) {
    val colors = PhotoTheme.colors
    val bottomSpace = LocalBottomSpace.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val picked by viewModel.picked.collectAsStateWithLifecycle()
    val resolving by viewModel.resolving.collectAsStateWithLifecycle()

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapFailed by remember { mutableStateOf(false) }

    val center = remember(initialLatitude, initialLongitude) {
        if (initialLatitude != null && initialLongitude != null) {
            LatLng(initialLatitude, initialLongitude)
        } else {
            DefaultMapCenter
        }
    }

    LaunchedEffect(picked) {
        picked?.let { onConfirm(it.latitude, it.longitude, it.name) }
    }

    PhotoScreen(
        title = stringResource(R.string.location_on_map),
        progress = 1f,
        modifier = modifier,
        onBack = onBack,
    ) {
        Box(Modifier.fillMaxSize()) {
            MemoryMapView(
                markers = emptyList(),
                initialCenter = center,
                initialZoom = if (initialLatitude != null) 14.0 else 10.0,
                onReady = { map = it },
                onLoadFailed = { mapFailed = true },
                modifier = Modifier.fillMaxSize(),
            )

            // علامة التصويب في مركز الشاشة
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
                    .shadow(10.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.4f))
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }

            Text(
                text = if (mapFailed) {
                    stringResource(R.string.map_offline)
                } else {
                    stringResource(R.string.map_hint_move)
                },
                style = PhotoType.caption,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 116.dp)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )

            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = maxOf(bottomSpace, navInset) + 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (resolving) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                PillButton(
                    text = stringResource(R.string.map_confirm),
                    onClick = {
                        map?.cameraPosition?.target?.let { target ->
                            viewModel.confirm(target.latitude, target.longitude)
                        }
                    },
                    enabled = map != null && !resolving,
                )
            }
        }
    }
}
