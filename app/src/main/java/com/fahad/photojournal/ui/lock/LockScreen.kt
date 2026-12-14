package com.fahad.photojournal.ui.lock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.fahad.photojournal.ui.components.PillButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.fahad.photojournal.R
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.rememberSpring
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * شاشة قفل بالرمز. لا تعرض أي محتوى من الذكريات،
 * ومنع لقطة الشاشة يُدار من النشاط (FLAG_SECURE).
 */
@Composable
fun PinLockScreen(
    useBiometric: Boolean,
    subtitle: String,
    errorText: String?,
    verifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit,
    onUseBiometric: () -> Unit,
) {
    val colors = PhotoTheme.colors
    val haptic = LocalHapticFeedback.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val shake by animateFloatAsState(
        targetValue = if (error != null) 1f else 0f,
        animationSpec = rememberSpring(0.25f, damping = 0.35f),
        label = "lock-shake",
    )

    fun submit(value: String) {
        if (checking || value.length < 4) return
        scope.launch {
            checking = true
            val ok = verifyPin(value)
            checking = false
            if (ok) {
                onUnlocked()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                error = errorText
                pin = ""
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(WindowInsets.statusBars.asPaddingValues())
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))

        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.lock_title),
            style = PhotoType.sectionTitle,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = PhotoType.bodySecondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(26.dp))
        // نقاط الرمز: تتلون بالتدريج مع كل رقم
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .graphicsLayer { translationX = shake * 10f * (if (shake > 0.5f) -1f else 1f) }
                .padding(vertical = 4.dp),
        ) {
            repeat(maxOf(4, pin.length)) { index ->
                val filled = index < pin.length
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (filled) colors.primary else colors.hairline),
                )
            }
        }

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = error.orEmpty(),
                style = PhotoType.footnote,
                color = androidx.compose.material3.MaterialTheme.colorScheme.error,
            )
        }

        Spacer(Modifier.height(26.dp))
        NumberPad(
            onDigit = { digit ->
                if (pin.length < 8) {
                    pin += digit
                    error = null
                }
            },
            onDelete = { pin = pin.dropLast(1) },
            onBiometric = if (useBiometric) onUseBiometric else null,
        )

        Spacer(Modifier.height(18.dp))
        // إرسال بزر صريح: الإرسال التلقائي عند الرقم الرابع كان يجعل أي رمز أطول من ٤ مستحيلاً
        PillButton(
            text = stringResource(R.string.lock_unlock),
            onClick = { submit(pin) },
            enabled = pin.length >= 4 && !checking,
            modifier = Modifier.fillMaxWidth(),
            fillWidth = true,
        )

        Spacer(Modifier.weight(1f))
    }
}

/** لوحة أرقام بأسلوب iOS: دوائر كبيرة ومسافات مريحة. */
@Composable
private fun NumberPad(
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onBiometric: (() -> Unit)?,
) {
    val colors = PhotoTheme.colors
    val haptic = LocalHapticFeedback.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { digit ->
                    PadKey(label = digit) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDigit(digit)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBiometric != null) {
                PadKey(onClick = onBiometric) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = stringResource(R.string.lock_use_biometric),
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                Spacer(Modifier.size(72.dp))
            }
            PadKey(label = "0", onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDigit("0")
            })
            PadKey(onClick = onDelete) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(R.string.lock_delete),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun PadKey(label: String, onClick: () -> Unit) {
    PadKeySurface(onClick) {
        Text(text = label, style = PhotoType.number, color = PhotoTheme.colors.textPrimary)
    }
}

@Composable
private fun PadKey(onClick: () -> Unit, content: @Composable () -> Unit) {
    PadKeySurface(onClick, content)
}

@Composable
private fun PadKeySurface(onClick: () -> Unit, content: @Composable () -> Unit) {
    val colors = PhotoTheme.colors
    Pressable(onClick = onClick, shape = CircleShape, pressedScale = 0.9f) {
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/**
 * شاشة قفل بالبصمة: بلا لوحة أرقام، وزرّ إعادة محاولة صريح إن فشلت أو أُلغيت.
 */
@Composable
fun BiometricLockScreen(
    canAuthenticate: Boolean,
    onUnlock: () -> Unit,
    onTryAgain: () -> Unit,
    onUsePin: (() -> Unit)? = null,
) {
    val colors = PhotoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(WindowInsets.statusBars.asPaddingValues())
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.9f))
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.lock_title),
            style = PhotoType.sectionTitle,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(
                if (canAuthenticate) R.string.biometric_subtitle else R.string.biometric_unavailable,
            ),
            style = PhotoType.bodySecondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))
        PillButton(text = stringResource(R.string.biometric_title), onClick = onTryAgain)
        if (onUsePin != null) {
            Spacer(Modifier.height(10.dp))
            Pressable(onClick = onUsePin, shape = CircleShape, pressedScale = 0.94f) {
                Text(
                    text = stringResource(R.string.settings_lock_pin),
                    style = PhotoType.caption,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

/** يفتح نافذة البصمة مرة واحدة عند ظهور القفل، ويحاول مجدداً عند الضغط على زر البصمة. */
@Composable
fun BiometricEffect(enabled: Boolean, attempt: Int, onSuccess: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(enabled, attempt) {
        if (!enabled) return@LaunchedEffect
        delay(220)
        val activity = context as? FragmentActivity ?: return@LaunchedEffect
        promptBiometric(
            activity = activity,
            title = context.getString(R.string.biometric_title),
            subtitle = context.getString(R.string.biometric_subtitle),
        ) { ok -> if (ok) onSuccess() }
    }
}
