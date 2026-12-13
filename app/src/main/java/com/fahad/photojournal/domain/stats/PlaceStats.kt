package com.fahad.photojournal.domain.stats

import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.text.TextNormalizer

/** مكان مجمَّع: المفتاح المطبَّع، والاسم المعروض (أشهر صيغة كُتبت)، وعدد الذكريات. */
data class PlaceCount(
    val key: String,
    val label: String,
    val count: Int,
)

/**
 * يجمع الأماكن بعد تطبيعها، حتى لا يتحوّل مكان واحد إلى ثلاثة
 * بسبب مسافة زائدة أو تشكيل أو «ى/ي» و«ة/ه».
 *
 * تعمل هنا لا في الواجهة، فتبقى خالصة وقابلة للاختبار وحدها.
 */
object PlaceStats {

    fun aggregate(entries: List<Entry>, take: Int = Int.MAX_VALUE): List<PlaceCount> {
        val groups = LinkedHashMap<String, MutableList<String>>()
        entries.forEach { entry ->
            val name = entry.locationName?.trim()?.takeIf(String::isNotBlank) ?: return@forEach
            val key = TextNormalizer.key(name).ifEmpty { return@forEach }
            groups.getOrPut(key) { mutableListOf() }.add(name)
        }
        return groups.map { (key, names) ->
            // الاسم المعروض: الصيغة الأكثر تكراراً ثم الأقصر (الأنظف) كتابةً
            val label = names.groupingBy { it }.eachCount()
                .entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length })
                .first()
                .key
            PlaceCount(key = key, label = label, count = names.size)
        }
            .sortedWith(compareByDescending<PlaceCount> { it.count }.thenBy { it.label })
            .take(take)
    }

    fun distinctCount(entries: List<Entry>): Int = aggregate(entries).size
}
