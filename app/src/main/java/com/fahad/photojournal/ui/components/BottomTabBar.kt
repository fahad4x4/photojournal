package com.fahad.photojournal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahad.photojournal.ui.navigation.AppTabs
import com.fahad.photojournal.ui.navigation.TabSpec
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.theme.rememberSpring

/**
 * شريط تبويبات زجاجي: خلفية شبه شفافة + تدرّج تلاشٍ فوقه بدل حدّ حاد،
 * والمحتوى (حتى الخريطة) يمرّ تحته. التحديد يغيّر اللون ويرفع الأيقونة بزنبرك قصير.
 */
@Composable
fun BottomTabBar(
    selectedRoute: String?,
    onSelect: (TabSpec) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<TabSpec> = AppTabs,
) {
    val colors = PhotoTheme.colors
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val haptic = LocalHapticFeedback.current

    Column(modifier.fillMaxWidth()) {
        // تلاشي قبل الشريط حتى تبقى التسميات مقروءة فوق أي محتوى (خصوصاً الخريطة)
        Box(
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, colors.barBackground.copy(alpha = 0.9f)),
                    ),
                ),
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.barBackground.copy(alpha = 0.96f))
                .padding(bottom = navInset)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEach { tab ->
                val selected = tab.route == selectedRoute
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.primary else colors.textTertiary,
                    animationSpec = rememberSpring(0.3f),
                    label = "tab-tint",
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.94f,
                    animationSpec = rememberSpring(0.3f, damping = 0.75f),
                    label = "tab-scale",
                )
                Pressable(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(tab)
                    },
                    shape = RoundedCornerShape(Radius.chip),
                    pressedScale = 0.92f,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = PhotoType.footnote.copy(fontSize = 10.sp),
                            color = tint,
                        )
                    }
                }
            }
        }
    }
}
