package com.wang.screenlingo.capture

import android.graphics.Bitmap
import kotlin.math.abs

/**
 * Fast 64x32 grayscale Mean Absolute Difference detector.
 * Skips OCR completely when screen/ROI content has not meaningfully changed.
 */
class FrameDiffDetector(
    private val sampleWidth: Int = 64,
    private val sampleHeight: Int = 32,
    private val changeThresholdPercent: Float = 0.025f
) {
    private var previousSample: IntArray? = null

    fun hasSignificantChange(bitmap: Bitmap): Boolean {
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleWidth, sampleHeight, false)
        val pixels = IntArray(sampleWidth * sampleHeight)
        scaled.getPixels(pixels, 0, sampleWidth, 0, 0, sampleWidth, sampleHeight)
        if (scaled != bitmap) scaled.recycle()

        val luma = IntArray(pixels.size) { idx ->
            val p = pixels[idx]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            (r * 30 + g * 59 + b * 11) / 100
        }

        val prev = previousSample
        previousSample = luma
        if (prev == null || prev.size != luma.size) return true

        var diffSum = 0L
        for (i in luma.indices) {
            diffSum += abs(luma[i] - prev[i])
        }
        val normalizedDiff = diffSum.toFloat() / (luma.size * 255f)
        return normalizedDiff >= changeThresholdPercent
    }

    fun reset() {
        previousSample = null
    }
}
