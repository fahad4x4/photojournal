package com.fahad.photojournal.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fahad.photojournal.R
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.ui.components.EmptyState
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.PillButton
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates
import org.maplibre.android.geometry.LatLng

/**
 * خريطة الذكريات: كل ذكرى لها موقع تظهر دبوساً بصورتها.
 * الضغط على الدبوس يُظهر بطاقة صغيرة، والضغط عليها يفتح الذكرى.
 */
@Composable
fun MemoryMapScreen(
    onOpenEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val tripId by viewModel.tripId.collectAsStateWithLifecycle()
    val currentTrip by viewModel.currentTrip.collectAsStateWithLifecycle()
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val colors = PhotoTheme.colors
    val context = LocalContext.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current

    var selectedId by remember { mutableStateOf<Long?>(null) }
    var mapFailed by remember { mutableStateOf(false) }
    var retryKey by remember { mutableStateOf(0) }

    val located = entries.orEmpty()
    val markers = remember(located) {
        located.map { entry ->
            MapMarker(
                id = entry.id,
                latitude = entry.latitude ?: 0.0,
                longitude = entry.longitude ?: 0.0,
                thumbPath = entry.photoPaths.firstOrNull(),
                accent = colors.moodColor(entry.mood),
            )
        }
    }
    val initialCenter = remember(located) {
        located.firstOrNull()?.let { LatLng(it.latitude ?: 0.0, it.longitude ?: 0.0) }
            ?: DefaultMapCenter
    }
    val selected = located.firstOrNull { it.id == selectedId }

    PhotoScreen(
        title = stringResource(R.string.map_title),
        progress = 1f,
        modifier = modifier,
    ) {
        when {
            entries == null -> Box(Modifier.fillMaxSize())

            located.isEmpty() -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = topInset + TopBarHeight),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.Map,
                        title = stringResource(R.string.map_empty_title),
                        body = stringResource(R.string.map_empty_body),
                    )
                }
            }

            else -> {
                Box(Modifier.fillMaxSize()) {
                    androidx.compose.runtime.key(retryKey) {
                        MemoryMapView(
                            markers = markers,
                            initialCenter = initialCenter,
                            initialZoom = 9.5,
                            selectedId = selectedId,
                            showRoute = tripId != null,
                            onMarkerClick = { marker -> selectedId = marker.id },
                            onMapClick = { selectedId = null },
                            onLoadFailed = { mapFailed = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    com.fahad.photojournal.ui.trips.ScopeBar(
                        tripId = tripId,
                        trips = trips,
                        onSelect = viewModel::selectTrip,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 14.dp, top = topInset + TopBarHeight + 8.dp),
                    )

                    if (mapFailed) {
                        MapErrorCard(
                            onRetry = {
                                mapFailed = false
                                retryKey++
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                        )
                    }

                    // إسناد البيانات مطلوب برخصة OpenStreetMap
                    Text(
                        text = stringResource(R.string.map_attribution),
                        style = PhotoType.footnote,
                        color = colors.textTertiary,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = bottomSpace + 6.dp)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(colors.surface.copy(alpha = 0.82f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )

                    AnimatedVisibility(
                        visible = selected != null,
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 16.dp, bottom = bottomSpace + 34.dp),
                    ) {
                        if (selected != null) {
                            EntryMapCard(
                                entry = selected,
                                thumbModel = remember(selected.id) {
                                    selected.photoPaths.firstOrNull()?.let {
                                        PhotoFiles.previewOf(context, it)
                                    }
                                },
                                onOpen = { onOpenEntry(selected.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryMapCard(
    entry: Entry,
    thumbModel: java.io.File?,
    onOpen: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(
        onClick = onOpen,
        shape = RoundedCornerShape(Radius.card),
        pressedScale = 0.98f,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.card))
                .background(colors.surface)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.fill),
            ) {
                if (thumbModel != null) {
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = PhotoType.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.moodColor(entry.mood)),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(entry.mood.labelRes),
                        style = PhotoType.footnote,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Dates.relative(entry.date),
                        style = PhotoType.footnote,
                        color = colors.textTertiary,
                    )
                }
                if (!entry.locationName.isNullOrBlank()) {
                    Text(
                        text = entry.locationName,
                        style = PhotoType.footnote,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.map_open_entry),
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MapErrorCard(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PhotoTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.photo))
            .background(colors.surface)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.map_offline),
            style = PhotoType.bodySecondary,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(14.dp))
        PillButton(text = stringResource(R.string.map_retry), onClick = onRetry)
    }
}
