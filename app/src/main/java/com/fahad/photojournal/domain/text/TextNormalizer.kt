package com.fahad.photojournal.domain.text

import java.text.Normalizer

/**
 * تطبيع النصوص العربية للمقارنة بين الأماكن وأسماء الرحلات.
 *
 * الهدف ليس تصحيح الإملاء بل توحيد ما يُكتب بالأشكال نفسها:
 * «الـرياض « و«الرياض» و«الرّياض» كلها مكان واحد.
 * لا يحذف الحروف ولا يغيّر المعنى، فآمن للاستخدام في العدّ والتجميع.
 */
object TextNormalizer {

    private val diacritics = Regex("\\p{Mn}+")
    private val spaces = Regex("\\s+")
    private const val TATWEEL = '\u0640'
    private const val ARABIC_ZERO = '\u0660'
    private const val PERSIAN_ZERO = '\u06F0'

    /** مفتاح مقارنة: بلا تشكيل ولا تطويل، وبأحرف موحّدة، وبمسافات مفردة. */
    fun key(value: String?): String {
        val raw = value ?: return ""
        val unified = buildString(raw.length) {
            raw.forEach { char ->
                val digit = when (char) {
                    in ARABIC_ZERO..'\u0669' -> '0' + (char - ARABIC_ZERO)
                    in PERSIAN_ZERO..'\u06F9' -> '0' + (char - PERSIAN_ZERO)
                    else -> char
                }
                val mapped = when (digit) {
                    '\u0623', '\u0625', '\u0622', '\u0671' -> '\u0627'
                    '\u0649' -> '\u064A'
                    '\u0629' -> '\u0647'
                    TATWEEL -> null
                    else -> digit
                }
                if (mapped != null) append(mapped)
            }
        }
        val withoutMarks = runCatching { Normalizer.normalize(unified, Normalizer.Form.NFD) }
            .getOrDefault(unified)
            .replace(diacritics, "")
        return withoutMarks.trim().replace(spaces, " ").lowercase()
    }

    /** هل النصان يشيران إلى المكان نفسه؟ */
    fun sameAs(a: String?, b: String?): Boolean {
        val left = key(a)
        return left.isNotEmpty() && left == key(b)
    }
}
