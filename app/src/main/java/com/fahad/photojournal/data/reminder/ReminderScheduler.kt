package com.fahad.photojournal.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** يجدول (أو يلغي) التذكير اليومي. */
interface ReminderScheduler {
    fun schedule(hour: Int, minute: Int)
    fun cancel()
}

/**
 * التذكير منبّه نظام، لا عمل مجدول.
 *
 * السبب: WorkManager يقصد التأجيل لا الدقّة، فالتذكير على ٤ عصراً ينزلق دقائق ثم ساعات
 * حتى يفقد معناه. المنبّه الدقيق (setExactAndAllowWhileIdle) يطلق في الساعة المطلوبة
 * بتوقيت الجهاز، ويُعاد تسليحه بعد كل إطلاق — ومن هنا الدورية بلا فترة ثابتة.
 */
@Singleton
class AlarmReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {

    override fun schedule(hour: Int, minute: Int) = ReminderAlarms.set(context, hour, minute)

    override fun cancel() = ReminderAlarms.cancel(context)
}

/** كل ما يخصّ تسليح المنبّه في مكان واحد، ليستخدمه المجدول والمستقبِل معاً. */
object ReminderAlarms {

    const val ACTION = "com.fahad.photojournal.action.REMIND"
    const val EXTRA_HOUR = "hour"
    const val EXTRA_MINUTE = "minute"
    private const val REQUEST_CODE = 4001

    /** الموعد القادم بتوقيت الجهاز: اليوم إن لم يفت، وإلا غداً. */
    fun nextTrigger(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    fun set(context: Context, hour: Int, minute: Int) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context, hour, minute)
        val trigger = nextTrigger(hour, minute)

        // المنبّه الدقيق يحتاج إذناً على Android 12+؛ إن غاب نستخدم ما يسمح به النظام
        // بدل أن نفقد التذكير كلياً.
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        runCatching {
            if (exact) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        }.recoverCatching {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    fun cancel(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context, 0, 0)
        alarms.cancel(pending)
        pending.cancel()
    }

    private fun pendingIntent(context: Context, hour: Int, minute: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION
            // الوقت يُحمَل في الـintent، فيُعيد المستقبِل التسليح لغدٍ بلا قراءة إعدادات
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
