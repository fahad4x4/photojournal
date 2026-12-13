package com.fahad.photojournal.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.rememberSpring

/**
 * ارتفاع الشريط العلوي المضغوط (بعد شريط الحالة).
 * ٤٨ = حدّ اللمس الأدنى في Material؛ بأقل من ذلك يُقصّ زر الرجوع عند تفعيل
 * `minimumInteractiveComponentSize` في Pressable.
 */
val TopBarHeight: Dp = 48.dp

/** المساحة المحجوزة أسفل الشاشة (شريط التبويبات + شريط النظام). */
val LocalBottomSpace = staticCompositionLocalOf { 0.dp }

/**
 * هيكل شاشة بأسلوب iOS:
 * - العنوان الكبير داخل المحتوى يتقلّص مع التمرير، ويظهر عنوان صغير في شريط شبه شفاف.
 * - تلاشي عند حافة التمرير بدل خط فاصل حاد.
 * - زر عائم يُحسب ارتفاعه من المساحة السفلية المحجوزة.
 */
@Composable
fun PhotoScreen(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    /** عنوان ثابت في الشريط (لشاشات النماذج التي لا تحتوي عنواناً كبيراً). */
    titleAlwaysVisible: Boolean = false,
    /** زر رجوع داخل دائرة زجاجية (للشاشات التي تبدأ بصورة كبيرة). */
    glassBack: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    floatingAction: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = PhotoTheme.colors
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val clamped = progress.coerceIn(0f, 1f)
    val titleAlpha by animateFloatAsState(
        targetValue = if (titleAlwaysVisible) 1f else ((clamped - 0.55f) / 0.45f).coerceIn(0f, 1f),
        animationSpec = rememberSpring(0.2f),
        label = "top-title-alpha",
    )

    Box(modifier.fillMaxSize().background(colors.background)) {
        content()

        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(topInset + TopBarHeight)
                    .background(colors.barBackground.copy(alpha = 0.92f * clamped)),
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(top = topInset, start = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                            onClick = onBack,
                            background = if (glassBack) colors.surface.copy(alpha = 0.72f) else Color.Transparent,
                        )
                    }
                    Box(
                        Modifier.weight(1f).padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            style = PhotoType.navTitle,
                            color = colors.textPrimary,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.alpha(titleAlpha),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }
            // تلاشي الحافة: يربط المحتوى بالشريط بدل خط فاصل
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.barBackground.copy(alpha = 0.5f * clamped), Color.Transparent),
                        ),
                    ),
            )
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = LocalBottomSpace.current + 18.dp),
            content = floatingAction,
        )
    }
}

/** زر أيقونة دائري — عنصر iOS المعتاد في أشرطة التنقل. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PhotoTheme.colors.textPrimary,
    background: Color = PhotoTheme.colors.fill.copy(alpha = 0.75f),
) {
    Pressable(
        onClick = onClick,
        shape = CircleShape,
        pressedScale = 0.9f,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(background),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
