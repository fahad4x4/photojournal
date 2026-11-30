package com.fahad.photojournal.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates

/** صف في المحرّر يُظهر النطاق الحالي، مع شارة «تلقائي» إن اختاره التاريخ. */
@Composable
fun TripPickerRow(
    title: String,
    auto: Boolean,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(onClick = onClick, shape = RoundedCornerShape(Radius.field), pressedScale = 0.985f) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.field))
                .background(colors.fill)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Luggage,
                contentDescription = null,
                tint = colors.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = PhotoType.body,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (auto) {
                Text(
                    text = stringResource(R.string.trip_auto_badge),
                    style = PhotoType.footnote,
                    color = colors.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/** اختيار النطاق: العام، أو إحدى الرحلات، أو إنشاء رحلة جديدة فوراً. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TripPickerSheet(
    trips: List<Trip>,
    selectedTripId: Long?,
    onPick: (Long?) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PhotoTheme.colors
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.trip_pick_title),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
            )
            PickerRow(
                title = stringResource(R.string.scope_general),
                subtitle = null,
                selected = selectedTripId == null,
                icon = Icons.Rounded.PhotoLibrary,
                onClick = { onPick(null) },
            )
            Spacer(Modifier.height(8.dp))
            trips.forEach { trip ->
                Spacer(Modifier.height(8.dp))
                PickerRow(
                    title = trip.title,
                    subtitle = Dates.range(trip.startDate, trip.endDate) +
                        if (trip.archived) " · ${stringResource(R.string.trip_archived)}" else "",
                    selected = selectedTripId == trip.id,
                    icon = Icons.Rounded.Luggage,
                    onClick = { onPick(trip.id) },
                )
            }
            Spacer(Modifier.height(12.dp))
            PickerRow(
                title = stringResource(R.string.trip_new),
                subtitle = null,
                selected = false,
                icon = Icons.Rounded.Add,
                onClick = onCreateNew,
            )
        }
    }
}

@Composable
private fun PickerRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    Pressable(onClick = onClick, shape = shape, pressedScale = 0.985f) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (selected) colors.primary.copy(alpha = 0.10f) else colors.fill)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.primary else colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = PhotoType.body,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(text = subtitle, style = PhotoType.footnote, color = colors.textSecondary)
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
