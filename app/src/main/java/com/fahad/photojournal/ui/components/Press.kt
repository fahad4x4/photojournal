package com.fahad.photojournal.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.rememberSpring

/**
 * ضغطة بأسلوب iOS: استجابة فورية على لحظة اللمس (وليس على الإفلات)،
 * تصغير بسيط بزنبرك، وطبقة تعتيم خفيفة بدل الـ ripple.
 */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    pressedScale: Float = 0.965f,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scaleSpec = rememberSpring<Float>(response = 0.28f, damping = 0.8f)
    val fadeSpec = rememberSpring<Float>(response = 0.2f)

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = scaleSpec,
        label = "press-scale",
    )
    val highlight by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = fadeSpec,
        label = "press-highlight",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.shape = shape
                clip = true
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
    ) {
        content()
        if (highlight > 0.01f) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(PhotoTheme.colors.textPrimary.copy(alpha = 0.07f * highlight)),
            )
        }
    }
}

/** شكل موحّد للبطاقات. */
val CardShape: Shape = RoundedCornerShape(com.fahad.photojournal.ui.theme.Radius.card)
