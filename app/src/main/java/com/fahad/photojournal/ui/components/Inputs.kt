package com.fahad.photojournal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Mood
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates
import java.time.LocalDate

/** حقل بحث بأسلوب iOS: خلفية ممتلئة، زوايا ناعمة، وأيقونة رقيقة. */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PhotoTheme.colors
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = PhotoType.bodySecondary.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.primary),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    // ارتفاع أدنى لا ارتفاع ثابت: لا تُقطع الأسطر العربية المكبّرة
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(Radius.field))
                    .background(colors.fill)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = PhotoType.bodySecondary,
                            color = colors.textTertiary,
                        )
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    Pressable(
                        onClick = { onQueryChange("") },
                        shape = CircleShape,
                        pressedScale = 0.85f,
                    ) {
                        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.search_clear),
                                tint = colors.textTertiary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        },
    )
}

/** حقل نص كبير بخلفية ممتلئة وخط عناوين صغير فوقه. */
@Composable
fun PhotoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = 48.dp,
    isError: Boolean = false,
) {
    val colors = PhotoTheme.colors
    val shape = RoundedCornerShape(Radius.field)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = PhotoType.body.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.primary),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight)
                    .clip(shape)
                    .background(colors.fill)
                    .then(
                        if (isError) {
                            Modifier.border(1.5.dp, androidx.compose.material3.MaterialTheme.colorScheme.error, shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (value.isEmpty()) {
                    Text(text = hint, style = PhotoType.body, color = colors.textTertiary)
                }
                inner()
            }
        },
    )
}

/** عنوان قسم صغير بأسلوب القوائم المجمّعة. */
@Composable
fun FieldLabel(text: String, optional: Boolean = false, modifier: Modifier = Modifier) {
    Row(modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text = text, style = PhotoType.caption, color = PhotoTheme.colors.textSecondary)
        if (optional) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.note_optional),
                style = PhotoType.footnote,
                color = PhotoTheme.colors.textTertiary,
            )
        }
    }
}

/**
 * منتقي المزاج: رقاقات ملوّنة تتوسّع تلقائياً مع تغيّر حجم الشاشة أو الخط.
 * اللون يأتي من الثيم، فيبقى متّسقاً في الوضعين الفاتح والداكن.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodPicker(
    selected: Mood,
    onSelect: (Mood) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PhotoTheme.colors
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Mood.entries.forEach { mood ->
            val isSelected = mood == selected
            val accent = colors.moodColor(mood)
            Pressable(
                onClick = { onSelect(mood) },
                shape = RoundedCornerShape(Radius.chip),
                pressedScale = 0.94f,
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(Radius.chip))
                        .background(if (isSelected) accent.copy(alpha = 0.16f) else colors.fill)
                        .then(
                            if (isSelected) Modifier.border(1.5.dp, accent, RoundedCornerShape(Radius.chip))
                            else Modifier,
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(mood.labelRes),
                        style = PhotoType.caption,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                    )
                }
            }
        }
    }
}

/** مُبدّل التاريخ: سهمان للتنقّل يوماً بيوم، ورقاقة "اليوم". */
@Composable
fun DateStepper(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PhotoTheme.colors
    val today = LocalDate.now()
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.field))
            .background(colors.fill)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = stringResource(R.string.day_before),
            onClick = { onDateChange(date.minusDays(1)) },
            background = androidx.compose.ui.graphics.Color.Transparent,
        )
        // الضغط على التاريخ يفتح منتقياً كاملاً: التنقّل يوماً بيوم وحده يستنزف الصبر
        Pressable(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(Radius.field),
            pressedScale = 0.98f,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = Dates.full(date),
                style = PhotoType.body,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
        }
        if (date != today) {
            Pressable(
                onClick = { onDateChange(today) },
                shape = RoundedCornerShape(Radius.pill),
                pressedScale = 0.92f,
            ) {
                Text(
                    text = stringResource(R.string.today),
                    style = PhotoType.footnote,
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(colors.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        GlassIconButton(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = stringResource(R.string.day_after),
            onClick = { onDateChange(date.plusDays(1)) },
            background = androidx.compose.ui.graphics.Color.Transparent,
        )
    }

    if (showPicker) {
        DatePickerSheet(
            initial = date,
            onConfirm = { picked ->
                showPicker = false
                onDateChange(picked)
            },
            onDismiss = { showPicker = false },
        )
    }
}

/** زر رئيسي بشكل كبسولة، بأسلوب iOS. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    /** يمدّ الخلفية على عرض الحاوية (للأزرار الرئيسية في الأوراق السفلية). */
    fillWidth: Boolean = false,
) {
    val colors = PhotoTheme.colors
    val background = if (filled) colors.primary else colors.fill
    val content = if (filled) androidx.compose.ui.graphics.Color.White else colors.textPrimary
    Pressable(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Radius.pill),
        pressedScale = 0.96f,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .clip(RoundedCornerShape(Radius.pill))
                .background(if (enabled) background else background.copy(alpha = 0.45f))
                .padding(horizontal = 22.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = PhotoType.headline,
                color = if (enabled) content else content.copy(alpha = 0.6f),
            )
        }
    }
}

/** صف داخل قائمة مجمّعة (يُستخدم في الإعدادات والإحصائيات لاحقاً). */
@Composable
fun GroupedRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = PhotoTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = PhotoType.bodySecondary, color = colors.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = PhotoType.footnote, color = colors.textTertiary)
            }
        }
        trailing?.invoke()
    }
}
