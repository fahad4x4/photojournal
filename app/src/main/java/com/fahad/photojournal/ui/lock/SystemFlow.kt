package com.fahad.photojournal.ui.lock

import java.util.concurrent.atomic.AtomicInteger

/**
 * عدّاد للتدفّقات التي تُخرج التطبيق مؤقتاً: منتقي الملفات، الكاميرا، نافذة الإذن.
 *
 * أثناءها لا نُقفل التطبيق عند العودة، لأن الشاشة خرجت من التركيب وفقدت
 * مُستقبِل نتيجة المنتقي — وأيضاً لأن المستخدم لم يغادر التطبيق فعلاً.
 * يُصفَّر العدّاد عند كل عودة إلى المقدّمة، فلا يبقى محبوساً إن لم تصل النتيجة.
 */
object SystemFlow {
    private val active = AtomicInteger(0)

    val isActive: Boolean get() = active.get() > 0

    fun begin() {
        active.incrementAndGet()
    }

    fun reset() {
        active.set(0)
    }
}
