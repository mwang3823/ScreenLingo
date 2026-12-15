package com.wang.screenlingo.capture

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect

object ColorSampler {

    /**
     * Samples the edge pixels around [rect] to estimate the background color
     * for clean in-place text replacement, and returns a high-contrast text color.
     */
    fun sampleColorsForRect(bitmap: Bitmap, rect: Rect): Pair<Int, Int> {
        val w = bitmap.width
        val h = bitmap.height
        val x1 = (rect.left - 4).coerceIn(0, w - 1)
        val x2 = (rect.right + 4).coerceIn(0, w - 1)
        val y1 = (rect.top - 4).coerceIn(0, h - 1)
        val y2 = (rect.bottom + 4).coerceIn(0, h - 1)

        val points = listOf(
            x1 to y1,
            x2 to y1,
            x1 to y2,
            x2 to y2,
            ((x1 + x2) / 2) to y1,
            ((x1 + x2) / 2) to y2
        )

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        for ((px, py) in points) {
            val pixel = bitmap.getPixel(px, py)
            rSum += Color.red(pixel)
            gSum += Color.green(pixel)
            bSum += Color.blue(pixel)
        }
        val count = points.size
        val avgR = (rSum / count).toInt()
        val avgG = (gSum / count).toInt()
        val avgB = (bSum / count).toInt()

        val bgColor = Color.rgb(avgR, avgG, avgB)
        val luminance = (0.299 * avgR + 0.587 * avgG + 0.114 * avgB) / 255.0
        val textColor = if (luminance > 0.55) Color.BLACK else Color.WHITE
        return bgColor to textColor
    }
}
