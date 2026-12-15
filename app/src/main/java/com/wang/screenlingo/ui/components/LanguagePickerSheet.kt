package com.wang.screenlingo.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.translation.LanguageOption
import com.wang.screenlingo.ui.theme.LocalIosColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    title: String,
    options: List<LanguageOption>,
    selectedCode: String,
    downloadedCodes: Set<String>,
    downloadingCode: String?,
    onSelect: (String) -> Unit,
    onDownloadModel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalIosColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn {
                items(options, key = { it.code }) { option ->
                    val isSelected = option.code == selectedCode
                    val isDownloaded = option.code == "auto" || downloadedCodes.contains(option.code)
                    val isDownloading = downloadingCode == option.code

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(option.code)
                                onDismiss()
                            }
                            .padding(vertical = 13.dp)
                    ) {
                        Column {
                            Text(
                                text = option.displayNameVi,
                                color = if (isSelected) colors.primary else colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (option.code != "auto") {
                                Text(
                                    text = if (isDownloaded) "Đã tải offline" else "Chưa tải (~30MB)",
                                    color = if (isDownloaded) colors.success else colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isDownloaded && option.code != "auto") {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.primary
                                    )
                                } else {
                                    IconButton(onClick = { onDownloadModel(option.code) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = "Tải gói offline",
                                            tint = colors.primary
                                        )
                                    }
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Đang chọn",
                                    tint = colors.primary
                                )
                            }
                        }
                    }
                    IosHairlineDivider()
                }
            }
        }
    }
}
