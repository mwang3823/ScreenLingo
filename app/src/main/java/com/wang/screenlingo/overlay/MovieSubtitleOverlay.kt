package com.wang.screenlingo.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.data.model.TranslatedBlock

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MovieSubtitleOverlay(
    blocks: List<TranslatedBlock>,
    showBilingual: Boolean,
    tapToCopy: Boolean,
    opacity: Float,
    fontSizeSp: Float,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val combinedTranslated = remember(blocks) {
        blocks.joinToString(" ") { it.translatedText }.trim()
    }
    val combinedOriginal = remember(blocks) {
        blocks.joinToString(" ") { it.originalText }.trim()
    }

    if (combinedTranslated.isEmpty()) return

    var showMenu by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = opacity.coerceIn(0.25f, 0.95f)))
                .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = {
                        if (tapToCopy) onCopyText(combinedTranslated)
                    },
                    onLongClick = { showMenu = true }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            AnimatedContent(
                targetState = combinedTranslated to combinedOriginal,
                transitionSpec = {
                    fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                },
                label = "movie_subtitle_fade"
            ) { (translated, original) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (showBilingual && original.isNotEmpty()) {
                        Text(
                            text = original,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = (fontSizeSp - 3f).coerceAtLeast(11f).sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Text(
                        text = translated,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = fontSizeSp.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.75f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 4f
                            )
                        )
                    )
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Sao chép phụ đề dịch") },
                    onClick = {
                        showMenu = false
                        onCopyText(combinedTranslated)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sao chép phụ đề gốc") },
                    onClick = {
                        showMenu = false
                        onCopyText(combinedOriginal)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sao chép song ngữ") },
                    onClick = {
                        showMenu = false
                        onCopyText("$combinedOriginal\n$combinedTranslated")
                    }
                )
            }
        }
    }
}
