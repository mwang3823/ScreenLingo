package com.wang.screenlingo.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

data class OcrTextBlock(
    val text: String,
    val boundingBox: Rect
)

class OcrEngine {

    private var currentScriptKey: String = "latin"
    private var recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private fun ensureRecognizerFor(sourceLang: String): TextRecognizer {
        val targetScript = when (sourceLang) {
            TranslateLanguage.CHINESE -> "chinese"
            TranslateLanguage.JAPANESE -> "japanese"
            TranslateLanguage.KOREAN -> "korean"
            else -> "latin"
        }
        if (targetScript != currentScriptKey) {
            recognizer.close()
            recognizer = when (targetScript) {
                "chinese" -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
                "japanese" -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
                "korean" -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
                else -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            }
            currentScriptKey = targetScript
        }
        return recognizer
    }

    suspend fun recognize(
        bitmap: Bitmap,
        sourceLang: String,
        offsetX: Int = 0,
        offsetY: Int = 0
    ): List<OcrTextBlock> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = ensureRecognizerFor(sourceLang).process(image).await()
        return result.textBlocks.flatMap { block ->
            block.lines.mapNotNull { line ->
                val box = line.boundingBox ?: return@mapNotNull null
                val cleanText = line.text.trim()
                if (cleanText.isEmpty()) return@mapNotNull null
                val shifted = Rect(
                    box.left + offsetX,
                    box.top + offsetY,
                    box.right + offsetX,
                    box.bottom + offsetY
                )
                OcrTextBlock(text = cleanText, boundingBox = shifted)
            }
        }
    }

    fun close() {
        recognizer.close()
    }
}
