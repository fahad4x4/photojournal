package com.fahad.photojournal.ui.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahad.photojournal.BuildConfig
import com.fahad.photojournal.R
import com.fahad.photojournal.data.settings.AppSettings
import com.fahad.photojournal.data.settings.LockType
import com.fahad.photojournal.data.settings.ThemeMode
import com.fahad.photojournal.ui.components.ConfirmDialog
import com.fahad.photojournal.ui.components.FooterNote
import com.fahad.photojournal.ui.components.GroupedDivider
import com.fahad.photojournal.ui.components.GroupedItem
import com.fahad.photojournal.ui.components.GroupedSection
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import androidx.compose.material.icons.rounded.MenuBook
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.SwitchRow
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * الإعدادات: المظهر، التذكير اليومي، القفل والخصوصية، والنسخ الاحتياطي.
 * كل التغييرات تُحفظ فوراً في DataStore، بلا زر "حفظ".
 */
@Composable
fun SettingsScreen(
    onSetPin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    // قد تصل null في أول إطار (قبل قراءة DataStore). لا محتوى خاصاً في هذه الشاشة،
    // فنرسمها بالقيم الافتراضية بدل تعليق الرسم.
    val loaded by viewModel.settings.collectAsStateWithLifecycle()
    val settings = loaded ?: AppSettings()
    val colors = PhotoTheme.colors
    val context = LocalContext.current

    // كل التدفّقات النظامية من هذه الشاشة تنتهي عند العودة، فلم يبقَ أي عدّاد محبوس
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        com.fahad.photojournal.ui.lock.SystemFlow.reset()
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current

    var showTimeSheet by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var showLockOptions by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    // إذن الإشعارات (أندرويد ١٣+) يُطلب فقط عند تشغيل التذكير
    val notificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // على أندرويد ١٣+ قد يُعاد granted=false إذا كان الإذن ممنوحاً سابقاً عبر Group —
        // نتحقق من الحالة الفعلية بدل الاعتماد على النتيجة وحدها
        if (granted || NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            viewModel.setReminderEnabled(true)
        } else {
            viewModel.setReminderEnabled(false)
            Toast.makeText(context, R.string.notification_permission_needed, Toast.LENGTH_LONG).show()
        }
    }

    val backupRunning by viewModel.backupRunning.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> uri?.let(viewModel::exportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) {
        pendingRestoreUri = uri
        showRestoreConfirm = true
    } }

    val backupResult by viewModel.backupResult.collectAsStateWithLifecycle()
    LaunchedEffect(backupResult) {
        val event = backupResult ?: return@LaunchedEffect
        val text = when (event) {
            is com.fahad.photojournal.data.backup.BackupRunner.Result.Exported ->
                context.getString(R.string.backup_done, event.count)
            com.fahad.photojournal.data.backup.BackupRunner.Result.ExportFailed ->
                context.getString(R.string.backup_failed)
            is com.fahad.photojournal.data.backup.BackupRunner.Result.Restored ->
                context.getString(R.string.restore_done, event.count)
            com.fahad.photojournal.data.backup.BackupRunner.Result.RestoreFailed ->
                context.getString(R.string.restore_failed)
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        viewModel.consumeBackupResult()
    }

    PhotoScreen(
        title = stringResource(R.string.tab_settings),
        progress = 1f,
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInset + TopBarHeight + 6.dp,
                )
                .padding(bottom = bottomSpace + 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // عند تفعيل القفل بالرمز تُفتح شاشة الإنشاء؛ نُشير لذلك داخل القسم نفسه
            Text(
                text = stringResource(R.string.tab_settings),
                style = PhotoType.largeTitle,
                color = colors.textPrimary,
            )

            // ---------- المظهر ----------
            GroupedSection(title = stringResource(R.string.settings_appearance)) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeOption(
                        label = stringResource(R.string.theme_light),
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        modifier = Modifier.weight(1f),
                    ) { viewModel.setThemeMode(ThemeMode.LIGHT) }
                    ThemeOption(
                        label = stringResource(R.string.theme_dark),
                        selected = settings.themeMode == ThemeMode.DARK,
                        modifier = Modifier.weight(1f),
                    ) { viewModel.setThemeMode(ThemeMode.DARK) }
                    ThemeOption(
                        label = stringResource(R.string.theme_system),
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        modifier = Modifier.weight(1f),
                    ) { viewModel.setThemeMode(ThemeMode.SYSTEM) }
                }
            }

            // ---------- التذكير ----------
            GroupedSection(title = stringResource(R.string.settings_reminder)) {
                SwitchRow(
                    title = stringResource(R.string.settings_reminder),
                    subtitle = stringResource(R.string.settings_reminder_desc),
                    checked = settings.reminderEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            viewModel.setReminderEnabled(false)
                            return@SwitchRow
                        }
                        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationManagerCompat.from(context).areNotificationsEnabled()
                        if (needsPermission) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setReminderEnabled(true)
                        }
                    },
                )
                if (settings.reminderEnabled) {
                    GroupedDivider()
                    GroupedItem(
                        title = stringResource(R.string.settings_reminder_time),
                        icon = Icons.Rounded.Schedule,
                        value = remember(settings.reminderHour, settings.reminderMinute) {
                            com.fahad.photojournal.ui.util.ClockFormat
                                .short(settings.reminderHour, settings.reminderMinute)
                        },
                        onClick = { showTimeSheet = true },
                    )
                }
            }

            // ---------- الخصوصية ----------
            GroupedSection(
                title = stringResource(R.string.settings_privacy),
                footer = stringResource(R.string.settings_local_only),
            ) {
                GroupedItem(
                    title = stringResource(R.string.settings_lock),
                    subtitle = when (settings.lockType) {
                        LockType.NONE -> null
                        LockType.BIOMETRIC -> stringResource(R.string.settings_lock_biometric)
                        LockType.PIN -> stringResource(R.string.settings_lock_pin)
                    },
                    icon = Icons.Rounded.Lock,
                    showChevron = true,
                    onClick = { showLockOptions = true },
                    trailing = {
                        com.fahad.photojournal.ui.components.ToggleSwitch(
                            checked = settings.lockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) showLockOptions = true
                                else viewModel.disableLock()
                            },
                        )
                    },
                )
                if (settings.lockType == LockType.PIN) {
                    GroupedDivider()
                    GroupedItem(
                        title = stringResource(R.string.settings_lock_change_pin),
                        icon = Icons.Rounded.Fingerprint,
                        showChevron = true,
                        onClick = onSetPin,
                    )
                }
                GroupedDivider()
                SwitchRow(
                    title = stringResource(R.string.settings_hide_recents),
                    subtitle = stringResource(R.string.settings_hide_recents_desc),
                    checked = settings.hideInRecents,
                    onCheckedChange = viewModel::setHideInRecents,
                )
            }

            // ---------- البيانات ----------
            GroupedSection(title = stringResource(R.string.settings_data)) {
                GroupedItem(
                    title = stringResource(R.string.export_title),
                    subtitle = stringResource(R.string.export_hint),
                    icon = Icons.Rounded.MenuBook,
                    showChevron = true,
                    onClick = { showExport = true },
                )
                GroupedDivider()
                GroupedItem(
                    title = stringResource(R.string.settings_backup),
                    icon = Icons.Rounded.Backup,
                    showChevron = true,
                    onClick = {
                        if (backupRunning) return@GroupedItem
                        com.fahad.photojournal.ui.lock.SystemFlow.guard {
                            exportLauncher.launch(context.getString(R.string.backup_file_name))
                        }
                    },
                )
                GroupedDivider()
                GroupedItem(
                    title = stringResource(R.string.settings_restore),
                    icon = Icons.Rounded.Restore,
                    showChevron = true,
                    onClick = {
                        if (backupRunning) return@GroupedItem
                        com.fahad.photojournal.ui.lock.SystemFlow.guard {
                            importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                        }
                    },
                )
                if (backupRunning) {
                    GroupedDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = colors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.backup_running),
                            style = PhotoType.footnote,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            // ---------- حول ----------
            GroupedSection(title = stringResource(R.string.settings_about)) {
                GroupedItem(
                    title = stringResource(R.string.app_name),
                    subtitle = stringResource(
                        R.string.settings_version,
                        BuildConfig.VERSION_NAME,
                    ),
                    icon = Icons.Rounded.DarkMode,
                )
                GroupedDivider()
                FooterNote(stringResource(R.string.settings_local_only))
            }

            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = PhotoType.footnote,
                color = colors.textTertiary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showExport) {
        com.fahad.photojournal.ui.export.ExportSheet(onDismiss = { showExport = false })
    }

    if (showTimeSheet) {
        com.fahad.photojournal.ui.components.TimePickerSheet(
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
            onConfirm = { hour, minute ->
                showTimeSheet = false
                viewModel.setReminderTime(hour, minute)
            },
            onDismiss = { showTimeSheet = false },
        )
    }

    if (showLockOptions) {
        LockOptionsSheet(
            current = settings.lockType,
            canBiometric = com.fahad.photojournal.ui.lock.biometricAvailable(context),
            onPickBiometric = {
                showLockOptions = false
                viewModel.setLockType(LockType.BIOMETRIC)
            },
            onPickPin = {
                showLockOptions = false
                onSetPin()
            },
            onTurnOff = {
                showLockOptions = false
                viewModel.disableLock()
            },
            onDismiss = { showLockOptions = false },
        )
    }

    if (showRestoreConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.restore_confirm_title),
            message = stringResource(R.string.restore_confirm_body),
            confirmLabel = stringResource(R.string.settings_restore),
            destructive = true,
            onConfirm = {
                showRestoreConfirm = false
                pendingRestoreUri?.let(viewModel::importBackup)
                pendingRestoreUri = null
            },
            onDismiss = {
                // كان الإلغاء يترك النافذة مفتوحة بلا ملف، فتُعطَّل الاستعادة حتى مغادرة الشاشة
                showRestoreConfirm = false
                pendingRestoreUri = null
            },
        )
    }
}

/** ثلث شريحة الاختيار في المظهر. */
@Composable
private fun ThemeOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.field),
        pressedScale = 0.96f,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.field))
                .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.fill)
                .then(
                    if (selected) {
                        Modifier.border(1.5.dp, colors.primary, RoundedCornerShape(Radius.field))
                    } else {
                        Modifier
                    },
                )
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = PhotoType.caption,
                color = if (selected) colors.textPrimary else colors.textSecondary,
            )
        }
    }
}

/** تنسيق موحّد للساعة (يُستخدم أيضاً في التذكير). */
val SettingsTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("ar"))

/**
 * اختيار طريقة القفل. نعرض الخيارين دائماً حتى يستطيع المستخدم
 * أن يختار رمزاً احتياطياً ولو كانت البصمة متاحة.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LockOptionsSheet(
    current: LockType,
    canBiometric: Boolean,
    onPickBiometric: () -> Unit,
    onPickPin: () -> Unit,
    onTurnOff: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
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
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(
                text = stringResource(R.string.settings_lock),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            if (canBiometric) {
                GroupedItem(
                    title = stringResource(R.string.settings_lock_biometric),
                    icon = Icons.Rounded.Fingerprint,
                    value = if (current == LockType.BIOMETRIC) "✓" else null,
                    onClick = onPickBiometric,
                )
                Spacer(Modifier.height(8.dp))
            }
            GroupedItem(
                title = stringResource(R.string.settings_lock_pin),
                icon = Icons.Rounded.Lock,
                value = if (current == LockType.PIN) "✓" else null,
                onClick = onPickPin,
            )
            if (current != LockType.NONE) {
                Spacer(Modifier.height(8.dp))
                GroupedItem(
                    title = stringResource(R.string.lock_turn_off),
                    icon = Icons.Rounded.Lock,
                    onClick = onTurnOff,
                )
            }
        }
    }
}
