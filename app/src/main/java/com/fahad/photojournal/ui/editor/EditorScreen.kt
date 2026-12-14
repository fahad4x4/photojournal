package com.fahad.photojournal.ui.editor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil.compose.AsyncImage
import com.fahad.photojournal.R
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.ui.components.ConfirmDialog
import com.fahad.photojournal.ui.components.DateStepper
import com.fahad.photojournal.ui.trips.TripPickerRow
import com.fahad.photojournal.ui.trips.TripPickerSheet
import com.fahad.photojournal.ui.components.FieldLabel
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.MoodPicker
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.PhotoTextField
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import java.io.File

/** إضافة/تعديل ذكرى: صور، عنوان، ملاحظة، مزاج، تاريخ. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    onDone: () -> Unit,
    onBack: () -> Unit,
    onPickOnMap: (latitude: Double?, longitude: Double?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = PhotoTheme.colors
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current

    var showSourceSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showTripPicker by remember { mutableStateOf(false) }
    var createTripForEntry by remember { mutableStateOf(false) }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locationSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    /**
     * الإذن حالة متغيّرة لا قيمة محسوبة مرة واحدة: كانت القيمة الثابتة تجعل
     * «موقعي الحالي» يعيد نافذة الشرح إلى الأبد حتى بعد منح الإذن.
     */
    var hasLocationPermission by remember { mutableStateOf(locationGranted(context)) }

    fun refreshPermission() {
        hasLocationPermission = locationGranted(context)
    }

    /** العودة من إعدادات النظام بعد منح الإذن يجب أن تُرى فوراً. */
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshPermission() }

    // الإذن يُطلب عند الحاجة فقط: بعد شرح السبب، وعند اختيار "موقعي الحالي"
    val requestLocationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshPermission()
        if (granted) viewModel.fetchCurrentLocation() else viewModel.onLocationPermissionDenied()
    }

    val pickPhotos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS),
    ) { uris -> viewModel.addPhotos(uris) }

    val takePicture = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = cameraFile
        cameraFile = null
        if (success && file != null) viewModel.addCapturedPhoto(file) else file?.let(viewModel::discardCapture)
    }

    LaunchedEffect(state.saved) {
        if (state.saved) {
            viewModel.deleteRemovedPhotos()
            onDone()
        }
    }

    // خروج بلا حفظ مع تغييرات: نسأل مرة واحدة، ولا نُخفي حواراً عن طريق الخطأ
    BackHandler(enabled = state.dirty && !state.saved && !state.saving) {
        showDiscardDialog = true
    }

    fun leave() {
        if (state.dirty && !state.saved) {
            showDiscardDialog = true
        } else {
            // ذكرى جديدة فارغة: صورٌ أُضيفت ثم أُلغيت لا تبقى يتيمة خلفها
            if (!state.isEditing) viewModel.discardSessionPhotos()
            onBack()
        }
    }

    fun openCamera() {
        val file = viewModel.newCaptureFile()
        cameraFile = file
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        runCatching {
            com.fahad.photojournal.ui.lock.SystemFlow.guard { takePicture.launch(uri) }
        }.onFailure {
            com.fahad.photojournal.ui.lock.SystemFlow.end()
            viewModel.discardCapture(file)
        }
    }

    PhotoScreen(
        title = stringResource(
            if (state.isEditing) R.string.editor_title_edit else R.string.editor_title_new,
        ),
        progress = 0f,
        titleAlwaysVisible = true,
        modifier = modifier,
        onBack = ::leave,
        actions = {
            Pressable(
                onClick = viewModel::save,
                enabled = !state.saving,
                shape = RoundedCornerShape(Radius.pill),
                pressedScale = 0.94f,
            ) {
                Text(
                    text = if (state.saving) stringResource(R.string.saving) else stringResource(R.string.save),
                    style = PhotoType.headline,
                    color = if (state.saving) colors.textTertiary else colors.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        },
    ) {
        LazyColumn(
            // imePadding ضروري مع edge-to-edge: "adjustResize" لا يُقلّص النافذة بعد Android 15،
            // فبدونه يختفي مؤشّر الكتابة تحت لوحة المفاتيح.
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInset + TopBarHeight + 14.dp,
                bottom = bottomSpace + 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column {
                    FieldLabel(stringResource(R.string.photos_label))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(items = state.photos, key = { it }) { path ->
                            PhotoTile(
                                path = path,
                                onRemove = { viewModel.removePhoto(path) },
                            )
                        }
                        if (state.canAddMorePhotos) {
                            item {
                                AddPhotoTile(
                                    importing = state.importing,
                                    onAdd = { showSourceSheet = true },
                                )
                            }
                        }
                    }
                    if (!state.canAddMorePhotos) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.photo_limit),
                            style = PhotoType.footnote,
                            color = colors.textTertiary,
                        )
                    }
                }
            }

            item {
                Column {
                    FieldLabel(stringResource(R.string.title_label))
                    PhotoTextField(
                        value = state.title,
                        onValueChange = viewModel::onTitleChange,
                        hint = stringResource(R.string.title_hint),
                        isError = state.needContent,
                    )
                }
            }

            item {
                Column {
                    FieldLabel(stringResource(R.string.note_label), optional = true)
                    PhotoTextField(
                        value = state.note,
                        onValueChange = viewModel::onNoteChange,
                        hint = stringResource(R.string.note_hint),
                        singleLine = false,
                        minHeight = 120.dp,
                    )
                }
            }

            item {
                Column {
                    FieldLabel(stringResource(R.string.mood_label))
                    MoodPicker(selected = state.mood, onSelect = viewModel::onMoodChange)
                }
            }

            item {
                Column {
                    FieldLabel(stringResource(R.string.location_label), optional = true)
                    LocationSection(
                        state = state,
                        onAdd = { showLocationSheet = true },
                        onChange = { showLocationSheet = true },
                        onRemove = viewModel::clearLocation,
                    )
                }
            }

            item {
                Column {
                    FieldLabel(stringResource(R.string.trip_pick), optional = true)
                    TripPickerRow(
                        title = state.tripTitle ?: stringResource(R.string.scope_general),
                        auto = state.tripAuto,
                        onClick = { showTripPicker = true },
                    )
                }
            }

            item {
                Column {
                    FieldLabel(stringResource(R.string.date_label))
                    DateStepper(date = state.date, onDateChange = viewModel::onDateChange)
                }
            }

            if (state.needContent) {
                item {
                    MessageText(
                        text = stringResource(R.string.error_need_content),
                        isError = true,
                    )
                }
            }
            if (state.photoError) {
                item {
                    MessageText(text = stringResource(R.string.error_photo), isError = true)
                }
            }
            if (state.saveError) {
                item {
                    MessageText(text = stringResource(R.string.error_save), isError = true)
                }
            }
        }
    }

    if (showSourceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSourceSheet = false },
            sheetState = sheetState,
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
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                Text(
                    text = stringResource(R.string.add_photo),
                    style = PhotoType.sectionTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
                SourceRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = stringResource(R.string.photo_from_gallery),
                ) {
                    showSourceSheet = false
                    com.fahad.photojournal.ui.lock.SystemFlow.guard {
                        pickPhotos.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                }
                SourceRow(
                    icon = Icons.Rounded.CameraAlt,
                    label = stringResource(R.string.photo_from_camera),
                ) {
                    showSourceSheet = false
                    runCatching { openCamera() }.onFailure {
                        // جهاز بلا تطبيق كاميرا: رسالة صريحة بدل زر لا يفعل شيئاً
                        Toast.makeText(context, R.string.camera_unavailable, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    if (showTripPicker) {
        TripPickerSheet(
            trips = state.trips,
            selectedTripId = state.tripId,
            onPick = { id: Long? ->
                viewModel.onTripChange(id)
                showTripPicker = false
            },
            onCreateNew = {
                showTripPicker = false
                createTripForEntry = true
            },
            onDismiss = { showTripPicker = false },
        )
    }

    if (createTripForEntry) {
        com.fahad.photojournal.ui.trips.TripEditorSheet(
            trip = null,
            startDate = state.date,
            endDate = state.date,
            onDismiss = { createTripForEntry = false },
            onCreated = { id -> viewModel.onTripCreated(id) },
        )
    }

    if (showLocationSheet) {
        LocationSheet(
            state = state,
            onDismiss = { showLocationSheet = false },
            onCurrentLocation = {
                showLocationSheet = false
                if (hasLocationPermission) {
                    viewModel.fetchCurrentLocation()
                } else {
                    showPermissionRationale = true
                }
            },
            onPickOnMap = {
                showLocationSheet = false
                onPickOnMap(state.latitude, state.longitude)
            },
            onPlaceQueryChange = viewModel::onPlaceQueryChange,
            onSelectPlace = { place ->
                viewModel.setLocation(place.latitude, place.longitude, place.label)
                showLocationSheet = false
            },
            sheetState = locationSheetState,
        )
    }

    if (showPermissionRationale) {
        ConfirmDialog(
            title = stringResource(R.string.location_permission_title),
            message = stringResource(R.string.location_permission_body),
            confirmLabel = stringResource(R.string.continue_label),
            destructive = false,
            onConfirm = {
                showPermissionRationale = false
                com.fahad.photojournal.ui.lock.SystemFlow.guard {
                    requestLocationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            },
            onDismiss = { showPermissionRationale = false },
        )
    }

    if (showDiscardDialog) {
        ConfirmDialog(
            title = stringResource(R.string.editor_discard_title),
            message = stringResource(R.string.editor_discard_body),
            confirmLabel = stringResource(R.string.editor_discard_confirm),
            destructive = true,
            onConfirm = {
                showDiscardDialog = false
                viewModel.discardSessionPhotos()
                onBack()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}

/** الإذن يكفي أن يكون تقريبياً (COARSE): Android 12+ يتيح منح الموقع التقريبي وحده. */
private fun locationGranted(context: Context): Boolean =
    listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

@Composable
private fun PhotoTile(path: String, onRemove: () -> Unit) {
    val context = LocalContext.current
    val colors = PhotoTheme.colors
    val file = remember(path) { PhotoFiles.previewOf(context, path) }
    Box(
        Modifier
            .size(104.dp)
            .clip(RoundedCornerShape(Radius.card))
            .background(colors.fill),
    ) {
        AsyncImage(
            model = file,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Pressable(
            onClick = onRemove,
            shape = CircleShape,
            pressedScale = 0.85f,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .touchTargetPadding(target = 48.dp, visual = 24.dp, top = 4.dp, end = 4.dp),
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.photo_remove),
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * هدف لمس 48dp حول زر صغير مرسوم أصغر: الخلفية الشفافة توسّع الوصول
 * دون تغيير حجم ما تراه العين.
 */
private fun Modifier.touchTargetPadding(
    target: Dp,
    visual: Dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
): Modifier = this.padding(
    start = (target - visual) / 2,
    top = (target - visual) / 2 + top,
    end = (target - visual) / 2 + end,
    bottom = (target - visual) / 2,
)

@Composable
private fun AddPhotoTile(importing: Boolean, onAdd: () -> Unit) {
    val colors = PhotoTheme.colors
    Pressable(
        onClick = onAdd,
        enabled = !importing,
        shape = RoundedCornerShape(Radius.card),
        pressedScale = 0.95f,
        modifier = Modifier.size(104.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(Radius.card))
                .background(colors.fill),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (importing) {
                CircularProgressIndicator(
                    color = colors.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.add_photo),
                    style = PhotoType.footnote,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

/** صف اختيار داخل الورقة السفلية، بأسلوب قائمة iOS. */
@Composable
private fun SourceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.field),
        pressedScale = 0.98f,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.field))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(label, style = PhotoType.body, color = colors.textPrimary)
        }
    }
}

@Composable
private fun MessageText(text: String, isError: Boolean) {
    Text(
        text = text,
        style = PhotoType.caption,
        color = if (isError) androidx.compose.material3.MaterialTheme.colorScheme.error else PhotoTheme.colors.textSecondary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
