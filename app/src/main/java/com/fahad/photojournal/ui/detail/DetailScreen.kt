package com.fahad.photojournal.ui.detail

import android.widget.Toast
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.ui.components.ConfirmDialog
import com.fahad.photojournal.ui.components.EmptyState
import com.fahad.photojournal.ui.components.GlassIconButton
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates
import com.fahad.photojournal.ui.util.openInMaps
import com.fahad.photojournal.ui.util.shareEntry
import java.io.File

/** عرض ذكرى: صور كبيرة، التاريخ، المزاج، النص، ومشاركة/تعديل/حذف. */
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(deleted) {
        if (deleted) {
            // تأكيد قصير يبقى ظاهراً بعد الرجوع، حتى لا يبدو الاختفاء مفاجئاً
            Toast.makeText(context, R.string.deleted_toast, Toast.LENGTH_SHORT).show()
            onBack()
        }
    }

    when (val current = state) {
        DetailUiState.Loading -> PhotoScreen(
            title = "",
            progress = 0f,
            modifier = modifier,
            onBack = onBack,
        ) {}

        DetailUiState.NotFound -> PhotoScreen(
            title = stringResource(R.string.detail_not_found),
            progress = 1f,
            modifier = modifier,
            onBack = onBack,
        ) {
            Box(Modifier.fillMaxSize().padding(top = 120.dp)) {
                EmptyState(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = stringResource(R.string.detail_not_found),
                    body = stringResource(R.string.empty_body),
                )
            }
        }

        is DetailUiState.Ready -> DetailContent(
            entry = current.entry,
            onBack = onBack,
            onEdit = { onEdit(current.entry.id) },
            onDelete = viewModel::deleteEntry,
            modifier = modifier,
        )
    }
}

@Composable
private fun DetailContent(
    entry: Entry,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier,
) {
    val colors = PhotoTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    val bottomSpace = LocalBottomSpace.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroHeight = (screenHeight * 0.52f).coerceAtLeast(320.dp)

    var heroPx by remember { mutableIntStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val progress by remember {
        derivedStateOf {
            if (heroPx <= 0) 0f else (scroll.value.toFloat() / heroPx).coerceIn(0f, 1f)
        }
    }
    val glassBackground = colors.surface.copy(alpha = 0.72f)

    PhotoScreen(
        title = entry.title,
        progress = progress,
        modifier = modifier,
        onBack = onBack,
        glassBack = true,
        actions = {
            GlassIconButton(
                icon = Icons.Rounded.IosShare,
                contentDescription = stringResource(R.string.share_entry),
                onClick = { shareEntry(context, entry) },
                background = glassBackground,
            )
            GlassIconButton(
                icon = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.edit),
                onClick = onEdit,
                background = glassBackground,
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .background(colors.fill)
                    .onGloballyPositioned { heroPx = it.size.height },
            ) {
                if (entry.hasPhotos) {
                    val pagerState = rememberPagerState(pageCount = { entry.photoPaths.size })
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val path = entry.photoPaths.getOrNull(page)
                        if (path != null) {
                            AsyncImage(
                                model = remember(path) { File(path) },
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    if (entry.photoPaths.size > 1) {
                        // عدّاد الصور: النقاط وحدها لا تخبرك أين أنت من المجموعة
                        Text(
                            text = stringResource(
                                R.string.photo_of,
                                pagerState.currentPage + 1,
                                entry.photoPaths.size,
                            ),
                            style = PhotoType.footnote,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 14.dp)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                        Row(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 44.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            repeat(entry.photoPaths.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    Modifier
                                        .size(if (active) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color.White else Color.White.copy(alpha = 0.5f),
                                        ),
                                )
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }

                // تدرّج لربط الصورة بالخلفية بدل حدّ حاد
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(heroHeight * 0.35f)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, colors.background)),
                        ),
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = bottomSpace + 40.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoodPill(entry)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = Dates.full(entry.date),
                        style = PhotoType.caption,
                        color = colors.textSecondary,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = entry.title,
                    style = PhotoType.largeTitle.copy(fontSize = 30.sp, lineHeight = 38.sp),
                    color = colors.textPrimary,
                )

                if (entry.hasLocation) {
                    Spacer(Modifier.height(12.dp))
                    Pressable(
                        onClick = {
                            openInMaps(
                                context = context,
                                latitude = entry.latitude ?: return@Pressable,
                                longitude = entry.longitude ?: return@Pressable,
                                label = entry.locationName,
                            )
                        },
                        shape = RoundedCornerShape(Radius.pill),
                        pressedScale = 0.96f,
                    ) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(colors.fill)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = entry.locationName
                                    ?: stringResource(R.string.location_none),
                                style = PhotoType.caption,
                                color = colors.textPrimary,
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.location_open_maps),
                                tint = colors.textTertiary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                if (entry.note.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.detail_no_note),
                        style = PhotoType.body,
                        color = colors.textTertiary,
                    )
                } else {
                    Text(
                        text = entry.note,
                        style = PhotoType.body,
                        color = colors.textSecondary,
                    )
                }

                Spacer(Modifier.height(34.dp))
                // فعل مدمّر: منفصل في الأسفل، بلون الخطأ، ولا يُنفَّذ إلا بعد تأكيد
                Pressable(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDeleteDialog = true
                    },
                    shape = RoundedCornerShape(Radius.card),
                    pressedScale = 0.98f,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.card))
                            .background(colors.surface)
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.delete_entry),
                            style = PhotoType.bodySecondary,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.delete_title),
            message = stringResource(R.string.delete_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun MoodPill(entry: Entry) {
    val colors = PhotoTheme.colors
    val accent = colors.moodColor(entry.mood)
    Row(
        Modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(entry.mood.labelRes),
            style = PhotoType.caption,
            color = colors.textPrimary,
        )
    }
}
