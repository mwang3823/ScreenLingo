package com.wang.screenlingo.translation

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import kotlinx.coroutines.tasks.await

class LanguageDetector {
    private val identifier = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder()
            .setConfidenceThreshold(0.45f)
            .build()
    )

    suspend fun detectLanguage(text: String): String? {
        if (text.isBlank()) return null
        val code = identifier.identifyLanguage(text).await()
        if (code == "und") return null
        return TranslateLanguage.fromLanguageTag(code)
    }

    fun close() {
        identifier.close()
    }
}
