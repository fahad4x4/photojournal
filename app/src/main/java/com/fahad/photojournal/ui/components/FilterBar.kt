package com.fahad.photojournal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.DatePreset
import com.fahad.photojournal.domain.model.EntryFilter
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius

/** تسمية نطاق التاريخ — تُستخدم في الزر والرقاقة. */
@Composable
fun DatePreset.label(): String = stringResource(
    when (this) {
        DatePreset.ALL -> R.string.date_preset_all
        DatePreset.WEEK -> R.string.date_preset_week
        DatePreset.MONTH -> R.string.date_preset_month
        DatePreset.THIS_MONTH -> R.string.date_preset_this_month
        DatePreset.CUSTOM -> R.string.date_preset_custom
    },
)

/** زر التصفية مع شارة عدد صغيرة عندما تكون هناك معايير مفعّلة. */
@Composable
fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    val colors = PhotoTheme.colors
    Box {
        GlassIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = if (activeCount > 0) {
                stringResource(R.string.filter_active_count, activeCount)
            } else {
                stringResource(R.string.filter)
            },
            onClick = onClick,
            background = colors.fill,
        )
        if (activeCount > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .border(1.5.dp, colors.background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeCount.toString(),
                    style = PhotoType.footnote.copy(fontSize = 9.sp),
                    color = androidx.compose.ui.graphics.Color.White,
                )
            }
        }
    }
}

/** رقاقات المعايير المفعّلة، كل واحدة تُزال بلمسة. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveFilterChips(
    filter: EntryFilter,
    onClearMood: () -> Unit,
    onClearDate: () -> Unit,
    onClearPlace: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!filter.isActive) return
    val colors = PhotoTheme.colors

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filter.mood?.let { mood ->
            RemovableChip(
                label = stringResource(mood.labelRes),
                accent = colors.moodColor(mood),
                selected = true,
                onRemove = onClearMood,
            )
        }
        if (filter.preset != DatePreset.ALL) {
            RemovableChip(
                label = filter.preset.label(),
                accent = null,
                selected = true,
                onRemove = onClearDate,
            )
        }
        if (filter.place.isNotBlank()) {
            RemovableChip(
                label = filter.place,
                accent = null,
                selected = true,
                onRemove = onClearPlace,
            )
        }
        Pressable(
            onClick = onClearAll,
            shape = RoundedCornerShape(Radius.pill),
            pressedScale = 0.94f,
        ) {
            Text(
                text = stringResource(R.string.filter_clear_all),
                style = PhotoType.footnote,
                color = colors.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun RemovableChip(
    label: String,
    accent: androidx.compose.ui.graphics.Color?,
    selected: Boolean,
    onRemove: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(
        onClick = onRemove,
        shape = RoundedCornerShape(Radius.pill),
        pressedScale = 0.94f,
        isSelected = selected,
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .background(colors.fill)
                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (accent != null) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(6.dp))
            }
            Text(text = label, style = PhotoType.footnote, color = colors.textPrimary)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.filter_clear),
                tint = colors.textTertiary,
                // الإزالة حشوة إضافية حول الأيقونة حتى تكون مساحة لمسها مريحة
                modifier = Modifier.padding(5.dp).size(12.dp),
            )
        }
    }
}
