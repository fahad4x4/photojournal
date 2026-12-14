package com.fahad.photojournal.domain.photo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * يحمي العيب الذي كان في 1.2: الحذف كان معكوساً —
 * الإلغاء يحذف صور الذكرى المحفوظة (فقدان بيانات)، والحفظ لا يحذف المُزال (ملفات يتيمة).
 */
class PhotoLifecycleTest {

    private val first = "/data/files/photos/first.jpg"
    private val second = "/data/files/photos/second.jpg"
    private val added = "/data/files/photos/added.jpg"

    @Test
    fun `save deletes an original photo removed from the strip`() {
        val orphans = PhotoLifecycle.orphansAfterSave(
            removed = listOf(first),
            kept = listOf(second),
        )
        assertEquals(listOf(first), orphans)
    }

    @Test
    fun `save keeps a removed photo that was added back`() {
        val orphans = PhotoLifecycle.orphansAfterSave(
            removed = listOf(first),
            kept = listOf(first, second),
        )
        assertTrue(orphans.isEmpty())
    }

    @Test
    fun `discard never deletes original photos`() {
        // الذكرى الأصلية أُزيلت من الشريط ثم غادر المستخدم بلا حفظ:
        // الصف في القاعدة ما زال يشير إلى الملف، فحذفه يترك صورة مكسورة.
        val orphans = PhotoLifecycle.orphansAfterDiscard(
            photos = listOf(second, added),
            original = listOf(first, second),
        )
        assertEquals(listOf(added), orphans)
    }

    @Test
    fun `discard deletes photos added in this session`() {
        val orphans = PhotoLifecycle.orphansAfterDiscard(
            photos = listOf(first, added),
            original = listOf(first),
        )
        assertEquals(listOf(added), orphans)
    }

    @Test
    fun `discard of a new entry deletes everything imported`() {
        val orphans = PhotoLifecycle.orphansAfterDiscard(
            photos = listOf(first, added),
            original = emptyList(),
        )
        assertEquals(listOf(first, added), orphans)
    }

    @Test
    fun `duplicate paths are deleted once`() {
        val orphans = PhotoLifecycle.orphansAfterSave(
            removed = listOf(first, first),
            kept = emptyList(),
        )
        assertEquals(listOf(first), orphans)
    }

    @Test
    fun `nothing to delete yields an empty list`() {
        assertTrue(PhotoLifecycle.orphansAfterSave(emptyList(), listOf(first)).isEmpty())
        assertTrue(PhotoLifecycle.orphansAfterDiscard(emptyList(), emptyList()).isEmpty())
        assertTrue(PhotoLifecycle.orphansAfterDiscard(emptyList(), listOf(first)).isEmpty())
    }
}
