package com.fahad.photojournal.data.export

import android.content.Context
import android.util.Base64
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Mood
import com.fahad.photojournal.domain.model.Trip
import com.fahad.photojournal.ui.util.Dates
import com.fahad.photojournal.ui.util.dayNumber
import com.fahad.photojournal.ui.util.monthName
import com.fahad.photojournal.ui.util.monthTitle
import com.fahad.photojournal.ui.util.monthTitleEn
import com.fahad.photojournal.ui.util.yearTitle
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate

import javax.inject.Inject
import javax.inject.Singleton

/**
 * يبني ملف HTML واحداً مستقلاً: التنسيق والخطوط والصور كلها داخله.
 * التصميم يتبع هوية مدونة abufaisal.info (ثيم rihla): ورق دافئ، حبر داكن،
 * طوبي للتمييز، وخط IBM Plex Sans Arabic للعربية واللاتينية.
 */
@Singleton
class MagazineBuilder @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun build(
        entries: List<Entry>,
        scope: ExportScope,
        trip: Trip?,
        options: ExportOptions,
    ): String {
        val ordered = entries.sortedWith(compareBy({ it.date }, { it.createdAt }))
        val photos = ordered.sumOf { it.photoPaths.size }
        val places = ordered.mapNotNull { it.locationName?.trim()?.takeIf(String::isNotBlank) }.distinct()
        val days = ordered.map { it.date }.distinct().size

        val title = when (scope) {
            is ExportScope.TripScope -> trip?.title ?: context.getString(R.string.scope_general)
            is ExportScope.MonthScope -> Dates.monthTitle(scope.yearMonth)
            is ExportScope.YearScope -> Dates.yearTitle(scope.year)
        }
        val subtitleEn = when (scope) {
            is ExportScope.TripScope -> trip?.subtitleEn
            is ExportScope.MonthScope -> Dates.monthTitleEn(scope.yearMonth)
            is ExportScope.YearScope -> scope.year.toString()
        }
        val dateRange = when (scope) {
            is ExportScope.TripScope -> trip?.let { Dates.range(it.startDate, it.endDate) }
                ?: Dates.range(ordered.firstOrNull()?.date ?: LocalDate.now(), ordered.lastOrNull()?.date ?: LocalDate.now())
            is ExportScope.MonthScope -> Dates.monthTitle(scope.yearMonth)
            is ExportScope.YearScope -> Dates.yearTitle(scope.year)
        }

        val cover = firstPhoto(ordered, trip)
        val coverData = cover?.let { ExportImages.dataUri(context, it, maxSide = 1800, quality = 84) }

        val css = readAsset("export/magazine.css")
        val fonts = fontFaces()

        val intro = trip?.intro?.takeIf { scope is ExportScope.TripScope && it.isNotBlank() }
            ?: buildString {
                append("هذه المجلة تجمع ")
                append(ordered.size)
                append(" ذكرى من ")
                append(dateRange)
                if (places.isNotEmpty()) {
                    append("، بين ")
                    append(places.take(3).joinToString(" و"))
                    if (places.size > 3) append(" وغيرها")
                }
                append(".")
            }

        return buildString {
            append("<!doctype html>\n<html dir=\"rtl\" lang=\"ar\">\n<head>\n")
            append("<meta charset=\"utf-8\">\n")
            append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
            append("<title>").append(esc(title)).append(" — ").append(esc(context.getString(R.string.app_name))).append("</title>\n")
            append("<meta name=\"generator\" content=\"PhotoJournal\">\n")
            append("<style>\n").append(fonts).append("\n").append(css).append("</style>\n")
            append("</head>\n<body>\n")

            // ---------- الغلاف ----------
            append("<header class=\"cover\">")
            if (coverData != null) {
                append("<img class=\"cover-img\" src=\"").append(coverData).append("\" alt=\"\">")
            }
            append("<div class=\"cover-inner\">")
            append("<p class=\"kicker\">").append(esc(kickerFor(scope))).append(
                "<span class=\"kicker-en\">Travel journal</span></p>",
            )
            append("<h1 class=\"cover-title\">").append(esc(title)).append("</h1>")
            if (!subtitleEn.isNullOrBlank()) {
                append("<p class=\"cover-sub\">").append(esc(subtitleEn)).append("</p>")
            }
            append("<div class=\"cover-meta\">")
            append("<span>").append(esc(dateRange)).append("</span>")
            append("<span><i class=\"dot\"></i>").append(entriesPhrase(ordered.size)).append("</span>")
            if (photos > 0) append("<span><i class=\"dot\"></i>").append(photosPhrase(photos)).append("</span>")
            if (places.isNotEmpty()) append("<span><i class=\"dot\"></i>").append(esc(places.take(2).joinToString(" · "))).append("</span>")
            append("</div></div></header>\n")

            // ---------- المقدمة ----------
            append("<section class=\"intro wrap\">")
            append("<p class=\"kicker\">").append(esc(context.getString(R.string.app_name))).append("</p>")
            append("<p class=\"intro-text\">").append(esc(intro)).append("</p>")
            if (places.isNotEmpty()) {
                append("<p class=\"intro-sign\">").append(esc(places.joinToString(" · "))).append("</p>")
            }
            append("</section>\n")

            // ---------- الأرقام ----------
            if (options.includeStats) {
                append("<section class=\"stats wrap\">")
                stat(days.toString(), "يوم مسجّل").let { append(it) }
                stat(ordered.size.toString(), "ذكرى").let { append(it) }
                stat(photos.toString(), "صورة").let { append(it) }
                stat(places.size.toString(), "مكان").let { append(it) }
                append("</section>\n")
            }

            // ---------- التسلسل ----------
            append("<section class=\"story wrap\">")
            ordered.forEach { entry ->
                append(renderEntry(entry, options))
            }
            append("</section>\n")

            // ---------- الخريطة ----------
            if (options.includeMap) {
                val svg = RouteMapSvg.render(ordered, options.citiesOnly)
                if (svg != null) {
                    append("<section class=\"map-section wrap\">")
                    append("<p class=\"kicker\">الطريق<span class=\"kicker-en\">The route</span></p>")
                    append("<figure class=\"map-figure\">").append(svg).append("</figure>")
                    append("<p class=\"map-caption\">")
                    append(esc(places.joinToString(" ← ")))
                    append("</p></section>\n")
                }
            }

            // ---------- الخاتمة ----------
            append("<footer class=\"closing\">")
            append("<div class=\"wrap\">")
            append("<p class=\"kicker\">").append(esc(context.getString(R.string.app_name))).append(
                "<span class=\"kicker-en\">A photo journal</span></p>",
            )
            append("<p class=\"closing-text\">كل هذه اللحظات محفوظة على جهازي.. لا حساب، ولا سحابة، ولا تتبّع.</p>")
            append("<p class=\"closing-meta\">").append(esc(dateRange)).append(" · ").append(ordered.size).append(" ذكرى</p>")
            append("</div></footer>\n")

            append("</body>\n</html>\n")
        }
    }

    private suspend fun renderEntry(entry: Entry, options: ExportOptions): String = buildString {
        append("<article class=\"entry\">")
        append("<div class=\"entry-rail\">")
        append("<span class=\"rail-day\">").append(Dates.dayNumber(entry.date)).append("</span>")
        append("<span class=\"rail-month\">").append(esc(Dates.monthName(entry.date))).append("</span>")
        entry.locationName?.takeIf { it.isNotBlank() }?.let {
            append("<span class=\"rail-place\">").append(esc(it)).append("</span>")
        }
        append("</div>")

        append("<div class=\"entry-body\">")
        append("<h2 class=\"entry-title\">").append(esc(entry.title)).append("</h2>")

        val moodColor = moodColor(entry.mood)
        append("<p class=\"entry-mood\"><i class=\"mood-dot\" style=\"background:").append(moodColor).append("\"></i>")
        append(esc(moodLabel(entry.mood))).append("</p>")

        if (options.includeNotes) {
            entry.note?.takeIf { it.isNotBlank() }?.let {
                append("<p class=\"entry-note\">").append(esc(it)).append("</p>")
            }
        }

        if (entry.photoPaths.isNotEmpty()) {
            val uris = entry.photoPaths.mapNotNull { ExportImages.dataUri(context, it) }
            if (uris.isNotEmpty()) {
                append("<div class=\"gallery ").append(
                    when (uris.size) {
                        1 -> "one"
                        2 -> "two"
                        else -> "three"
                    },
                ).append("\">")
                uris.forEach { data ->
                    append("<figure class=\"shot\"><img src=\"").append(data).append("\" alt=\"\" loading=\"lazy\"></figure>")
                }
                append("</div>")
            }
        }

        append("</div></article>")
    }

    private fun stat(value: String, label: String): String =
        "<div class=\"stat\"><span class=\"stat-num\">$value</span><span class=\"stat-label\">${esc(label)}</span></div>"

    private fun kickerFor(scope: ExportScope): String = when (scope) {
        is ExportScope.TripScope -> context.getString(R.string.trip_kicker)
        is ExportScope.MonthScope -> "شهر من الذكريات"
        is ExportScope.YearScope -> "سنة من الذكريات"
    }

    private fun firstPhoto(entries: List<Entry>, trip: Trip?): String? =
        trip?.coverPhotoPath ?: entries.lastOrNull { it.photoPaths.isNotEmpty() }?.photoPaths?.firstOrNull()

    private fun moodLabel(mood: Mood): String = context.getString(mood.labelRes)

    /** صيغ العدد العربية كما في الواجهة: 3..10 جمع، وما بعدها تمييز مفرد. */
    private fun entriesPhrase(count: Int): String = when (count) {
        0 -> "لا ذكريات"
        1 -> "ذكرى واحدة"
        2 -> "ذكرتان"
        in 3..10 -> "$count ذكريات"
        else -> "$count ذكرى"
    }

    private fun photosPhrase(count: Int): String = when (count) {
        1 -> "صورة واحدة"
        2 -> "صورتان"
        in 3..10 -> "$count صور"
        else -> "$count صورة"
    }

    private fun moodColor(mood: Mood): String = when (mood) {
        Mood.HAPPY -> "#E4A63C"
        Mood.EXCITED -> "#D2694F"
        Mood.CALM -> "#7C9E86"
        Mood.GRATEFUL -> "#C08F5E"
        Mood.TIRED -> "#8A7BA8"
        Mood.SAD -> "#6E8CA8"
    }

    /**
     * الخطوط تُقرأ من الأصول وتُدمج base64 حتى يعمل الملف بلا إنترنت.
     * وكل ملف يعلن نطاقه (unicode-range): بلا هذا يستعمل المتصفح وجهاً واحداً فقط
     * وتظهر الحروف الخارجة عنه بخط النظام — وهو ما كان يفسد مظهر المجلة.
     */
    private fun fontFaces(): String {
        val assets = context.assets
        val faces = assets.list("export/fonts").orEmpty().filter { it.endsWith(".woff2") }
        if (faces.isEmpty()) return ""

        val builder = StringBuilder()
        faces.forEach { name ->
            val weight = if (name.contains("-600")) "600" else "400"
            val range = if (name.contains("arabic")) ARABIC_RANGE else LATIN_RANGE
            val data = runCatching {
                assets.open("export/fonts/$name").use { input ->
                    Base64.encodeToString(input.readBytes(), Base64.NO_WRAP)
                }
            }.getOrNull() ?: return@forEach

            builder.append("@font-face{font-family:'").append(FAMILY)
                .append("';font-style:normal;font-weight:").append(weight)
                .append(";font-display:swap;unicode-range:").append(range)
                .append(";src:url(data:font/woff2;base64,")
                .append(data).append(") format('woff2');}")
        }
        return builder.toString()
    }

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private fun esc(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private companion object {
        /** خط واحد في كل مكان: IBM Plex Sans Arabic (رخصة OFL). */
        const val FAMILY = "IBM Plex Sans Arabic"
        const val ARABIC_RANGE = "U+0600-06FF, U+0750-077F, U+0870-088E, U+0898-08E1, " +
            "U+08E3-08FF, U+200C-200E, U+2010-2011, U+204F, U+2E41, U+FB50-FDFF, U+FE70-FEFF"
        const val LATIN_RANGE = "U+0000-00FF, U+0131, U+0152-0153, U+02BB-02BC, U+02C6, U+02DA, " +
            "U+02DC, U+2000-206F, U+20AC, U+2122, U+2191, U+2193, U+2212, U+2215, U+FEFF, U+FFFD"
    }
}
