package com.fahad.photojournal.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.ui.components.ComingSoonCard
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType

/**
 * شاشات المراحل القادمة. نعرضها صريحة بدل شاشة فارغة غامضة،
 * حتى يعرف المستخدم ما القادم ولا يظن أن شيئاً تعطّل.
 */
@Composable
private fun PhaseScreen(
    titleRes: Int,
    icon: ImageVector,
    bodyRes: Int,
    phase: Int,
) {
    val colors = PhotoTheme.colors
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current

    PhotoScreen(title = stringResource(titleRes), progress = 1f) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = topInset + TopBarHeight + 24.dp,
                )
                .padding(bottom = bottomSpace + 40.dp),
        ) {
            Text(
                text = stringResource(titleRes),
                style = PhotoType.largeTitle,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(18.dp))
            ComingSoonCard(
                icon = icon,
                title = stringResource(R.string.coming_soon),
                body = stringResource(bodyRes),
                phaseLabel = stringResource(R.string.coming_soon_phase, phase),
            )
        }
    }
}

@Composable
fun SettingsScreen() = PhaseScreen(
    titleRes = R.string.tab_settings,
    icon = Icons.Rounded.Settings,
    bodyRes = R.string.settings_soon,
    phase = 5,
)
