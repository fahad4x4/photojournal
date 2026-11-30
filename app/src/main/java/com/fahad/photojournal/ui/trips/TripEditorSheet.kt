package com.fahad.photojournal.ui.trips

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.fahad.photojournal.R
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.ui.components.ConfirmDialog
import com.fahad.photojournal.ui.components.DateStepper
import com.fahad.photojournal.ui.components.FieldLabel
import com.fahad.photojournal.ui.components.PhotoTextField
import com.fahad.photojournal.ui.components.PillButton
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.ToggleSwitch
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates
import java.time.LocalDate

/**
 * إنشاء رحلة أو تعديلها. نفس الورقة للحالتين، والحقول نفسها
 * التي يحتاجها التصدير لاحقاً (سطر إنجليزي، مقدمة، غلاف، مدى زمني).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TripEditorSheet(
    trip: Trip?,
    startDate: LocalDate = LocalDate.now(),
    endDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onCreated: ((Long) -> Unit)? = null,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val colors = PhotoTheme.colors
    val context = LocalContext.current
    val editing = trip != null

    var title by remember { mutableStateOf(trip?.title.orEmpty()) }
    var subtitleEn by remember { mutableStateOf(trip?.subtitleEn.orEmpty()) }
    var intro by remember { mutableStateOf(trip?.intro.orEmpty()) }
    var cover by remember { mutableStateOf(trip?.coverPhotoPath) }
    var start by remember { mutableStateOf(trip?.startDate ?: startDate) }
    var end by remember { mutableStateOf(trip?.endDate ?: endDate) }
    var archived by remember { mutableStateOf(trip?.archived ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val pickCover = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { chosen -> viewModel.pickCover(chosen) { path -> cover = path } }
    }

    val coverFile = remember(cover) { cover?.let { PhotoFiles.previewOf(context, it) } }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(colors.hairline),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(if (editing) R.string.trip_edit_title else R.string.trip_new_title),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 14.dp),
            )

            // الغلاف
            Pressable(
                onClick = { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(Radius.card),
                pressedScale = 0.98f,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.2f)
                        .clip(RoundedCornerShape(Radius.card))
                        .background(colors.fill),
                    contentAlignment = Alignment.Center,
                ) {
                    if (coverFile != null) {
                        AsyncImage(
                            model = coverFile,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = colors.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.trip_cover_pick),
                                style = PhotoType.footnote,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel(stringResource(R.string.trip_name))
            PhotoTextField(
                value = title,
                onValueChange = { title = it },
                hint = stringResource(R.string.trip_name_hint),
            )
            Spacer(Modifier.height(12.dp))
            FieldLabel(stringResource(R.string.trip_subtitle_en), optional = true)
            PhotoTextField(
                value = subtitleEn,
                onValueChange = { subtitleEn = it },
                hint = "Morocco, 2025",
            )
            Spacer(Modifier.height(12.dp))
            FieldLabel(stringResource(R.string.trip_intro), optional = true)
            PhotoTextField(
                value = intro,
                onValueChange = { intro = it },
                hint = stringResource(R.string.trip_intro_hint),
                singleLine = false,
                minHeight = 96.dp,
            )

            Spacer(Modifier.height(16.dp))
            FieldLabel(stringResource(R.string.trip_start))
            DateStepper(date = start, onDateChange = { start = it })
            Spacer(Modifier.height(10.dp))
            FieldLabel(stringResource(R.string.trip_end))
            DateStepper(date = end, onDateChange = { end = it })

            if (start != end) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = Dates.range(minOf(start, end), maxOf(start, end)),
                    style = PhotoType.footnote,
                    color = colors.textTertiary,
                )
            }

            if (editing) {
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.trip_archive),
                            style = PhotoType.body,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = stringResource(R.string.trip_archive_desc),
                            style = PhotoType.footnote,
                            color = colors.textSecondary,
                        )
                    }
                    ToggleSwitch(checked = archived, onCheckedChange = { archived = it })
                }
                Spacer(Modifier.height(10.dp))
                Pressable(
                    onClick = { confirmDelete = true },
                    shape = CircleShape,
                    pressedScale = 0.94f,
                ) {
                    Row(
                        Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.trip_delete),
                            style = PhotoType.footnote,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.trip_delete_desc),
                    style = PhotoType.footnote,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    text = stringResource(R.string.cancel),
                    onClick = onDismiss,
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = stringResource(R.string.save),
                    onClick = {
                        if (editing) {
                            viewModel.update(
                                trip!!.copy(
                                    title = title.trim(),
                                    subtitleEn = subtitleEn.trim().takeIf { it.isNotBlank() },
                                    intro = intro.trim().takeIf { it.isNotBlank() },
                                    coverPhotoPath = cover,
                                    startDate = minOf(start, end),
                                    endDate = maxOf(start, end),
                                    archived = archived,
                                ),
                            )
                        } else {
                            viewModel.create(
                                title = title,
                                subtitleEn = subtitleEn,
                                intro = intro,
                                coverPhotoPath = cover,
                                start = start,
                                end = end,
                                onCreated = onCreated,
                            )
                        }
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.trip_auto_hint),
                style = PhotoType.footnote,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmDelete && trip != null) {
        ConfirmDialog(
            title = stringResource(R.string.trip_delete_confirm),
            message = stringResource(R.string.trip_delete_confirm_body),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                viewModel.delete(trip)
                confirmDelete = false
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
