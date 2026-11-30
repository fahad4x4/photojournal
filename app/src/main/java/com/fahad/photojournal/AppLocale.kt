package com.fahad.photojournal

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * العربية أساس التطبيق: نفرض اللغة على مستوى السياق نفسه،
 * فتصبح الاتجاهات (RTL) والتواريخ والأرقام عربية على كل إصدارات أندرويد.
 */
object AppLocale {

    private val arabic: Locale = Locale.forLanguageTag("ar")

    fun wrap(context: Context): Context {
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(arabic)
            setLayoutDirection(arabic)
        }
        return context.createConfigurationContext(configuration)
    }
}
