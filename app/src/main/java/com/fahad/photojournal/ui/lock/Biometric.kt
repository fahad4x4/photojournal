package com.fahad.photojournal.ui.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat

/**
 * القفل بمصادقة النظام: بصمة قوية أو رمز الجهاز نفسه.
 * لا نصنع رمزاً خاصاً بالتطبيق ونخزّن بصمته، فرمز الجهاز يحرسه النظام
 * ويتكفّل بحدّ المحاولات والتأخير التصاعدي بدلنا.
 */
private const val AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

/** هل الجهاز يقدر على المصادقة (بصمة أو قفل شاشة)؟ */
fun biometricAvailable(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

/**
 * يفتح نافذة المصادقة. النتيجة تُعاد في [onResult]، وغياب أي وسيلة
 * يُعامَل كفشل حتى لا يبقى المستخدم محجوباً عن التطبيق.
 */
fun promptBiometric(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onResult: (Boolean) -> Unit,
) {
    if (!biometricAvailable(activity)) {
        onResult(false)
        return
    }

    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onResult(true)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                // إلغاء المستخدم أو فشل المحاولة: الواجهة تبقى على القفل، بلا رسالة نظام مزعجة
                onResult(false)
            }
        },
    )

    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            // لا زر سلبي هنا: النظام يرسم خيار «استخدام رمز الجهاز» بنفسه
            .build(),
    )
}
