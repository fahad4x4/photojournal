package com.fahad.photojournal.domain.photo

/**
 * قرار حذف ملفات الصور: الصفّ هو مالك الملف، وبعض الصور تُضاف وتُزال داخل جلسة تحرير واحدة.
 *
 * الحساب خالص هنا (بلا أندرويد ولا ملفات) ليُختبر وحده — لأن خطأً في هذه الحسبة يعني
 * إمّا صورة مكسورة في ذكرى محفوظة (حُذف ملف ما زال الصف يشير إليه)،
 * وإمّا ملفاً يتيماً لا يشير إليه أي صف (لا يُحذف أبداً ويثقل النسخ الاحتياطي).
 */
object PhotoLifecycle {

    /** بعد حفظ ناجح: تُحذف صور الذكرى التي أُزيلت من الشريط ولم تبقَ فيها. */
    fun orphansAfterSave(removed: List<String>, kept: List<String>): List<String> =
        removed.filterNot { it in kept }.distinct()

    /**
     * عند الخروج بلا حفظ: تُحذف صور هذه الجلسة وحدها — أي ما أُضيف بعد الفتح.
     * الصور الأصلية لا تُمسّ ولو أُزيلت من الشريط، لأن الصفّ في القاعدة ما زال يشير إليها.
     */
    fun orphansAfterDiscard(photos: List<String>, original: List<String>): List<String> =
        photos.filterNot { it in original }.distinct()
}
