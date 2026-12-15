package com.wang.screenlingo.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

class MlKitTranslationEngine(
    private val cache: TranslationCache = TranslationCache()
) {
    private val translators = ConcurrentHashMap<String, Translator>()
    private val modelManager = RemoteModelManager.getInstance()

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String
    ): String {
        if (text.isBlank() || sourceLang == targetLang) return text
        cache.get(sourceLang, targetLang, text)?.let { return it }

        val translator = getOrCreateTranslator(sourceLang, targetLang)
        translator.downloadModelIfNeeded(
            DownloadConditions.Builder().build()
        ).await()

        val translated = translator.translate(text).await()
        cache.put(sourceLang, targetLang, text, translated)
        return translated
    }

    suspend fun getDownloadedLanguageCodes(): Set<String> {
        val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
        return models.map { it.language }.toSet()
    }

    suspend fun downloadLanguageModel(langCode: String) {
        if (langCode == "auto") return
        val model = TranslateRemoteModel.Builder(langCode).build()
        modelManager.download(model, DownloadConditions.Builder().build()).await()
    }

    suspend fun deleteLanguageModel(langCode: String) {
        val model = TranslateRemoteModel.Builder(langCode).build()
        modelManager.deleteDownloadedModel(model).await()
    }

    private fun getOrCreateTranslator(sourceLang: String, targetLang: String): Translator {
        val key = "$sourceLang->$targetLang"
        return translators.getOrPut(key) {
            val validSource = TranslateLanguage.fromLanguageTag(sourceLang) ?: TranslateLanguage.ENGLISH
            val validTarget = TranslateLanguage.fromLanguageTag(targetLang) ?: TranslateLanguage.VIETNAMESE
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(validSource)
                .setTargetLanguage(validTarget)
                .build()
            Translation.getClient(options)
        }
    }

    fun close() {
        translators.values.forEach { it.close() }
        translators.clear()
    }
}
