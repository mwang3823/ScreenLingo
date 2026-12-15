package com.wang.screenlingo.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.data.model.TranslatedBlock

@Composable
fun TranslationReplacementPatch(
    block: TranslatedBlock,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .clip(RectangleShape)
            .background(Color(block.backgroundColorArgb))
    ) {
        var fontSize by remember(block.id, block.translatedText, maxHeight) {
            mutableFloatStateOf((maxHeight.value * 0.82f).coerceIn(3f, 22f))
        }

        Text(
            text = block.translatedText,
            color = Color(block.textColorArgb),
            fontSize = fontSize.sp,
            lineHeight = fontSize.sp,
            textAlign = TextAlign.Start,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth(),
            onTextLayout = { result ->
                if ((result.didOverflowWidth || result.didOverflowHeight) && fontSize > 3f) {
                    val widthScale = if (result.didOverflowWidth) {
                        constraints.maxWidth / result.getLineRight(0).coerceAtLeast(1f)
                    } else {
                        1f
                    }
                    val heightScale = if (result.didOverflowHeight) {
                        constraints.maxHeight / result.getLineBottom(0).coerceAtLeast(1f)
                    } else {
                        1f
                    }
                    val scale = minOf(widthScale, heightScale).coerceIn(0.5f, 0.95f)
                    fontSize = (fontSize * scale).coerceAtLeast(3f)
                }
            }
        )
    }
}
