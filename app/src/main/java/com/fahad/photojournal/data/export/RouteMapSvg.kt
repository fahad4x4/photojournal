package com.fahad.photojournal.data.export

import com.fahad.photojournal.domain.model.Entry
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/**
 * خريطة المسار كـ SVG داخل الملف نفسه.
 *
 * لماذا لا صورة بلاطات؟ لأن الملف يجب أن يبقى صالحاً بلا إنترنت وبلا
 * روابط تنكسر بعد سنة. الإسقاط بسيط (مستوٍ مع تصحيح خطوط الطول)،
 * والناتج يُطبع ويُكبَّر بلا فقدان جودة.
 *
 * الرسم: خط مسار منحني، دوائر مرقّمة بترتيب الزمن، وأسماء المدن.
 */
object RouteMapSvg {

    private const val WIDTH = 1000f
    private const val HEIGHT = 620f
    private const val PAD_X = 92f
    private const val PAD_Y = 78f

    fun render(entries: List<Entry>, citiesOnly: Boolean): String? {
        val located = entries.filter { it.hasLocation }
        if (located.isEmpty()) return null

        val lats = located.map { it.latitude!! }
        val lngs = located.map { it.longitude!! }

        // تصحيح: درجة الطول تقصر كلما ارتفعنا عن خط الاستواء
        val midLatRad = Math.toRadians((lats.min() + lats.max()) / 2.0)
        val cosLat = cos(midLatRad).coerceIn(0.2, 1.0)

        val minLat = lats.min()
        val maxLat = lats.max()
        val minLng = lngs.min()
        val maxLng = lngs.max()

        val spanLat = max(maxLat - minLat, 1e-4)
        val spanLng = max((maxLng - minLng) * cosLat, 1e-4)

        fun px(lng: Double): Float =
            (PAD_X + ((lng - minLng) * cosLat / spanLng) * (WIDTH - 2 * PAD_X)).toFloat()

        fun py(lat: Double): Float =
            (HEIGHT - PAD_Y - ((lat - minLat) / spanLat) * (HEIGHT - 2 * PAD_Y)).toFloat()

        val points = located.map { px(it.longitude!!) to py(it.latitude!!) }

        // مسار ناعم: منحنى تكعيبي بمماسّات أفقية — يشبه خطوط الرحلات في المجلات
        val path = buildString {
            append("M ").append(fmt(points.first().first)).append(" ").append(fmt(points.first().second))
            for (i in 1 until points.size) {
                val (x0, y0) = points[i - 1]
                val (x1, y1) = points[i]
                val bend = (x1 - x0) * 0.45f
                append(" C ").append(fmt(x0 + bend)).append(" ").append(fmt(y0))
                append(" ").append(fmt(x1 - bend)).append(" ").append(fmt(y1))
                append(" ").append(fmt(x1)).append(" ").append(fmt(y1))
            }
        }

        val seenPlaces = mutableSetOf<String>()
        val labels = StringBuilder()
        val markers = StringBuilder()

        located.forEachIndexed { index, entry ->
            val (x, y) = points[index]
            val isFirst = index == 0
            val isLast = index == located.size - 1

            markers.append(
                """<circle cx="${fmt(x)}" cy="${fmt(y)}" r="${if (isFirst || isLast) 15 else 12}" fill="#c05a33" stroke="#f7f2e8" stroke-width="3"/>""",
            )
            markers.append(
                """<text x="${fmt(x)}" y="${fmt(y + 4.5f)}" text-anchor="middle" font-size="${if (isFirst || isLast) 14 else 12}" font-weight="700" fill="#f7f2e8" font-family="IBM Plex Sans Arabic, sans-serif">${index + 1}</text>""",
            )

            // اسم المكان مرة واحدة لكل مدينة. التوسيط وحده يعمل في RTL وLTR،
            // ثم نُزيح الاسم داخل الإطار إن اقترب من الحافة.
            val place = entry.locationName?.trim()?.takeIf { it.isNotBlank() }

            // بدون خيار «المدن فقط» تُكتب الإحداثيات صريحة تحت الاسم
            if (!citiesOnly && place != null && seenPlaces.add(place)) {
                val coords = String.format(
                    Locale.US,
                    "%.3f, %.3f",
                    entry.latitude ?: 0.0,
                    entry.longitude ?: 0.0,
                )
                labels.append(
                    """<text x="${fmt(x.coerceIn(90f, WIDTH - 90f))}" y="${fmt(if (y < 120f) y + 34 else y - 22)}" text-anchor="middle" font-size="11" fill="#6e6455" font-family="IBM Plex Sans Arabic, sans-serif">$coords</text>""",
                )
            }

            if (place != null && seenPlaces.add(place) && citiesOnly) {
                val lx = x.coerceIn(110f, WIDTH - 110f)
                val ly = if (y < 120f) y + 34 else y - 22
                labels.append(
                    """<text x="${fmt(lx)}" y="${fmt(ly)}" text-anchor="middle" font-size="15" fill="#4c4438" stroke="#ece4d7" stroke-width="4" paint-order="stroke" font-family="IBM Plex Sans Arabic, sans-serif">${escape(place)}</text>""",
                )
            }
        }


        return buildString {
            append("""<svg viewBox="0 0 $WIDTH $HEIGHT" xmlns="http://www.w3.org/2000/svg" role="img">""")
            append("""<defs><pattern id="grid" width="46" height="46" patternUnits="userSpaceOnUse"><path d="M 46 0 L 0 0 0 46" fill="none" stroke="rgba(25,21,16,0.07)" stroke-width="1"/></pattern></defs>""")
            append("""<rect width="$WIDTH" height="$HEIGHT" fill="#ece4d7"/>""")
            append("""<rect width="$WIDTH" height="$HEIGHT" fill="url(#grid)"/>""")
            append("""<path d="$path" fill="none" stroke="#8f3c21" stroke-opacity="0.35" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>""")
            append("""<path d="$path" fill="none" stroke="#c05a33" stroke-width="3" stroke-dasharray="10 8" stroke-linecap="round" stroke-linejoin="round"/>""")
            append(markers)
            append(labels)
            append("""<text x="${fmt(WIDTH / 2)}" y="46" text-anchor="middle" font-size="18" font-weight="800" fill="#191510" font-family="IBM Plex Sans Arabic, sans-serif">مسار الرحلة</text>""")
            append("""<text x="${fmt(WIDTH / 2)}" y="70" text-anchor="middle" font-size="13" fill="#6e6455" font-family="IBM Plex Sans Arabic, sans-serif">${located.size} محطة · بترتيب زمني</text>""")
            // بوصلة صغيرة في الزاوية اليمنى العليا
            append("""<g transform="translate(${WIDTH - 58}, 54)"><circle r="17" fill="none" stroke="rgba(25,21,16,0.22)"/><path d="M 0 -11 L 4 6 L 0 3 L -4 6 Z" fill="#191510"/></g>""")
            append("</svg>")
        }
    }

    private fun fmt(value: Float): String = String.format(Locale.US, "%.1f", value)

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\u200e", "")
        .replace("\u200f", "")
}
