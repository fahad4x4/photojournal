package com.fahad.photojournal.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * يُعيد تسليح منبّه التذكير بعد ما يُسقطه النظام: إعادة التشغيل، تغيير الساعة أو المنطقة الزمنية،
 * أو تحديث التطبيق. بلا هذا يبقى التذكير معطّلاً بصمت إلى أن يفتح المستخدم الإعدادات.
 */
@AndroidEntryPoint
class ReminderBootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: com.fahad.photojournal.data.settings.SettingsRepository

    @Inject
    lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.settings.first()
                if (settings.reminderEnabled) {
                    scheduler.schedule(settings.reminderHour, settings.reminderMinute)
                } else {
                    scheduler.cancel()
                }
            } finally {
                pending.finish()
            }
        }
    }
}
