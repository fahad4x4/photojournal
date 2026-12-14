package com.fahad.photojournal.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.DatePreset
import com.fahad.photojournal.domain.model.EntryFilter
import com.fahad.photojournal.domain.model.Mood
import com.fahad.photojournal.ui.components.ActiveFilterChips
import com.fahad.photojournal.ui.components.EmptyState
import com.fahad.photojournal.ui.components.EntryCard
import com.fahad.photojournal.ui.components.FilterButton
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.SearchField
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.trips.TripEditorSheet
import com.fahad.photojournal.ui.trips.TripHeader
import com.fahad.photojournal.ui.trips.TripShelf
import com.fahad.photojournal.ui.trips.TripsViewModel
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import java.time.LocalDate

/**
 * الرئيسية: عنوان كبير يتقلّص، بحث وتصفية، وشبكة صور من الأحدث إلى الأقدم.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddEntry: (Long?) -> Unit,
    onOpenEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    tripsViewModel: TripsViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val tripId by viewModel.tripId.collectAsStateWithLifecycle()
    val currentTrip by viewModel.currentTrip.collectAsStateWithLifecycle()
    val cards by tripsViewModel.cards.collectAsStateWithLifecycle()
    val generalCount by tripsViewModel.generalCount.collectAsStateWithLifecycle()
    val colors = PhotoTheme.colors

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current
    val gridState = rememberLazyGridState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val progress = rememberCollapseProgress(gridState, headerHeightPx)

    var showFilterSheet by remember { mutableStateOf(false) }
    var showTripSheet by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var editingTrip by remember { mutableStateOf<com.fahad.photojournal.domain.model.Trip?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    PhotoScreen(
        title = stringResource(R.string.app_name),
        progress = progress,
        modifier = modifier,
        floatingAction = { AddEntryFab(onClick = { onAddEntry(tripId) }) },
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInset + TopBarHeight + 6.dp,
                bottom = bottomSpace + 104.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (tripId == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TripShelf(
                        cards = cards,
                        generalCount = generalCount,
                        selectedTripId = null,
                        onSelect = { id -> viewModel.selectTrip(id) },
                        onCreateTrip = {
                            editingTrip = null
                            showTripSheet = true
                        },
                        modifier = Modifier.padding(bottom = 18.dp),
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    currentTrip?.let { trip ->
                        TripHeader(
                            trip = trip,
                            // عدد الرحلة كاملاً، وإلا ظهر «٢» فقط لأن تصفية مفعّلة
                            count = cards.firstOrNull { it.trip.id == trip.id }?.count ?: (entries?.size ?: 0),
                            onEdit = {
                                editingTrip = trip
                                showTripSheet = true
                            },
                            onExport = { showExport = true },
                            onBackToGeneral = { viewModel.selectTrip(null) },
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                HomeHeader(
                    tripScoped = tripId != null,
                    filter = filter,
                    onQueryChange = viewModel::onQueryChange,
                    onOpenFilters = { showFilterSheet = true },
                    onClearMood = { viewModel.onMoodChange(null) },
                    onClearDate = { viewModel.onPresetChange(DatePreset.ALL) },
                    onClearPlace = { viewModel.onPlaceChange("") },
                    onClearAll = viewModel::clearFilters,
                    resultCount = entries?.size,
                    onHeaderMeasured = { headerHeightPx = it },
                )
            }

            when {
                entries == null -> {
                    item(span = { GridItemSpan(maxLineSpan) }) { SkeletonGrid() }
                }

                entries!!.isEmpty() && (filter.isActive || filter.query.isNotBlank()) -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().height(300.dp)) {
                            EmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = stringResource(R.string.no_results_title),
                            body = if (filter.query.isNotBlank()) {
                                stringResource(R.string.no_results_body, filter.query)
                            } else {
                                stringResource(R.string.no_results_filters)
                            },
                                // إن كان السبب هو كلمة البحث، امسح الكلمة أولاً لا كل المعايير
                                actionLabel = stringResource(
                                    if (filter.query.isNotBlank()) R.string.search_clear else R.string.filter_clear,
                                ),
                                onAction = {
                                    if (filter.query.isNotBlank()) viewModel.onQueryChange("") else viewModel.clearFilters()
                                },
                            )
                        }
                    }
                }

                entries!!.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().height(if (tripId == null) 300.dp else 260.dp)) {
                            EmptyState(
                                icon = Icons.Rounded.PhotoLibrary,
                                title = stringResource(if (tripId == null) R.string.empty_title else R.string.trip_empty_title),
                                body = stringResource(if (tripId == null) R.string.empty_body else R.string.trip_empty_body),
                                // زر الإضافة العائم يقوم بالمهمة داخل الرحلة
                                actionLabel = if (tripId == null) stringResource(R.string.empty_action) else null,
                                onAction = { onAddEntry(tripId) },
                            )
                        }
                    }
                }

                else -> {
                    items(items = entries!!, key = { it.id }) { entry ->
                        EntryCard(
                            entry = entry,
                            onClick = { onOpenEntry(entry.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    if (showExport) {
        com.fahad.photojournal.ui.export.ExportSheet(onDismiss = { showExport = false })
    }

    if (showTripSheet) {
        TripEditorSheet(
            trip = editingTrip,
            startDate = editingTrip?.startDate ?: LocalDate.now(),
            endDate = editingTrip?.endDate ?: LocalDate.now(),
            onDismiss = {
                showTripSheet = false
                editingTrip = null
            },
            viewModel = tripsViewModel,
        )
    }

    if (showFilterSheet) {
        FilterSheet(
            filter = filter,
            onMoodChange = viewModel::onMoodChange,
            onPresetChange = viewModel::onPresetChange,
            onCustomFromChange = viewModel::onCustomFromChange,
            onCustomToChange = viewModel::onCustomToChange,
            onPlaceChange = viewModel::onPlaceChange,
            onClearAll = {
                viewModel.clearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
            sheetState = sheetState,
        )
    }
}

/** نسبة تقلّص العنوان الكبير: 0 في الأعلى، 1 عند اختفائه خلف الشريط. */
@Composable
private fun rememberCollapseProgress(state: LazyGridState, headerHeightPx: Int): Float {
    val progress by remember(state, headerHeightPx) {
        derivedStateOf {
            when {
                headerHeightPx <= 0 -> 0f
                state.firstVisibleItemIndex > 0 -> 1f
                else -> (state.firstVisibleItemScrollOffset.toFloat() / headerHeightPx).coerceIn(0f, 1f)
            }
        }
    }
    return progress
}

@Composable
private fun HomeHeader(
    tripScoped: Boolean = false,
    filter: EntryFilter,
    onQueryChange: (String) -> Unit,
    onOpenFilters: () -> Unit,
    onClearMood: () -> Unit,
    onClearDate: () -> Unit,
    onClearPlace: () -> Unit,
    onClearAll: () -> Unit,
    resultCount: Int?,
    onHeaderMeasured: (Int) -> Unit,
) {
    val colors = PhotoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onHeaderMeasured(it.size.height) },
    ) {
        if (!tripScoped) {
            Text(
                text = stringResource(R.string.home_title),
                style = PhotoType.largeTitle,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (resultCount == null || resultCount == 0) {
                    stringResource(R.string.home_subtitle)
                } else {
                    pluralStringResource(R.plurals.entry_count, resultCount, resultCount)
                },
                style = PhotoType.bodySecondary,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(16.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SearchField(
                query = filter.query,
                onQueryChange = onQueryChange,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            FilterButton(activeCount = filter.activeCount, onClick = onOpenFilters)
        }
        if (filter.isActive) {
            Spacer(Modifier.height(10.dp))
            ActiveFilterChips(
                filter = filter,
                onClearMood = onClearMood,
                onClearDate = onClearDate,
                onClearPlace = onClearPlace,
                onClearAll = onClearAll,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** هيكل تحميل هادئ بدل دائرة انتظار. */
@Composable
private fun SkeletonGrid() {
    val colors = PhotoTheme.colors
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeleton-alpha",
    )
    Column(Modifier.fillMaxWidth()) {
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(Radius.card))
                            .background(colors.fill.copy(alpha = alpha)),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** زر إضافة عائم، يهبط بزنبرك عند الظهور. */
@Composable
private fun AddEntryFab(onClick: () -> Unit) {
    val colors = PhotoTheme.colors
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier
            .size(58.dp)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = colors.primary.copy(alpha = 0.5f),
                spotColor = colors.primary.copy(alpha = 0.6f),
            ),
    ) {
        Pressable(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
            shape = CircleShape,
            pressedScale = 0.9f,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add_entry_short),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
