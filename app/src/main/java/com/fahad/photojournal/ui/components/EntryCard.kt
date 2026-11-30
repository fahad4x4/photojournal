package com.fahad.photojournal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fahad.photojournal.data.media.PhotoFiles
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates

/**
 * بطاقة ذكرى في الشبكة: صورة، تدرّج داكن في الأسفل للقراءة،
 * العنوان والتاريخ والمزاج. الصورة المصغّرة تُحمّل كسولاً (Coil).
 */
@Composable
fun EntryCard(
    entry: Entry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = PhotoTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    val preview = remember(entry.photoPaths) {
        entry.photoPaths.firstOrNull()?.let { PhotoFiles.previewOf(context, it) }
    }

    Pressable(
        onClick = onClick,
        shape = shape,
        pressedScale = 0.972f,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(shape)
                .background(colors.fill),
        ) {
            if (preview != null) {
                AsyncImage(
                    model = preview,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // ذكرى بلا صورة: خلفية بلون المزاج وأيقونة خفيفة
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.moodColor(entry.mood).copy(alpha = 0.32f),
                                    colors.moodColor(entry.mood).copy(alpha = 0.08f),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = colors.textPrimary.copy(alpha = 0.35f),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // تدرّج سفلي: يضمن وضوح النص فوق أي صورة
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.68f),
                        ),
                    ),
            )

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            ) {
                Text(
                    text = entry.title,
                    style = PhotoType.caption.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.size(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.moodColor(entry.mood)),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = Dates.relative(entry.date),
                        style = PhotoType.footnote,
                        color = Color.White.copy(alpha = 0.86f),
                    )
                    if (entry.hasPhotos && entry.photoPaths.size > 1) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "• ${entry.photoPaths.size}",
                            style = PhotoType.footnote,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}
