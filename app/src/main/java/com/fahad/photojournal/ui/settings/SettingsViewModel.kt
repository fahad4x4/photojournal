package com.fahad.photojournal.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahad.photojournal.data.backup.BackupRunner
import com.fahad.photojournal.data.reminder.ReminderScheduler
import com.fahad.photojournal.data.settings.AppSettings
import com.fahad.photojournal.data.settings.LockType
import com.fahad.photojournal.data.settings.SettingsRepository
import com.fahad.photojournal.data.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val backupRunner: BackupRunner,
) : ViewModel() {

    /**
     * null حتى أول قراءة حقيقية من DataStore. البوابة (PhotoJournalApp) لا ترسم شيئاً قبلها،
     * وكانت القيمة الافتراضية المبكرة تسمح بإطار من المحتوى قبل ظهور شاشة القفل.
     */
    val settings: StateFlow<AppSettings?> = repository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    /** هل يوجد رمز محفوظ؟ يسمح بالرجوع إليه إن فشلت البصمة. */
    private val _hasPin = kotlinx.coroutines.flow.MutableStateFlow(false)
    val hasPin: StateFlow<Boolean> = _hasPin

    init {
        viewModelScope.launch { _hasPin.value = repository.hasPin() }
        // تسليح ذاتي عند كل فتح للتطبيق: النظام يسقط المنبهات بعد بعض الأحداث
        // (تحديث التطبيق، تغيير الساعة) ويعيد الرصد هنا بدل أن يبقى التذكير معطلاً بصمت.
        viewModelScope.launch {
            val current = repository.settings.first()
            if (current.reminderEnabled) {
                reminderScheduler.schedule(current.reminderHour, current.reminderMinute)
            }
        }
    }

    /** نتيجة النسخ/الاستعادة تأتي من نطاق التطبيق لتبقى بعد إعادة القفل. */
    val backupResult = backupRunner.result
    val backupRunning = backupRunner.running

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }

    /** التشغيل يجدول التذكير فوراً، والإطفاء يلغي العمل المجدول. */
    fun setReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setReminder(enabled)
        val current = settings.value ?: AppSettings()
        if (enabled) {
            reminderScheduler.schedule(current.reminderHour, current.reminderMinute)
        } else {
            reminderScheduler.cancel()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) = viewModelScope.launch {
        repository.setReminderTime(hour, minute)
        if (settings.value?.reminderEnabled == true) reminderScheduler.schedule(hour, minute)
    }

    fun setLockType(type: LockType) = viewModelScope.launch { repository.setLockType(type) }

    /**
     * إيقاف القفل نهائياً: يمسح الرمز أيضاً، وإلا بقي رمز قديم فعّالاً
     * عند إعادة التفعيل لاحقاً — أو بقي التطبيق يطلب رمزاً لا يعرفه صاحبه.
     */
    fun disableLock() = viewModelScope.launch {
        repository.setLockType(LockType.NONE)
        repository.clearPin()
        _hasPin.value = false
    }

    fun setHideInRecents(hide: Boolean) = viewModelScope.launch { repository.setHideInRecents(hide) }

    suspend fun verifyPin(pin: String): Boolean = repository.verifyPin(pin)

    fun savePin(pin: String) = viewModelScope.launch {
        repository.setPin(pin)
        repository.setLockType(LockType.PIN)
        _hasPin.value = true
    }

    fun exportBackup(uri: android.net.Uri) = backupRunner.export(uri)

    fun importBackup(uri: android.net.Uri) = backupRunner.restore(uri)

    fun consumeBackupResult() = backupRunner.consume()
}
