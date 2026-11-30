package com.fahad.photojournal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius

/**
 * تأكيد بأسلوب iOS: نستخدمه فقط للأفعال المدمّرة التي لا رجعة فيها.
 * اللون الأحمر للزر المؤكِّد، والافتراضي (إلغاء) بلا تمييز.
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = stringResource(R.string.delete),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    val colors = PhotoTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radius.photo),
        containerColor = colors.surface,
        title = {
            Text(title, style = PhotoType.headline, color = colors.textPrimary)
        },
        text = {
            Column {
                Text(message, style = PhotoType.bodySecondary, color = colors.textSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    style = PhotoType.headline,
                    color = if (destructive) MaterialTheme.colorScheme.error else colors.primary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = PhotoType.headline,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        },
    )
}

/**
 * منتقي وقت بألوان التطبيق: قرص كبير واضح، وأزرار تأكيد بأسلوب الأزرار الدائرية.
 * يُعرض في لوحة سفلية حتى لا يقطع السياق.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TimePickerSheet(
    hour: Int,
    minute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val state = androidx.compose.material3.rememberTimePickerState(
        initialHour = hour,
        initialMinute = minute,
        is24Hour = false,
    )

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        dragHandle = {
            androidx.compose.foundation.layout.Box(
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.settings_reminder_time),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 8.dp),
            )
            androidx.compose.material3.TimePicker(
                state = state,
                colors = androidx.compose.material3.TimePickerDefaults.colors(
                    clockDialColor = colors.fill,
                    clockDialSelectedContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                    clockDialUnselectedContentColor = colors.textPrimary,
                    selectorColor = colors.primary,
                    containerColor = colors.surface,
                    periodSelectorBorderColor = colors.hairline,
                    periodSelectorSelectedContainerColor = colors.primary.copy(alpha = 0.14f),
                    periodSelectorUnselectedContainerColor = colors.fill,
                    periodSelectorSelectedContentColor = colors.primary,
                    periodSelectorUnselectedContentColor = colors.textSecondary,
                    timeSelectorSelectedContainerColor = colors.primary.copy(alpha = 0.14f),
                    timeSelectorUnselectedContainerColor = colors.fill,
                    timeSelectorSelectedContentColor = colors.primary,
                    timeSelectorUnselectedContentColor = colors.textSecondary,
                ),
            )
            Spacer(Modifier.height(12.dp))
            PillButton(
                text = stringResource(R.string.save),
                onClick = { onConfirm(state.hour, state.minute) },
                modifier = Modifier.fillMaxWidth(),
                fillWidth = true,
            )
        }
    }
}
