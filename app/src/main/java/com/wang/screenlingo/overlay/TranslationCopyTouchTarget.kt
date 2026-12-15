package com.wang.screenlingo.overlay

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.wang.screenlingo.data.model.TranslatedBlock

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TranslationCopyTouchTarget(
    block: TranslatedBlock,
    onCopyText: (String) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = { onCopyText(block.translatedText) },
                onLongClick = { showMenu = true }
            )
    ) {
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text("Sao chép bản dịch") },
                onClick = {
                    showMenu = false
                    onCopyText(block.translatedText)
                }
            )
            DropdownMenuItem(
                text = { Text("Sao chép văn bản gốc") },
                onClick = {
                    showMenu = false
                    onCopyText(block.originalText)
                }
            )
            DropdownMenuItem(
                text = { Text("Sao chép cả hai") },
                onClick = {
                    showMenu = false
                    onCopyText("${block.originalText}\n${block.translatedText}")
                }
            )
        }
    }
}
