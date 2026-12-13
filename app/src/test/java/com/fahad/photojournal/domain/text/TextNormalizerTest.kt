package com.fahad.photojournal.domain.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun `trims and collapses spaces`() {
        assertEquals("الرياض", TextNormalizer.key("  الرياض   "))
    }

    @Test
    fun `removes arabic diacritics`() {
        assertEquals(TextNormalizer.key("الرياض"), TextNormalizer.key("الرّياض"))
    }

    @Test
    fun `unifies alef forms`() {
        assertEquals(TextNormalizer.key("احمد"), TextNormalizer.key("أحمد"))
        assertEquals(TextNormalizer.key("احمد"), TextNormalizer.key("إحمد"))
    }

    @Test
    fun `unifies alef maqsura and ta marbuta`() {
        assertEquals(TextNormalizer.key("مصطفي"), TextNormalizer.key("مصطفى"))
        assertEquals(TextNormalizer.key("مكه"), TextNormalizer.key("مكة"))
    }

    @Test
    fun `removes tatweel`() {
        assertEquals(TextNormalizer.key("الرياض"), TextNormalizer.key("الريــاض"))
    }

    @Test
    fun `converts arabic-indic digits to ascii`() {
        assertEquals("2026", TextNormalizer.key("٢٠٢٦"))
    }

    @Test
    fun `sameAs compares normalized forms`() {
        assertTrue(TextNormalizer.sameAs(" الرياض", "الرّياض"))
        assertFalse(TextNormalizer.sameAs("الرياض", "جدة"))
    }

    @Test
    fun `blank is not equal to anything`() {
        assertFalse(TextNormalizer.sameAs("", ""))
        assertFalse(TextNormalizer.sameAs(null, null))
        assertEquals("", TextNormalizer.key(null))
    }

    @Test
    fun `latin text is lowercased`() {
        assertEquals("riyadh", TextNormalizer.key("Riyadh"))
    }
}
