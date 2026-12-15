package com.wang.screenlingo.data.model

data class NormalizedRect(
    val left: Float = 0.06f,
    val top: Float = 0.72f,
    val right: Float = 0.94f,
    val bottom: Float = 0.93f
)

data class TranslationSettings(
    val autoStartOnOpen: Boolean = true,
    val sourceLang: String = "auto",
    val targetLang: String = "vi",
    val displayMode: DisplayMode = DisplayMode.OVERLAY_REPLACE,
    val preset: TranslationPreset = TranslationPreset.APP_READER,
    val showBilingual: Boolean = false,
    val tapToCopy: Boolean = true,
    val subtitleOpacity: Float = 0.78f,
    val subtitleFontSizeSp: Float = 17f,
    val roiRect: NormalizedRect = NormalizedRect()
)
