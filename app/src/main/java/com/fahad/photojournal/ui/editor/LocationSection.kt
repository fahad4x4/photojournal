package com.fahad.photojournal.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.data.location.PlaceSuggestion
import com.fahad.photojournal.ui.components.PhotoTextField
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius

/** قسم الموقع داخل المحرّر: بطاقة عند وجود موقع، وزر إضافة عند غيابه. */
@Composable
fun LocationSection(
    state: EditorUiState,
    onAdd: () -> Unit,
    onChange: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Column {
        when {
            state.locating -> Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.field))
                    .background(colors.fill)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.location_locating),
                        style = PhotoType.bodySecondary,
                        color = colors.textSecondary,
                    )
                }
            }

            state.hasLocation -> LocationCard(
                name = state.locationName,
                latitude = state.latitude,
                longitude = state.longitude,
                onChange = onChange,
                onRemove = onRemove,
            )

            else -> ActionRow(
                icon = Icons.Rounded.Place,
                label = stringResource(R.string.location_add),
                onClick = onAdd,
            )
        }

        if (state.locationError) {
            Text(
                text = stringResource(R.string.location_failed),
                style = PhotoType.footnote,
                color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
            )
        }
        if (state.permissionDenied) {
            Text(
                text = stringResource(R.string.location_permission_denied),
                style = PhotoType.footnote,
                color = colors.textTertiary,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun LocationCard(
    name: String?,
    latitude: Double?,
    longitude: Double?,
    onChange: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val label = name?.takeIf { it.isNotBlank() }
        ?: listOfNotNull(latitude, longitude)
            .takeIf { it.size == 2 }
            ?.joinToString("، ") { String.format(java.util.Locale.US, "%.4f", it) }
        ?: stringResource(R.string.location_none)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.field))
            .background(colors.fill)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Place,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = PhotoType.bodySecondary,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Pressable(
            onClick = onChange,
            shape = RoundedCornerShape(Radius.pill),
            pressedScale = 0.94f,
        ) {
            Text(
                text = stringResource(R.string.location_change),
                style = PhotoType.footnote,
                color = colors.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Pressable(
            onClick = onRemove,
            shape = CircleShape,
            pressedScale = 0.88f,
        ) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.location_remove),
                    tint = colors.textTertiary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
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
                .background(colors.fill)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = PhotoType.bodySecondary, color = colors.textPrimary)
        }
    }
}

/**
 * ورقة إضافة الموقع: ثلاثة طرق — الموقع الحالي، البحث بالاسم، أو الخريطة.
 * البحث يعمل داخل الورقة نفسها بدل فتح شاشة أخرى.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSheet(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onCurrentLocation: () -> Unit,
    onPickOnMap: () -> Unit,
    onPlaceQueryChange: (String) -> Unit,
    onSelectPlace: (PlaceSuggestion) -> Unit,
    sheetState: SheetState,
) {
    val colors = PhotoTheme.colors
    var searchMode by remember { mutableStateOf(false) }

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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.location_add),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )

            if (!searchMode) {
                SheetRow(
                    icon = Icons.Rounded.MyLocation,
                    label = stringResource(R.string.location_current),
                    onClick = onCurrentLocation,
                )
                SheetRow(
                    icon = Icons.Rounded.Search,
                    label = stringResource(R.string.location_search),
                    onClick = { searchMode = true },
                )
                SheetRow(
                    icon = Icons.Rounded.Map,
                    label = stringResource(R.string.location_on_map),
                    onClick = onPickOnMap,
                )
            } else {
                PhotoTextField(
                    value = state.placeQuery,
                    onValueChange = onPlaceQueryChange,
                    hint = stringResource(R.string.place_search_hint),
                )
                Spacer(Modifier.height(8.dp))
                when {
                    state.searchingPlaces -> Row(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = colors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.place_searching),
                            style = PhotoType.caption,
                            color = colors.textTertiary,
                        )
                    }

                    state.placeQuery.isNotBlank() && state.placeResults.isEmpty() -> Text(
                        text = stringResource(R.string.place_no_results),
                        style = PhotoType.caption,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
                    )

                    else -> LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(state.placeResults) { place ->
                            PlaceRow(place = place) { onSelectPlace(place) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    ActionRow(icon = icon, label = label, onClick = onClick)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun PlaceRow(place: PlaceSuggestion, onClick: () -> Unit) {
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
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Place,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = place.label,
                style = PhotoType.bodySecondary,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
