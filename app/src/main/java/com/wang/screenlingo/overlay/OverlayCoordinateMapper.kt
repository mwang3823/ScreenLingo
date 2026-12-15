package com.wang.screenlingo.overlay

import kotlin.math.roundToInt

data class OverlayRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int
        get() = right - left

    val height: Int
        get() = bottom - top
}

object OverlayCoordinateMapper {

    fun mapToWindow(
        rect: OverlayRect,
        captureWidth: Int,
        captureHeight: Int,
        displayWidth: Int,
        displayHeight: Int,
        windowScreenX: Int,
        windowScreenY: Int
    ): OverlayRect {
        require(captureWidth > 0 && captureHeight > 0)
        require(displayWidth > 0 && displayHeight > 0)

        val scaleX = displayWidth.toFloat() / captureWidth
        val scaleY = displayHeight.toFloat() / captureHeight
        return OverlayRect(
            left = (rect.left * scaleX).roundToInt() - windowScreenX,
            top = (rect.top * scaleY).roundToInt() - windowScreenY,
            right = (rect.right * scaleX).roundToInt() - windowScreenX,
            bottom = (rect.bottom * scaleY).roundToInt() - windowScreenY
        )
    }
}
