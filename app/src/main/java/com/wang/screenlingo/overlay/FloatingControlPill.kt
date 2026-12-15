package com.wang.screenlingo.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.data.model.DisplayMode

@Composable
fun FloatingControlPill(
    isPaused: Boolean,
    displayMode: DisplayMode,
    isMovieMode: Boolean,
    onTogglePause: () -> Unit,
    onCycleDisplayMode: () -> Unit,
    onToggleMovieMode: () -> Unit,
    onOpenRegionSelector: () -> Unit,
    onStopService: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
    ) {
        AnimatedContent(targetState = expanded, label = "pill_expand") { isExpanded ->
            if (!isExpanded) {
                // Collapsed AssistiveTouch-style pill
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC1C1C1E))
                        .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable { expanded = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = "Mở điều khiển ScreenLingo",
                        tint = if (isPaused) Color(0xFFFF9F0A) else Color(0xFF0A84FF),
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                // Expanded Dynamic Island-style toolbar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xEB1C1C1E))
                        .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    PillIconButton(
                        icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        tint = if (isPaused) Color(0xFF30D158) else Color.White,
                        contentDescription = if (isPaused) "Tiếp tục" else "Tạm dừng",
                        onClick = onTogglePause
                    )

                    PillChip(
                        text = if (isMovieMode) "Phim" else "App",
                        accent = isMovieMode,
                        onClick = onToggleMovieMode
                    )

                    PillChip(
                        text = displayMode.shortLabel,
                        accent = false,
                        onClick = onCycleDisplayMode
                    )

                    PillIconButton(
                        icon = Icons.Rounded.CropFree,
                        tint = Color.White,
                        contentDescription = "Chọn vùng",
                        onClick = {
                            expanded = false
                            onOpenRegionSelector()
                        }
                    )

                    PillIconButton(
                        icon = Icons.Rounded.ViewAgenda,
                        tint = Color(0xFF8E8E93),
                        contentDescription = "Thu gọn",
                        onClick = { expanded = false }
                    )

                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                    )

                    PillIconButton(
                        icon = Icons.Rounded.Close,
                        tint = Color(0xFFFF453A),
                        contentDescription = "Tắt dịch",
                        onClick = onStopService
                    )
                }
            }
        }
    }
}

@Composable
private fun PillIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun PillChip(
    text: String,
    accent: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (accent) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
