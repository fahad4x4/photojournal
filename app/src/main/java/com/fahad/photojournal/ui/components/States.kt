package com.fahad.photojournal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius

/** حالة فارغة: أيقونة هادئة، عنوان، شرح، وزر اختياري. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PhotoTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = PhotoType.sectionTitle,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = PhotoType.bodySecondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(22.dp))
            PillButton(text = actionLabel, onClick = onAction)
        }
    }
}

/** بطاقة "قريباً" لشاشات المراحل القادمة — صريحة بدل شاشة فارغة غامضة. */
@Composable
fun ComingSoonCard(
    icon: ImageVector,
    title: String,
    body: String,
    phaseLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = PhotoTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.photo))
            .background(colors.surface)
            .padding(20.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = PhotoType.sectionTitle, color = colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(body, style = PhotoType.bodySecondary, color = colors.textSecondary)
        Spacer(Modifier.height(14.dp))
        Text(
            text = phaseLabel,
            style = PhotoType.footnote,
            color = colors.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .background(colors.primary.copy(alpha = 0.1f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
