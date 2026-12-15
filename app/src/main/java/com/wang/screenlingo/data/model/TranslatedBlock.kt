package com.wang.screenlingo.data.model

import android.graphics.Rect

data class TranslatedBlock(
    val id: String,
    val originalText: String,
    val translatedText: String,
    val boundingBox: Rect,
    val backgroundColorArgb: Int = 0xCC1C1C1E.toInt(),
    val textColorArgb: Int = 0xFFFFFFFF.toInt()
)
