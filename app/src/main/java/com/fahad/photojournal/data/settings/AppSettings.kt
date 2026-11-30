package com.fahad.photojournal.data.settings

/** وضع المظهر: يتبع النظام أو يفرض فاتحاً/داخناً. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** نوع القفل. */
enum class LockType { NONE, BIOMETRIC, PIN }

/**
 * كل إعدادات التطبيق في نموذج واحد.
 * الافتراضيات محافظة: لا قفل، تذكير الساعة ٩ مساءً معطّل، وإخفاء المحتوى في «الأخيرة» مفعّل.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val lockType: LockType = LockType.NONE,
    val hideInRecents: Boolean = true,
) {
    val lockEnabled: Boolean get() = lockType != LockType.NONE
}
