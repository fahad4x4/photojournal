package com.fahad.photojournal.ui.lock

/**
 * عدّاد للتدفّقات التي تُخرج التطبيق مؤقتاً: منتقي الملفات، الكاميرا، نافذة الإذن.
 *
 * أثناءها لا نُقفل التطبيق عند العودة، لأن الشاشة خرجت من التركيب وفقدت
 * مُستقبِل نتيجة المنتقي — وأيضاً لأن المستخدم لم يغادر التطبيق فعلاً.
 *
 * العدّاد يبدأ عادةً من ١، ومن ثم:
 * - [end] يُنقصه عند العودة من النتيجة ويعيد الغلق عندما يصفر.
 * - [reset] يصفّره في ON_RESUME كشبكة أمان إن لم يصل أي نداء end.
 * وكان العدّاد لا ينقص أبداً؛ فبقاؤه محبوساً يمنع إعادة القفل لكل ما بعده.
 */
object SystemFlow {

    private var active = 0

    val isActive: Boolean get() = synchronized(this) { active > 0 }

    fun begin() {
        synchronized(this) { active++ }
    }

    fun end() {
        synchronized(this) { if (active > 0) active-- }
    }

    fun reset() {
        synchronized(this) { active = 0 }
    }

    /** ينفّذ تدفّقاً نظامياً ويضمن إغلاق العدّاد حتى لو رمى الاستدعاء. */
    inline fun <T> guard(block: () -> T): T {
        begin()
        return try {
            block()
        } catch (throwable: Throwable) {
            end()
            throw throwable
        }
    }
}
