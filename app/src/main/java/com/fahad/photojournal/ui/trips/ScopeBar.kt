package com.fahad.photojournal.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.UnfoldMore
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType

/**
 * رقاقة النطاق: تُظهر أين أنت الآن («العام» أو رحلة)، وتفتح المنتقي.
 * وجودها على الخريطة والتقويم والإحصاء يمنع الحيرة: هذه الأرقام لأي رحلة؟
 */
@Composable
fun ScopeBar(
    tripId: Long?,
    trips: List<Trip>,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PhotoTheme.colors
    var picking by remember { mutableStateOf(false) }
    val title = trips.firstOrNull { it.id == tripId }?.title
        ?: stringResource(R.string.scope_general)

    Pressable(onClick = { picking = true }, shape = CircleShape, pressedScale = 0.95f, modifier = modifier) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(colors.surface.copy(alpha = 0.96f))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (tripId == null) Icons.Rounded.Luggage else Icons.Rounded.Luggage,
                contentDescription = null,
                tint = if (tripId == null) colors.textSecondary else colors.primary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = PhotoType.footnote,
                color = if (tripId == null) colors.textSecondary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(
                    // اسم الرحلة الطويل لا يزحف على الشاشة
                    androidx.compose.ui.unit.Dp(150f),
                ),
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.UnfoldMore,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(15.dp),
            )
        }
    }

    if (picking) {
        Box(Modifier) {
            TripPickerSheet(
                trips = trips,
                selectedTripId = tripId,
                onPick = { id ->
                    onSelect(id)
                    picking = false
                },
                onCreateNew = { picking = false },
                onDismiss = { picking = false },
            )
        }
    }
}
