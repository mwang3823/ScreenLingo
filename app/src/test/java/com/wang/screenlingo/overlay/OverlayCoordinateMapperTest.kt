package com.wang.screenlingo.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayCoordinateMapperTest {

    @Test
    fun scalesCaptureCoordinatesToWindowSize() {
        val result = OverlayCoordinateMapper.mapToWindow(
            rect = OverlayRect(100, 200, 300, 400),
            captureWidth = 1000,
            captureHeight = 2000,
            displayWidth = 500,
            displayHeight = 1000,
            windowScreenX = 0,
            windowScreenY = 0
        )

        assertEquals(OverlayRect(50, 100, 150, 200), result)
    }

    @Test
    fun offsetsCoordinatesByWindowScreenOrigin() {
        val result = OverlayCoordinateMapper.mapToWindow(
            rect = OverlayRect(100, 200, 300, 400),
            captureWidth = 1000,
            captureHeight = 2000,
            displayWidth = 1000,
            displayHeight = 2000,
            windowScreenX = 20,
            windowScreenY = 30
        )

        assertEquals(OverlayRect(80, 170, 280, 370), result)
    }

    @Test
    fun subtractsSystemInsetWithoutScalingTheCaptureToContentHeight() {
        val result = OverlayCoordinateMapper.mapToWindow(
            rect = OverlayRect(200, 600, 400, 680),
            captureWidth = 1280,
            captureHeight = 2856,
            displayWidth = 1280,
            displayHeight = 2856,
            windowScreenX = 0,
            windowScreenY = 156
        )

        assertEquals(OverlayRect(200, 444, 400, 524), result)
    }
}
