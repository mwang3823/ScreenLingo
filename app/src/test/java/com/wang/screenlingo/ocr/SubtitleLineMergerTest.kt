package com.wang.screenlingo.ocr

import android.graphics.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleLineMergerTest {

    @Test
    fun mergesNearbySubtitleLines() {
        val blocks = listOf(
            OcrTextBlock("Xin", Rect(10, 100, 40, 120)),
            OcrTextBlock("chào", Rect(45, 100, 90, 120)),
            OcrTextBlock("bạn", Rect(95, 100, 130, 120))
        )

        val result = SubtitleLineMerger.mergeForSubtitles(blocks)

        assertEquals(1, result.size)
        assertEquals("Xin chào bạn", result.single().text)
    }
}
