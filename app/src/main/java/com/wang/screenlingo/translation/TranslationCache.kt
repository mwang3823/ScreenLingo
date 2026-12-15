package com.wang.screenlingo.translation

import kotlin.math.max
import kotlin.math.min

class TranslationCache(maxEntries: Int = 500) {

    private val cache = object : LinkedHashMap<String, String>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > maxEntries
        }
    }
    private var lastKey: String = ""
    private var lastNormalizedSource: String = ""
    private var lastTranslatedResult: String = ""

    private fun normalize(text: String): String =
        text.trim()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[|_~`]+"), "")
            .trim()

    private fun key(sourceLang: String, targetLang: String, normalized: String): String =
        "$sourceLang->$targetLang:$normalized"

    @Synchronized
    fun get(sourceLang: String, targetLang: String, rawText: String): String? {
        val norm = normalize(rawText)
        if (norm.isEmpty()) return ""
        cache.get(key(sourceLang, targetLang, norm))?.let { return it }

        // Fuzzy match against the immediately preceding subtitle to prevent flicker
        val pairKey = "$sourceLang->$targetLang"
        if (
            lastKey == pairKey &&
            lastNormalizedSource.isNotEmpty() &&
            similarity(norm, lastNormalizedSource) >= 0.92f
        ) {
            return lastTranslatedResult
        }
        return null
    }

    @Synchronized
    fun put(sourceLang: String, targetLang: String, rawText: String, translated: String) {
        val norm = normalize(rawText)
        if (norm.isEmpty()) return
        cache.put(key(sourceLang, targetLang, norm), translated)
        lastKey = "$sourceLang->$targetLang"
        lastNormalizedSource = norm
        lastTranslatedResult = translated
    }

    companion object {
        fun similarity(a: String, b: String): Float {
            if (a == b) return 1f
            val maxLen = max(a.length, b.length)
            if (maxLen == 0) return 1f
            val dist = levenshtein(a, b)
            return 1f - (dist.toFloat() / maxLen.toFloat())
        }

        private fun levenshtein(a: String, b: String): Int {
            val dp = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var prev = i - 1
                dp[0] = i
                for (j in 1..b.length) {
                    val temp = dp[j]
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                    prev = temp
                }
            }
            return dp[b.length]
        }
    }
}
