package com.wang.screenlingo.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.data.model.DisplayMode
import com.wang.screenlingo.data.model.TranslatedBlock
import kotlin.math.roundToInt

@Composable
fun TranslationOverlayLayer(
    blocks: List<TranslatedBlock>,
    displayMode: DisplayMode,
    showBilingual: Boolean,
    captureWidthPx: Int,
    captureHeightPx: Int,
    displayWidthPx: Int,
    displayHeightPx: Int
) {
    val density = LocalDensity.current
    var windowPositionOnScreen by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionOnScreen()
                if (position != windowPositionOnScreen) {
                    windowPositionOnScreen = position
                }
            }
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val gapPx = with(density) { 6.dp.toPx() }

        blocks.forEach { block ->
            val sourceBox = block.boundingBox
            val box = OverlayCoordinateMapper.mapToWindow(
                rect = OverlayRect(
                    sourceBox.left,
                    sourceBox.top,
                    sourceBox.right,
                    sourceBox.bottom
                ),
                captureWidth = captureWidthPx,
                captureHeight = captureHeightPx,
                displayWidth = displayWidthPx,
                displayHeight = displayHeightPx,
                windowScreenX = windowPositionOnScreen.x.roundToInt(),
                windowScreenY = windowPositionOnScreen.y.roundToInt()
            )

            if (displayMode == DisplayMode.OVERLAY_REPLACE) {
                val coverInsetPx = 2
                val left = box.left - coverInsetPx
                val top = box.top - coverInsetPx
                val widthPx = (box.width + coverInsetPx * 2).coerceAtLeast(1)
                val heightPx = (box.height + coverInsetPx * 2).coerceAtLeast(1)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(left, top) }
                        .size(
                            width = with(density) { widthPx.toDp() },
                            height = with(density) { heightPx.toDp() }
                        )
                ) {
                    TranslationReplacementPatch(block)
                }
            } else if (displayMode != DisplayMode.SUBTITLE_BAR) {
                val (offsetX, offsetY) = when (displayMode) {
                    DisplayMode.ADJACENT_TOP -> {
                        val estTop = box.top - box.height.coerceAtLeast(60) - gapPx
                        val y = if (estTop < 60f) box.bottom + gapPx else estTop
                        box.left.toFloat().coerceIn(
                            8f,
                            (screenWidthPx - 240f).coerceAtLeast(8f)
                        ) to y
                    }
                    DisplayMode.ADJACENT_BOTTOM -> {
                        val estBottom = box.bottom + gapPx
                        val y = if (estBottom > screenHeightPx - 120f) {
                            (box.top - 70f).coerceAtLeast(40f)
                        } else {
                            estBottom
                        }
                        box.left.toFloat().coerceIn(
                            8f,
                            (screenWidthPx - 240f).coerceAtLeast(8f)
                        ) to y
                    }
                    DisplayMode.ADJACENT_LEFT -> {
                        val x = (box.left - 220f - gapPx).let {
                            if (it < 8f) box.right + gapPx else it
                        }
                        x.coerceIn(8f, (screenWidthPx - 220f).coerceAtLeast(8f)) to
                            box.top.toFloat()
                    }
                    DisplayMode.ADJACENT_RIGHT -> {
                        val x = (box.right + gapPx).let {
                            if (it > screenWidthPx - 220f) {
                                (box.left - 220f - gapPx).coerceAtLeast(8f)
                            } else {
                                it
                            }
                        }
                        x to box.top.toFloat()
                    }
                    else -> 0f to 0f
                }
                val bubbleShape = RoundedCornerShape(12.dp)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                        .widthIn(max = 260.dp)
                        .clip(bubbleShape)
                        .background(Color(0xD91C1C1E))
                        .border(0.5.dp, Color.White.copy(alpha = 0.18f), bubbleShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column {
                        if (showBilingual) {
                            Text(
                                text = block.originalText,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = block.translatedText,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}
