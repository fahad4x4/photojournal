package com.fahad.photojournal.ui.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat

/** هل الجهاز يدعم بصمة يمكن استخدامها؟ */
fun biometricAvailable(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    return manager.canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
}

/**
 * يفتح نافذة البصمة. النتيجة تُعاد في [onResult]، والحالة "لا بصمة مسجّلة"
 * تُعامَل كفشل حتى لا يبقى المستخدم محجوباً عن التطبيق.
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

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onResult(true)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                // لا نُظهر خطأ للنظام عند إلغاء المستخدم؛ الواجهة تبقى على القفل
                onResult(false)
            }
        },
    )

    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("إلغاء")
            .setAllowedAuthenticators(BIOMETRIC_WEAK)
            .build(),
    )
}
