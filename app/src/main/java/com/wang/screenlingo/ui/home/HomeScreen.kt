package com.wang.screenlingo.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wang.screenlingo.data.model.DisplayMode
import com.wang.screenlingo.data.model.TranslationPreset
import com.wang.screenlingo.translation.SupportedLanguages
import com.wang.screenlingo.ui.components.IosGroupedCard
import com.wang.screenlingo.ui.components.IosHairlineDivider
import com.wang.screenlingo.ui.components.IosSectionHeader
import com.wang.screenlingo.ui.components.IosSettingRow
import com.wang.screenlingo.ui.components.IosSwitch
import com.wang.screenlingo.ui.components.LanguagePickerSheet
import com.wang.screenlingo.ui.theme.LocalIosColors

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onToggleTranslation: () -> Unit
) {
    val colors = LocalIosColors.current
    val settings by viewModel.settings.collectAsState()
    val isRunning by viewModel.isServiceRunning.collectAsState()
    val downloaded by viewModel.downloadedLanguages.collectAsState()
    val downloadingCode by viewModel.downloadingCode.collectAsState()

    var pickingSource by remember { mutableStateOf(false) }
    var pickingTarget by remember { mutableStateOf(false) }
    var showDisplayModeMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 32.dp)
    ) {
        // iOS Large Title Header
        Text(
            text = "ScreenLingo",
            color = colors.textPrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = "Dịch màn hình & phụ đề phim realtime",
            color = colors.textSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Hero Action Card
        IosGroupedCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) colors.success else colors.textSecondary)
                    )
                    Text(
                        text = if (isRunning) "Đang dịch màn hình" else "Sẵn sàng dịch",
                        color = if (isRunning) colors.success else colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onToggleTranslation,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) colors.destructive else colors.primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isRunning) "Dừng dịch màn hình" else "Bật dịch màn hình",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            IosHairlineDivider()

            IosSettingRow(
                title = "Tự dịch khi mở app",
                subtitle = "Tự động kích hoạt ngay khi vào ứng dụng"
            ) {
                IosSwitch(
                    checked = settings.autoStartOnOpen,
                    onCheckedChange = viewModel::setAutoStart
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Language Pair Pill Card
        IosGroupedCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { pickingSource = true }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = SupportedLanguages.nameOf(settings.sourceLang),
                        color = colors.primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = viewModel::swapLanguages,
                    enabled = settings.sourceLang != "auto"
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Đổi chiều ngôn ngữ",
                        tint = if (settings.sourceLang != "auto") colors.textPrimary else colors.textSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { pickingTarget = true }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = SupportedLanguages.nameOf(settings.targetLang),
                        color = colors.primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Presets
        IosSectionHeader("Chế độ nhanh")
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TranslationPreset.entries.forEach { preset ->
                val selected = settings.preset == preset
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) colors.primary else colors.surfaceCard)
                        .clickable { viewModel.applyPreset(preset) }
                        .padding(vertical = 12.dp, horizontal = 6.dp)
                ) {
                    Text(
                        text = preset.labelVi,
                        color = if (selected) Color.White else colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = preset.subtitleVi,
                        color = if (selected) Color.White.copy(alpha = 0.8f) else colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Display & Copy Settings
        IosSectionHeader("Hiển thị & Sao chép")
        IosGroupedCard {
            Box {
                IosSettingRow(
                    title = "Vị trí bản dịch",
                    subtitle = "Ghi đè hoặc đặt cạnh văn bản gốc",
                    onClick = { showDisplayModeMenu = true }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = settings.displayMode.labelVi,
                            color = colors.primary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showDisplayModeMenu,
                    onDismissRequest = { showDisplayModeMenu = false }
                ) {
                    DisplayMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.labelVi) },
                            onClick = {
                                viewModel.setDisplayMode(mode)
                                showDisplayModeMenu = false
                            }
                        )
                    }
                }
            }

            IosHairlineDivider()

            IosSettingRow(
                title = "Chạm 1 lần để Copy",
                subtitle = "Nhấn giữ để chọn copy gốc hoặc song ngữ"
            ) {
                IosSwitch(
                    checked = settings.tapToCopy,
                    onCheckedChange = viewModel::setTapToCopy
                )
            }

            IosHairlineDivider()

            IosSettingRow(
                title = "Hiện song ngữ (Gốc + Dịch)",
                subtitle = "Hữu ích khi xem phim học ngoại ngữ"
            ) {
                IosSwitch(
                    checked = settings.showBilingual,
                    onCheckedChange = viewModel::setShowBilingual
                )
            }

            IosHairlineDivider()

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Độ mờ nền phụ đề", color = colors.textPrimary, fontSize = 15.sp)
                    Text("${(settings.subtitleOpacity * 100).toInt()}%", color = colors.textSecondary, fontSize = 14.sp)
                }
                Slider(
                    value = settings.subtitleOpacity,
                    onValueChange = viewModel::setSubtitleOpacity,
                    valueRange = 0.25f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary
                    )
                )
            }

            IosHairlineDivider()

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cỡ chữ phụ đề phim", color = colors.textPrimary, fontSize = 15.sp)
                    Text("${settings.subtitleFontSizeSp.toInt()} sp", color = colors.textSecondary, fontSize = 14.sp)
                }
                Slider(
                    value = settings.subtitleFontSizeSp,
                    onValueChange = viewModel::setSubtitleFontSize,
                    valueRange = 13f..26f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // AI Engine Info
        IosSectionHeader("Công nghệ AI Google")
        IosGroupedCard {
            IosSettingRow(
                title = "Bộ nhận diện & Dịch",
                subtitle = "Google ML Kit On-Device (Offline & Realtime)"
            ) {
                Text(
                    text = "${downloaded.size} gói offline",
                    color = colors.success,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    if (pickingSource) {
        LanguagePickerSheet(
            title = "Chọn ngôn ngữ nguồn",
            options = SupportedLanguages.allSourceOptions,
            selectedCode = settings.sourceLang,
            downloadedCodes = downloaded,
            downloadingCode = downloadingCode,
            onSelect = viewModel::setSourceLanguage,
            onDownloadModel = viewModel::downloadLanguageModel,
            onDismiss = { pickingSource = false }
        )
    }

    if (pickingTarget) {
        LanguagePickerSheet(
            title = "Chọn ngôn ngữ đích",
            options = SupportedLanguages.allTargetOptions,
            selectedCode = settings.targetLang,
            downloadedCodes = downloaded,
            downloadingCode = downloadingCode,
            onSelect = viewModel::setTargetLanguage,
            onDownloadModel = viewModel::downloadLanguageModel,
            onDismiss = { pickingTarget = false }
        )
    }
}
