package com.fahad.photojournal

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import java.util.Locale
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer

@HiltAndroidApp
class PhotoJournalApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // العربية أساس التطبيق: نفرضها حتى تكون التواريخ والأرقام والاتجاه عربية دائماً.
        Locale.setDefault(Locale.forLanguageTag("ar"))

        // MapLibre يحتاج تهيئة واحدة قبل إنشاء أي MapView، وبلا مفتاح API (بلاطات مفتوحة).
        runCatching { MapLibre.getInstance(this, null, WellKnownTileServer.MapLibre) }
    }
}
