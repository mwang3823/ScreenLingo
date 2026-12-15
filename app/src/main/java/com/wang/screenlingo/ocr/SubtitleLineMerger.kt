package com.wang.screenlingo.ocr

import android.graphics.Rect
import kotlin.math.max
import kotlin.math.min

/**
 * Merges nearby OCR blocks (common in movie subtitles where 2 lines are split)
 * into a single coherent sentence block for natural translation.
 */
object SubtitleLineMerger {

    fun mergeForSubtitles(blocks: List<OcrTextBlock>): List<OcrTextBlock> {
        if (blocks.size <= 1) return blocks
        val sorted = blocks.sortedWith(compareBy({ it.boundingBox.top }, { it.boundingBox.left }))
        val groups = mutableListOf<MutableList<OcrTextBlock>>()

        sorted.forEach { block ->
            val matchingGroup = groups.firstOrNull { group ->
                group.any { existing -> areNearby(existing.boundingBox, block.boundingBox) }
            }
            if (matchingGroup != null) {
                matchingGroup += block
            } else {
                groups += mutableListOf(block)
            }
        }

        return groups.mapNotNull { group ->
            val mergedText = group.joinToString(" ") {
                it.text.replace(Regex("\\s+"), " ").trim()
            }.trim()
            if (mergedText.isEmpty()) return@mapNotNull null

            var left = Int.MAX_VALUE
            var top = Int.MAX_VALUE
            var right = Int.MIN_VALUE
            var bottom = Int.MIN_VALUE
            group.forEach { block ->
                left = min(left, block.boundingBox.left)
                top = min(top, block.boundingBox.top)
                right = max(right, block.boundingBox.right)
                bottom = max(bottom, block.boundingBox.bottom)
            }
            OcrTextBlock(text = mergedText, boundingBox = Rect(left, top, right, bottom))
        }
    }

    private fun areNearby(a: Rect, b: Rect): Boolean {
        val aWidth = (a.right - a.left).coerceAtLeast(1)
        val bWidth = (b.right - b.left).coerceAtLeast(1)
        val aHeight = (a.bottom - a.top).coerceAtLeast(1)
        val bHeight = (b.bottom - b.top).coerceAtLeast(1)

        val verticalGap = maxOf(0, a.top - b.bottom, b.top - a.bottom)
        val horizontalGap = maxOf(0, a.left - b.right, b.left - a.right)
        val verticalAllowed = (max(aHeight, bHeight) * 1.5f).toInt()
        val horizontalAllowed = (max(aWidth, bWidth) * 1.5f).toInt()

        return verticalGap <= verticalAllowed && horizontalGap <= horizontalAllowed
    }
}
