package com.fahad.photojournal.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.DatePreset
import com.fahad.photojournal.domain.model.EntryFilter
import com.fahad.photojournal.domain.model.Mood
import com.fahad.photojournal.ui.components.DateStepper
import com.fahad.photojournal.ui.components.FieldLabel
import com.fahad.photojournal.ui.components.PillButton
import com.fahad.photojournal.ui.components.PhotoTextField
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.label
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import java.time.LocalDate

/**
 * ورقة التصفية: مزاج، تاريخ، مكان.
 * التغييرات تُطبَّق فوراً على القائمة خلف الورقة — لا زر "تطبيق"،
 * و"تم" فقط لإغلاقها (مبدأ الوكالة: المستخدم يرى النتيجة مباشرة).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    filter: EntryFilter,
    onMoodChange: (Mood?) -> Unit,
    onPresetChange: (DatePreset) -> Unit,
    onCustomFromChange: (LocalDate) -> Unit,
    onCustomToChange: (LocalDate) -> Unit,
    onPlaceChange: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
) {
    val colors = PhotoTheme.colors

    ModalBottomSheet(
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
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.filter_title),
                    style = PhotoType.sectionTitle,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.weight(1f))
                if (filter.isActive) {
                    Pressable(
                        onClick = onClearAll,
                        shape = RoundedCornerShape(Radius.pill),
                        pressedScale = 0.94f,
                    ) {
                        Text(
                            text = stringResource(R.string.filter_clear_all),
                            style = PhotoType.caption,
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel(stringResource(R.string.filter_mood))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectChip(
                    label = stringResource(R.string.filter_all),
                    selected = filter.mood == null,
                    accent = null,
                    onClick = { onMoodChange(null) },
                )
                Mood.entries.forEach { mood ->
                    SelectChip(
                        label = stringResource(mood.labelRes),
                        selected = filter.mood == mood,
                        accent = colors.moodColor(mood),
                        onClick = { onMoodChange(if (filter.mood == mood) null else mood) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            FieldLabel(stringResource(R.string.filter_date))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DatePreset.entries.forEach { preset ->
                    SelectChip(
                        label = preset.label(),
                        selected = filter.preset == preset,
                        accent = null,
                        onClick = { onPresetChange(preset) },
                    )
                }
            }

            if (filter.preset == DatePreset.CUSTOM) {
                Spacer(Modifier.height(14.dp))
                FieldLabel(stringResource(R.string.range_from))
                DateStepper(date = filter.customFrom, onDateChange = onCustomFromChange)
                Spacer(Modifier.height(10.dp))
                FieldLabel(stringResource(R.string.range_to))
                DateStepper(date = filter.customTo, onDateChange = onCustomToChange)
            }

            Spacer(Modifier.height(20.dp))
            FieldLabel(stringResource(R.string.filter_place))
            PhotoTextField(
                value = filter.place,
                onValueChange = onPlaceChange,
                hint = stringResource(R.string.filter_place_hint),
            )

            Spacer(Modifier.height(22.dp))
            PillButton(
                text = stringResource(R.string.filter_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                fillWidth = true,
            )
        }
    }
}

/** رقاقة اختيار واحدة (مزاج/تاريخ) — ملوّنة عند الاختيار. */
@Composable
private fun SelectChip(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color?,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val tint = accent ?: colors.primary
    Pressable(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.pill),
        pressedScale = 0.94f,
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .background(if (selected) tint.copy(alpha = 0.16f) else colors.fill)
                .then(
                    if (selected) Modifier.border(1.5.dp, tint, RoundedCornerShape(Radius.pill)) else Modifier,
                )
                .padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (accent != null) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = PhotoType.caption,
                color = if (selected) colors.textPrimary else colors.textSecondary,
            )
        }
    }
}
