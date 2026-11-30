package com.fahad.photojournal.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * فتح الموقع في تطبيق الخرائط المثبّت.
 * نجرّب مخطط geo أولاً (يختار تطبيق الخرائط المفضّل)، ثم رابط الويب كبديل.
 */
fun openInMaps(context: Context, latitude: Double, longitude: Double, label: String?) {
    val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
    val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")

    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
        .recoverCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
}
