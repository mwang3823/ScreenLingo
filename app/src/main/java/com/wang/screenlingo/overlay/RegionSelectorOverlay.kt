package com.wang.screenlingo.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.data.model.NormalizedRect

@Composable
fun RegionSelectorOverlay(
    initialRect: NormalizedRect,
    onConfirm: (NormalizedRect) -> Unit,
    onCancel: () -> Unit
) {
    var left by remember { mutableFloatStateOf(initialRect.left) }
    var top by remember { mutableFloatStateOf(initialRect.top) }
    var right by remember { mutableFloatStateOf(initialRect.right) }
    var bottom by remember { mutableFloatStateOf(initialRect.bottom) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val dx = dragAmount.x / size.width.toFloat()
                    val dy = dragAmount.y / size.height.toFloat()
                    val w = right - left
                    val h = bottom - top
                    val newLeft = (left + dx).coerceIn(0f, 1f - w)
                    val newTop = (top + dy).coerceIn(0f, 1f - h)
                    left = newLeft
                    right = newLeft + w
                    top = newTop
                    bottom = newTop + h
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rectOffset = Offset(left * size.width, top * size.height)
            val rectSize = Size((right - left) * size.width, (bottom - top) * size.height)
            drawRect(
                color = Color(0x220A84FF),
                topLeft = rectOffset,
                size = rectSize
            )
            drawRect(
                color = Color(0xFF0A84FF),
                topLeft = rectOffset,
                size = rectSize,
                style = Stroke(width = 6f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
                .background(Color(0xEB1C1C1E), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Kéo khung vào vùng phụ đề",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            TextButton(onClick = onCancel) {
                Text("Huỷ", color = Color(0xFFFF453A))
            }
            Button(
                onClick = { onConfirm(NormalizedRect(left, top, right, bottom)) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF)),
                shape = RoundedCornerShape(50)
            ) {
                Text("Xong", color = Color.White)
            }
        }
    }
}
