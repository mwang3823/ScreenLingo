package com.wang.screenlingo.translation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TranslationCacheTest {

    @Test
    fun storesAndReturnsNormalizedTranslation() {
        val cache = TranslationCache()
        cache.put("en", "vi", "  Hello   world  ", "Xin chào")

        assertEquals("Xin chào", cache.get("en", "vi", "Hello world"))
    }

    @Test
    fun fuzzyMatchRequiresLastPairToMatch() {
        val cache = TranslationCache()
        cache.put("en", "vi", "A much longer subtitle", "Một phụ đề dài")

        assertEquals("Một phụ đề dài", cache.get("en", "vi", "A much longer subtitl"))
        assertNull(cache.get("ja", "vi", "A much longer subtitl"))
    }

    @Test
    fun similarityUsesLevenshteinRatio() {
        assertEquals(1f, TranslationCache.similarity("hello", "hello"))
        assertEquals(0.8f, TranslationCache.similarity("hello", "hallo"), 0.01f)
    }
}
