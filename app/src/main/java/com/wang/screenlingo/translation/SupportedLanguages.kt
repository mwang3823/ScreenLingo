package com.wang.screenlingo.translation

import com.google.mlkit.nl.translate.TranslateLanguage

data class LanguageOption(
    val code: String,
    val displayNameVi: String,
    val isSourceOnly: Boolean = false
)

object SupportedLanguages {
    val allSourceOptions = listOf(
        LanguageOption("auto", "Tự phát hiện", isSourceOnly = true),
        LanguageOption(TranslateLanguage.ENGLISH, "Tiếng Anh"),
        LanguageOption(TranslateLanguage.CHINESE, "Tiếng Trung"),
        LanguageOption(TranslateLanguage.JAPANESE, "Tiếng Nhật"),
        LanguageOption(TranslateLanguage.KOREAN, "Tiếng Hàn"),
        LanguageOption(TranslateLanguage.VIETNAMESE, "Tiếng Việt"),
        LanguageOption(TranslateLanguage.FRENCH, "Tiếng Pháp"),
        LanguageOption(TranslateLanguage.GERMAN, "Tiếng Đức"),
        LanguageOption(TranslateLanguage.SPANISH, "Tiếng Tây Ban Nha"),
        LanguageOption(TranslateLanguage.THAI, "Tiếng Thái")
    )

    val allTargetOptions = allSourceOptions.filter { !it.isSourceOnly }

    fun nameOf(code: String): String =
        allSourceOptions.firstOrNull { it.code == code }?.displayNameVi ?: code.uppercase()
}
