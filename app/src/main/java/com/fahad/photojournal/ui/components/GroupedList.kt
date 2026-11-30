package com.fahad.photojournal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.theme.rememberSpring

/**
 * قائمة مجمّعة بأسلوب iOS: عنوان قسم صغير، ثم بطاقة واحدة بصفوف تفصلها خطوط شعر.
 * الزوايا كبيرة، والخلفية سطحية، والصف الأخير بلا فاصل.
 */
@Composable
fun GroupedSection(
    title: String?,
    modifier: Modifier = Modifier,
    footer: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = PhotoTheme.colors
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = PhotoType.footnote,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.card))
                .background(colors.surface),
        ) { content() }
        if (footer != null) {
            Text(
                text = footer,
                style = PhotoType.footnote,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp),
            )
        }
    }
}

/** صف داخل القائمة المجمّعة: أيقونة اختيارية، عنوان، شرح، وقيمة/عنصر في الطرف. */
@Composable
fun GroupedItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = PhotoTheme.colors
    val row: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(text = title, style = PhotoType.bodySecondary, color = colors.textPrimary)
                if (subtitle != null) {
                    Text(text = subtitle, style = PhotoType.footnote, color = colors.textTertiary)
                }
            }
            if (value != null) {
                Text(text = value, style = PhotoType.caption, color = colors.textTertiary)
                Spacer(Modifier.width(6.dp))
            }
            trailing?.invoke()
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (onClick != null) {
        Pressable(
            onClick = onClick,
            shape = RoundedCornerShape(0.dp),
            pressedScale = 1f,
            modifier = modifier.fillMaxWidth(),
        ) { row() }
    } else {
        Box(modifier.fillMaxWidth()) { row() }
    }
}

/** خط فاصل داخل القائمة، يبدأ بعد الأيقونة قليلاً كما في iOS. */
@Composable
fun GroupedDivider(modifier: Modifier = Modifier, leadingInset: Int = 16) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = leadingInset.dp)
            .height(1.dp)
            .background(PhotoTheme.colors.hairline),
    )
}

/**
 * مفتاح تبديل بأسلوب iOS: مسار ملوّن ونقطة بيضاء.
 * نتحرك فيزيائياً (لا يعتمد على RTL) ثم نعكس الاتجاه في العربية لتبدو الحركة طبيعية.
 */
@Composable
fun ToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PhotoTheme.colors
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.textTertiary.copy(alpha = 0.35f),
        animationSpec = rememberSpring(0.28f),
        label = "toggle-track",
    )
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = rememberSpring(0.26f, damping = 0.78f),
        label = "toggle-progress",
    )
    // المسافة = العرض ٥٠ − النقطة ٢٦ − الحشو ٢×٢
    val travelPx = with(density) { 20.dp.toPx() } * (if (isRtl) -1f else 1f)

    Pressable(
        onClick = { onCheckedChange(!checked) },
        shape = CircleShape,
        pressedScale = 0.94f,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .size(width = 50.dp, height = 30.dp)
                .clip(CircleShape)
                .background(trackColor),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(2.dp)
                    .size(26.dp)
                    .graphicsLayer { translationX = travelPx * progress }
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

/** صف بعنوان وشرح ومفتاح تبديل. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = PhotoType.bodySecondary, color = PhotoTheme.colors.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = PhotoType.footnote, color = PhotoTheme.colors.textTertiary)
            }
        }
        Spacer(Modifier.width(10.dp))
        ToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** ملاحظة صغيرة أسفل قسم أو شاشة. */
@Composable
fun FooterNote(text: String) {
    Text(
        text = text,
        style = PhotoType.footnote,
        color = PhotoTheme.colors.textTertiary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
