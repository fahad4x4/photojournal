package com.fahad.photojournal.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahad.photojournal.R
import com.fahad.photojournal.data.settings.AppSettings
import com.fahad.photojournal.data.settings.LockType
import com.fahad.photojournal.data.settings.ThemeMode
import com.fahad.photojournal.ui.lock.BiometricEffect
import com.fahad.photojournal.ui.lock.BiometricLockScreen
import com.fahad.photojournal.ui.lock.PinLockScreen
import com.fahad.photojournal.ui.lock.SystemFlow
import com.fahad.photojournal.ui.lock.SetPinScreen
import com.fahad.photojournal.ui.lock.biometricAvailable
import com.fahad.photojournal.ui.settings.SettingsViewModel
import com.fahad.photojournal.ui.theme.PhotoJournalTheme
import kotlinx.coroutines.delay

/**
 * بوابة التطبيق:
 * - تُطبّق المظهر المختار من الإعدادات (نظام/فاتح/داكن).
 * - تضع شاشة القفل قبل أي محتوى، وتُقفل من جديد عند مغادرة التطبيق.
 * - تُخفي معاينة «التطبيقات الأخيرة» عبر FLAG_SECURE (وعلى شاشة القفل دائماً).
 * - تُظهر شاشة إنشاء الرمز كطبقة عليا حتى لو كان التطبيق مفتوحاً لحظة التفعيل.
 */
@Composable
fun PhotoJournalApp(vm: SettingsViewModel = hiltViewModel()) {
    val loaded by vm.settings.collectAsStateWithLifecycle()
    // القيم الافتراضية للقراءة فقط؛ الرسم محجوب حتى تصل القراءة الحقيقية (loaded != null)
    val settings = loaded ?: AppSettings()
    val context = LocalContext.current
    val activity = context as? Activity

    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // يبدأ مقفلاً دائماً: القيمة السابقة كانت تُشتق من الإعدادات قبل قراءتها،
    // فيظهر إطار من الذكريات لمن فعّل القفل قبل أن تُقرأ الإعدادات.
    var unlocked by remember { mutableStateOf(false) }
    var settingPin by remember { mutableStateOf(false) }
    var biometricAttempt by remember { mutableStateOf(0) }
    var pinBiometricAttempt by remember { mutableStateOf(0) }
    var usePinInstead by remember { mutableStateOf(false) }
    /** الرمز أُنشئ للتو من داخل التطبيق: لا نُقفل على صاحبه فوراً. */
    var pinJustCreated by remember { mutableStateOf(false) }
    // الاستثناء مؤقت: لو تأخّر وصول الإعدادات يُلغى وحده، فلا يبقى منفذاً لقفل لاحق.
    LaunchedEffect(pinJustCreated) {
        if (pinJustCreated) {
            delay(2_000)
            pinJustCreated = false
        }
    }
    val hasPin by vm.hasPin.collectAsStateWithLifecycle()

    // إعادة القفل عند مغادرة التطبيق، وإلغاء القفل عند إطفائه من الإعدادات
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, settings.lockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    // منتقي الملفات/الكاميرا/نافذة الإذن لا تُعدّ مغادرة
                    if (settings.lockEnabled && !SystemFlow.isActive) {
                        unlocked = false
                        usePinInstead = false
                    }
                }
                Lifecycle.Event.ON_RESUME -> SystemFlow.reset()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    /**
     * لا نفتح التطبيق عند تغيّر نوع القفل: كان الانتقال من رمز إلى بصمة يفتحه بلا مصادقة.
     * الإغلاق يُلغى فقط عند إيقاف القفل تماماً، وأي تفعيل جديد يبدأ مقفلاً.
     */
    LaunchedEffect(settings.lockType, loaded) {
        // لا نحسم شيئاً قبل وصول الإعدادات الحقيقية: القيمة الافتراضية «بلا قفل»
        // كانت تفتح التطبيق في أول تركيب ثم تُغلق فوراً (إطار محتوى مكشوف).
        if (loaded == null) return@LaunchedEffect
        when {
            !settings.lockEnabled -> unlocked = true
            // فعّل الرمز الآن: صاحبه أمامنا، ولا معنى لطلبه بعد ثانية
            pinJustCreated -> {
                pinJustCreated = false
                unlocked = true
            }
            else -> {
                unlocked = false
                usePinInstead = settings.lockType == LockType.PIN
            }
        }
    }

    /**
     * الحماية من التقاط الشاشة.
     * النظام يأخذ صورة المعاينة في لحظة مغادرة التطبيق، قبل أن يصل إطار جديد إلى الشاشة —
     * ولذلك لا يكفي إضافة العلم عند الخروج. نُبقيه ما دام الإعداد مفعّلاً (أو التطبيق مقفلاً)
     * حتى تكون معاينة «التطبيقات الأخيرة» فارغة دائماً. الثمن: تُمنع لقطات الشاشة أيضاً.
     */
    val secure = loaded == null || settings.hideInRecents || !unlocked
    DisposableEffect(secure) {
        val window = activity?.window
        if (secure) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose { }
    }

    PhotoJournalTheme(darkTheme = dark) {
        Box(Modifier.fillMaxSize().background(if (dark) Color.Black else Color.White)) {
            if (loaded == null) {
                // لا محتوى قبل قراءة الإعدادات: الإطار الأول كان قد يكشف الذكريات قبل القفل
                Box(Modifier.fillMaxSize())
            } else if (unlocked || !settings.lockEnabled) {
                PhotoJournalRoot(onRequestSetPin = { settingPin = true })
            } else {
                when (settings.lockType) {
                    LockType.BIOMETRIC -> {
                        if (usePinInstead) {
                            PinLockScreen(
                                useBiometric = biometricAvailable(context),
                                subtitle = context.getString(R.string.lock_subtitle),
                                errorText = context.getString(R.string.lock_pin_wrong),
                                verifyPin = { pin -> vm.verifyPin(pin) },
                                onUnlocked = { unlocked = true },
                                onUseBiometric = { usePinInstead = false },
                            )
                        } else {
                            BiometricEffect(enabled = true, attempt = biometricAttempt) { unlocked = true }
                            BiometricLockScreen(
                                canAuthenticate = biometricAvailable(context),
                                onUnlock = { unlocked = true },
                                onTryAgain = { biometricAttempt++ },
                                onUsePin = if (hasPin) {
                                    { usePinInstead = true }
                                } else {
                                    null
                                },
                            )
                        }
                    }

                    else -> PinLockScreen(
                        useBiometric = biometricAvailable(context),
                        subtitle = context.getString(R.string.lock_subtitle),
                        errorText = context.getString(R.string.lock_pin_wrong),
                        verifyPin = { pin -> vm.verifyPin(pin) },
                        onUnlocked = { unlocked = true },
                        // كان المفتاح ميتاً في وضع الرمز: يغيّر علماً لا يُقرأ إلا في وضع البصمة
                        onUseBiometric = { pinBiometricAttempt++ },
                    )
                }
            }

            // اختصار البصمة من وضع الرمز: نافذة نظام مستقلة عن شاشة القفل
            if (pinBiometricAttempt > 0) {
                BiometricEffect(enabled = true, attempt = pinBiometricAttempt) { unlocked = true }
            }

            // شاشة إنشاء الرمز تظهر فوق كل شيء (لحظة تفعيل القفل من الإعدادات)
            AnimatedVisibility(
                visible = settingPin,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                Box(Modifier.fillMaxSize().background(photoThemeSurface())) {
                    SetPinScreen(
                        onDone = {
                            settingPin = false
                            pinJustCreated = true
                            unlocked = true
                        },
                        onCancel = { settingPin = false },
                        savePin = { pin -> vm.savePin(pin) },
                    )
                }
            }
        }
    }
}

@Composable
private fun photoThemeSurface(): Color =
    com.fahad.photojournal.ui.theme.PhotoTheme.colors.background
