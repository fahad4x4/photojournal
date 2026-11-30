package com.fahad.photojournal.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fahad.photojournal.R
import com.fahad.photojournal.ui.components.PillButton
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import kotlinx.coroutines.launch

/**
 * إنشاء رمز الدخول: خطوتان (إدخال ثم تأكيد) بلا أي نص ظاهر،
 * ثم يُحفظ كبصمة مشفّرة (PBKDF2) في DataStore.
 */
@Composable
fun SetPinScreen(
    onDone: () -> Unit,
    onCancel: () -> Unit,
    savePin: suspend (String) -> Unit,
) {
    val colors = PhotoTheme.colors
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf<String?>(null) }
    var current by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val title = if (first == null) {
        stringResource(R.string.lock_set_pin_title)
    } else {
        stringResource(R.string.lock_confirm_pin_title)
    }
    val body = if (first == null) {
        stringResource(R.string.lock_set_pin_body)
    } else {
        stringResource(R.string.lock_subtitle)
    }
    val shortError = stringResource(R.string.lock_pin_short)
    val mismatchError = stringResource(R.string.lock_pin_mismatch)

    fun commit(pin: String) {
        if (pin.length < 4) {
            error = shortError
            current = ""
            return
        }
        val pending = first
        if (pending == null) {
            first = pin
            current = ""
            error = null
            return
        }
        if (pending != pin) {
            error = mismatchError
            first = null
            current = ""
            return
        }
        scope.launch {
            saving = true
            savePin(pin)
            saving = false
            onDone()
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
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            Pressable(onClick = onCancel, shape = CircleShape, pressedScale = 0.9f) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = PhotoType.headline,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }

        Spacer(Modifier.weight(0.5f))
        Box(
            Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.primary, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = PhotoType.sectionTitle, color = colors.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = body,
            style = PhotoType.bodySecondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(maxOf(4, current.length)) { index ->
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (index < current.length) colors.primary else colors.hairline),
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
        PinPad(
            onDigit = { digit ->
                if (current.length < 8) {
                    current += digit
                    error = null
                    if (current.length >= 4) commit(current)
                }
            },
            onDelete = { current = current.dropLast(1) },
        )

        Spacer(Modifier.weight(0.6f))
        PillButton(
            text = stringResource(R.string.lock_unlock),
            onClick = { commit(current) },
            enabled = current.length >= 4 && !saving,
            modifier = Modifier.fillMaxWidth(),
            fillWidth = true,
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PinPad(onDigit: (String) -> Unit, onDelete: () -> Unit) {
    val colors = PhotoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { digit ->
                    PinKey(label = digit) { onDigit(digit) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Spacer(Modifier.size(72.dp))
            PinKey(label = "0") { onDigit("0") }
            PinKey(label = "⌫", small = true, onClick = onDelete)
        }
    }
}

@Composable
private fun PinKey(label: String, small: Boolean = false, onClick: () -> Unit) {
    val colors = PhotoTheme.colors
    Pressable(onClick = onClick, shape = CircleShape, pressedScale = 0.9f) {
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = if (small) PhotoType.headline else PhotoType.number,
                color = colors.textSecondary,
            )
        }
    }
}

