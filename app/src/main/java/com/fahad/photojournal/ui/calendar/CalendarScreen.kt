package com.fahad.photojournal.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PhotoCamera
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fahad.photojournal.R
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.stats.CalendarDay
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.theme.rememberSpring
import com.fahad.photojournal.ui.util.Dates
import com.fahad.photojournal.ui.util.dayNumber
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** أسماء الأيام بالعربية، ابتداءً من الأحد كما هو معتاد في المنطقة. */
private val WEEKDAYS = listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")

private val MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("ar"))

/**
 * التقويم الشهري: شبكة أيام، كل يوم سُجّلت فيه ذكرى يظهر بصورته المصغّرة.
 * الضغط على اليوم يفتح لوحة بذكرياته.
 */
@Composable
fun CalendarScreen(
    onOpenEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = PhotoTheme.colors
    val context = LocalContext.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current
    // «اليوم» مُراقَب لا محسوباً مرة واحدة: كان التاريخ يبقى جامداً عبر منتصف الليل
    val today by androidx.compose.runtime.produceState(initialValue = LocalDate.now()) {
        com.fahad.photojournal.domain.time.todayFlow().collect { value = it }
    }

    // اتجاه الحركة يتبع اتجاه التنقّل (يمين↔يسار) فيبقى المعنى المكاني صحيحاً
    var forward by remember { mutableStateOf(true) }
    var shownMonth by remember { mutableStateOf(state.month) }
    if (state.month != shownMonth) shownMonth = state.month

    val tripsViewModel: com.fahad.photojournal.ui.trips.TripsViewModel =
        androidx.hilt.navigation.compose.hiltViewModel()
    val trips by tripsViewModel.cards.collectAsStateWithLifecycle()
    val tripId by viewModel.tripId.collectAsStateWithLifecycle()

    PhotoScreen(
        title = stringResource(R.string.tab_calendar),
        progress = 1f,
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = topInset + TopBarHeight)
                .padding(bottom = bottomSpace)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.tab_calendar),
                style = PhotoType.largeTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(Modifier.height(8.dp))
            com.fahad.photojournal.ui.trips.ScopeBar(
                tripId = tripId,
                trips = trips.map { it.trip },
                onSelect = viewModel::selectTrip,
            )
            Spacer(Modifier.height(10.dp))
            MonthHeader(
                month = state.month,
                entryCount = state.monthEntryCount,
                onPrevious = {
                    forward = false
                    viewModel.previousMonth()
                },
                onNext = {
                    forward = true
                    viewModel.nextMonth()
                },
                onToday = viewModel::goToToday,
            )

            Spacer(Modifier.height(12.dp))
            WeekdayHeader()

            val slideSpec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(
                durationMillis = 300,
                easing = com.fahad.photojournal.ui.theme.PhotoMotion.StandardEasing,
            )
            AnimatedContent(
                targetState = state.month,
                transitionSpec = {
                    val direction = if (forward) 1 else -1
                    (slideInHorizontally(slideSpec) { width -> direction * width / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally(slideSpec) { width -> -direction * width / 3 } + fadeOut())
                },
                label = "month",
            ) { month ->
                MonthGrid(
                    days = state.days,
                    today = today,
                    selectedDate = state.selectedDate,
                    month = month,
                    onSelect = viewModel::selectDate,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.calendar_hint),
                style = PhotoType.footnote,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 4.dp),
            )

            Spacer(Modifier.weight(1f))
            AnimatedVisibility(
                visible = state.selectedDate != null && state.selectedEntries.isNotEmpty(),
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
            ) {
                SelectedDayPanel(
                    date = state.selectedDate,
                    entries = state.selectedEntries,
                    onOpen = onOpenEntry,
                    onClose = viewModel::dismissSelection,
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    entryCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = month.format(MONTH_FORMAT),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
            )
            Text(
                text = pluralStringResource(R.plurals.calendar_month_entries, entryCount, entryCount),
                style = PhotoType.footnote,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Pressable(
            onClick = onToday,
            shape = RoundedCornerShape(Radius.pill),
            pressedScale = 0.94f,
        ) {
            Text(
                text = stringResource(R.string.calendar_today),
                style = PhotoType.footnote,
                color = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        CircleArrow(Icons.Rounded.ChevronRight, stringResource(R.string.calendar_prev_month), onPrevious)
        Spacer(Modifier.width(4.dp))
        CircleArrow(Icons.Rounded.ChevronLeft, stringResource(R.string.calendar_next_month), onNext)
    }
}

@Composable
private fun CircleArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(onClick = onClick, shape = CircleShape, pressedScale = 0.88f) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = description, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun WeekdayHeader() {
    val colors = PhotoTheme.colors
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        WEEKDAYS.forEach { day ->
            Text(
                text = day,
                style = PhotoType.footnote,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthGrid(
    days: List<CalendarDay>,
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        userScrollEnabled = false,
    ) {
        items(days, key = { it.date.toEpochDay() }) { day ->
            DayCell(
                day = day,
                isToday = day.date == today,
                isSelected = day.date == selectedDate,
                onClick = { if (day.inCurrentMonth && day.hasEntry) onSelect(day.date) },
            )
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val context = LocalContext.current
    val shape = RoundedCornerShape(Radius.chip)
    val cover = remember(day.coverPath) {
        day.coverPath?.let { PhotoFiles.previewOf(context, it) }
    }
    val borderColor = when {
        isSelected -> colors.primary
        isToday -> colors.primary.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Pressable(
        onClick = onClick,
        enabled = day.inCurrentMonth,
        shape = shape,
        pressedScale = 0.94f,
        modifier = Modifier.aspectRatio(0.86f),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    when {
                        !day.inCurrentMonth -> Color.Transparent
                        day.hasEntry -> colors.fill
                        else -> colors.fill.copy(alpha = 0.45f)
                    },
                )
                .border(if (isToday || isSelected) 1.5.dp else 0.dp, borderColor, shape),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent, Color.Black.copy(alpha = 0.28f)),
                            ),
                        ),
                )
            } else if (day.hasEntry && day.mood != null) {
                // ذكرى بلا صورة: تبقى العلامة بلون المزاج
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.moodColor(day.mood)),
                )
            }

            Text(
                text = Dates.dayNumber(day.date),
                style = PhotoType.footnote,
                color = when {
                    !day.inCurrentMonth -> colors.textTertiary.copy(alpha = 0.35f)
                    cover != null -> Color.White
                    isToday || isSelected -> colors.primary
                    else -> colors.textSecondary
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp),
            )
        }
    }
}

/** لوحة اليوم المختار: قائمة مصغّرة بذكرياته. */
@Composable
private fun SelectedDayPanel(
    date: LocalDate?,
    entries: List<Entry>,
    onOpen: (Long) -> Unit,
    onClose: () -> Unit,
) {
    if (date == null) return
    val colors = PhotoTheme.colors
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.card))
            .background(colors.surface)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Dates.full(date),
                style = PhotoType.caption,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            Pressable(onClick = onClose, shape = CircleShape, pressedScale = 0.88f) {
                Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        entries.take(3).forEach { entry ->
            Pressable(
                onClick = { onOpen(entry.id) },
                shape = RoundedCornerShape(Radius.field),
                pressedScale = 0.98f,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.fill),
                    ) {
                        val photo = entry.photoPaths.firstOrNull()
                        if (photo != null) {
                            AsyncImage(
                                model = remember(photo) { PhotoFiles.previewOf(context, photo) },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            // ذكرى بلا صورة: لون المزاج بدل مربّع فارغ
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(colors.moodColor(entry.mood).copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = colors.moodColor(entry.mood),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = PhotoType.bodySecondary,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
                                color = colors.textTertiary,
                            )
                        }
                    }
                }
            }
        }
    }
}
