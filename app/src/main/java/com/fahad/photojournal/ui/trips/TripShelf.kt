package com.fahad.photojournal.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fahad.photojournal.R
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates

/**
 * رفّ الرحلات: بطاقة «العام» الدائمة، ثم الرحلات بأغلفتها، ثم بطاقة إنشاء رحلة.
 * الأفقي هو الأنسب هنا: الرفّ ليس قائمة تُدار، بل أرفف تُقلَّب بالعين.
 */
@Composable
fun TripShelf(
    cards: List<TripCard>,
    generalCount: Int,
    selectedTripId: Long?,
    onSelect: (Long?) -> Unit,
    onCreateTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.shelf_title),
                style = PhotoType.sectionTitle,
                color = PhotoTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            val active = cards.count { !it.trip.archived && it.count > 0 }
            if (active > 0) {
                Text(
                    text = pluralStringResource(R.plurals.trip_count, active, active),
                    style = PhotoType.footnote,
                    color = PhotoTheme.colors.textTertiary,
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "general") {
                ShelfCard(
                    title = stringResource(R.string.scope_general),
                    subtitle = Dates.relative(java.time.LocalDate.now()),
                    count = generalCount,
                    coverPath = null,
                    selected = selectedTripId == null,
                    onClick = { onSelect(null) },
                    placeholderIcon = Icons.Rounded.PhotoLibrary,
                )
            }
            items(items = cards, key = { it.trip.id }) { card ->
                ShelfCard(
                    title = card.trip.title,
                    subtitle = Dates.range(card.trip.startDate, card.trip.endDate),
                    count = card.count,
                    coverPath = card.trip.coverPhotoPath,
                    selected = selectedTripId == card.trip.id,
                    onClick = { onSelect(card.trip.id) },
                    archived = card.trip.archived,
                )
            }
            item(key = "new") {
                NewTripCard(onClick = onCreateTrip)
            }
        }
    }
}

@Composable
private fun ShelfCard(
    title: String,
    subtitle: String,
    count: Int,
    coverPath: String?,
    selected: Boolean,
    onClick: () -> Unit,
    archived: Boolean = false,
    placeholderIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Luggage,
) {
    val context = LocalContext.current
    val colors = PhotoTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    val cover = remember(coverPath) {
        coverPath?.let { PhotoFiles.previewOf(context, it) }
    }

    Pressable(onClick = onClick, shape = shape, pressedScale = 0.96f) {
        Box(
            Modifier
                .width(208.dp)
                .aspectRatio(1.28f)
                .clip(shape)
                .background(colors.fill),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(colors.primary.copy(alpha = 0.16f), colors.secondary.copy(alpha = 0.16f)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = placeholderIcon,
                        contentDescription = null,
                        tint = colors.primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            // تدرّج للقراءة فوق أي صورة
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.72f),
                        ),
                    ),
            )

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Text(
                    text = title,
                    style = PhotoType.headline,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (count == 0) subtitle else "$count · $subtitle",
                        style = PhotoType.footnote,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }

            if (archived) {
                Text(
                    text = stringResource(R.string.trip_archived),
                    style = PhotoType.footnote,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            if (selected) {
                // إطار رقيق فقط: الغلاف يبقى نظيفاً، والاختيار يُقرأ فوراً
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(2.dp, colors.primary, shape),
                )
            }
        }
    }
}

@Composable
private fun NewTripCard(onClick: () -> Unit) {
    val colors = PhotoTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    Pressable(onClick = onClick, shape = shape, pressedScale = 0.96f) {
        Box(
            Modifier
                .width(208.dp)
                .aspectRatio(1.28f)
                .clip(shape)
                .background(colors.fill.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.trip_new),
                    style = PhotoType.footnote,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

/**
 * رأس الرحلة داخل المفكرة: غلاف كبير + كيكر «رحلة» + عنوان + سطر إنجليزي مائل،
 * ثم أزرار التعديل والتصدير والعودة إلى العام.
 */
@Composable
fun TripHeader(
    trip: Trip,
    count: Int,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onBackToGeneral: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = PhotoTheme.colors
    val shape = RoundedCornerShape(Radius.photo)
    val cover = remember(trip.coverPhotoPath) {
        trip.coverPhotoPath?.let { PhotoFiles.previewOf(context, it) }
    }

    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.32f)
                .clip(shape)
                .background(colors.fill),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = trip.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.25f to Color.Black.copy(alpha = 0.12f),
                            1f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                Text(
                    text = stringResource(R.string.trip_kicker),
                    style = PhotoType.footnote,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = trip.title,
                    style = PhotoType.sectionTitle,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                trip.subtitleEn?.let { subtitle ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = PhotoType.footnote.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                        color = Color.White.copy(alpha = 0.86f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${Dates.range(trip.startDate, trip.endDate)} · $count",
                    style = PhotoType.footnote,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction(
                text = stringResource(R.string.trip_edit),
                icon = Icons.Rounded.Edit,
                onClick = onEdit,
            )
            SmallAction(
                text = stringResource(R.string.export_action),
                icon = Icons.Rounded.IosShare,
                onClick = onExport,
            )
            SmallAction(
                text = stringResource(R.string.scope_general),
                icon = Icons.Rounded.PhotoLibrary,
                onClick = onBackToGeneral,
            )
        }
    }
}

@Composable
private fun SmallAction(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val colors = PhotoTheme.colors
    Pressable(onClick = onClick, shape = CircleShape, pressedScale = 0.94f) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(colors.fill)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = text, style = PhotoType.footnote, color = colors.textPrimary)
        }
    }
}
