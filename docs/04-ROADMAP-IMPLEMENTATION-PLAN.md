# ScreenLingo — Lộ Trình Triển Khai & Kiểm Thử (Implementation Roadmap)

Kế hoạch chia làm **6 Phase** rõ ràng để có thể build, chạy thử và kiểm chứng chất lượng theo từng chặng trên thiết bị Android thật hoặc Emulator.

---

## Phase 1: Nền tảng iOS Theme & Màn hình chính tối giản
**Mục tiêu**: Thay thế giao diện mặc định bằng hệ thống thiết kế iOS tối giản, lưu trữ cấu hình, sẵn sàng kết nối Service.
- [ ] Cập nhật `gradle/libs.versions.toml` và `app/build.gradle.kts` (thêm ML Kit, DataStore, Lifecycle Service, Icons Extended).
- [ ] Xây dựng `ui/theme/Color.kt`, `Theme.kt`, `Type.kt` theo bảng màu Light/Dark iOS HIG (tắt Dynamic Color mặc định).
- [ ] Tạo các component chuẩn iOS: `IosGroupedCard`, `IosSwitch`, `IosSegmentedControl`, `LanguagePickerSheet`.
- [ ] Xây dựng `TranslationSettings` & `SettingsRepository` (DataStore Preferences) với đầy đủ các trường:
  - `autoStartOnOpen` (mặc định `true`)
  - `sourceLang` (`"auto"` hoặc mã ngôn ngữ) & `targetLang` (`"vi"`)
  - `displayMode` (`OVERLAY_REPLACE`, `ADJACENT_TOP`, `ADJACENT_BOTTOM`, `ADJACENT_LEFT`, `ADJACENT_RIGHT`, `SUBTITLE_BAR`)
  - `preset` (`APP_READER`, `MOVIE_REALTIME`, `REGION_SELECT`)
  - `showBilingual`, `tapToCopy`, `subtitleOpacity`, `subtitleFontSize`
- [ ] Hoàn thiện `HomeScreen` tối giản + `PermissionOnboardingSheet` (Overlay + Screen Capture + Notification).

---

## Phase 2: Tích hợp Google ML Kit AI (OCR + Language ID + Offline Translate)
**Mục tiêu**: Xây dựng engine AI chạy hoàn toàn trên thiết bị, hỗ trợ đa ngôn ngữ và tải gói offline mượt mà.
- [ ] `OcrEngine`: Hỗ trợ Latin, Trung, Nhật, Hàn qua ML Kit Text Recognition v2.
- [ ] `SubtitleLineMerger`: Gộp các dòng chữ gần nhau thành câu hoàn chỉnh theo khoảng cách Y/X.
- [ ] `LanguageDetector`: Tự nhận diện ngôn ngữ nguồn, lọc bỏ text đã trùng ngôn ngữ đích.
- [ ] `MlKitTranslationEngine`: Quản lý vòng đời `Translator`, kiểm tra & tải model ngôn ngữ (~30MB), hiển thị tiến trình tải ngay trong `LanguagePickerSheet`.
- [ ] `TranslationCache`: LRU Cache 500 mục + chuẩn hoá văn bản + Fuzzy Match (Levenshtein ≥ 92%).
- [ ] Viết Unit Test cho `SubtitleLineMerger` và `TranslationCache`.

---

## Phase 3: Screen Capture Pipeline & Auto-Start Service
**Mục tiêu**: Mở app → xin/kích hoạt `MediaProjection` → thu nhỏ app và bắt đầu chụp màn hình an toàn trên Android 7–16 (`targetSdk 36`).
- [ ] Khai báo quyền & `ScreenTranslationService` (`foregroundServiceType="mediaProjection"`) trong `AndroidManifest.xml`.
- [ ] `ScreenCaptureManager`: Tạo một `VirtualDisplay` + `ImageReader` cho mỗi phiên MediaProjection; xử lý `onCapturedContentResize` (chế độ chia sẻ một app) và resize display hiện hữu khi đổi kích thước/xoay màn hình, không tạo VirtualDisplay lần hai.
- [ ] Luồng **Mở app → Tự dịch**:
  - Kiểm tra quyền Overlay. Nếu đủ quyền và `autoStartOnOpen = true`, tự bật dialog xin `MediaProjection` ngay khi mở `MainActivity`, sau khi người dùng chấp nhận → khởi chạy `ScreenTranslationService` và `moveTaskToBack(true)`.
- [ ] `ScreenLingoTileService`: Quick Settings Tile bật/tắt dịch nhanh từ thanh thông báo.

---

## Phase 4: Floating Overlay Engine & 4+ Chế độ Hiển thị + Copy
**Mục tiêu**: Hiển thị kết quả dịch đẹp mắt theo cấu hình và cho phép Copy chỉ với 1 chạm.
- [ ] `OverlayLifecycleOwner`: Hỗ trợ `ComposeView` chạy mượt trong Service `WindowManager`.
- [ ] `FloatingControlPill`: Viên thuốc điều khiển nổi (thu gọn sát mép, kéo thả, nút Pause/Play, chuyển Preset, đổi Display Mode nhanh, chọn vùng ROI, đóng).
- [ ] `TranslationOverlayLayer`:
  - `OVERLAY_REPLACE`: Dùng `ColorSampler` lấy màu nền quanh `boundingBox` gốc + chữ dịch tương phản tự động co kích thước.
  - `ADJACENT` (`TOP` / `BOTTOM` / `LEFT` / `RIGHT`): Bong bóng iOS kính mờ + Smart Edge Clamping tránh tràn viền màn hình.
- [ ] Xử lý chống OCR đọc nhầm overlay của chính mình (masking các Rect đang hiển thị trước khi gửi bitmap vào ML Kit hoặc ẩn 1 frame khi quét toàn màn hình).
- [ ] Cơ chế Copy:
  - Tap 1 lần → Copy bản dịch + Haptic + `CopyToastPill` (`"Đã sao chép"`).
  - Long-press → iOS Context Menu (Copy dịch / Copy gốc / Copy song ngữ / Mở sheet chọn từng từ).

---

## Phase 5: Tối ưu Chế độ Xem Phim Realtime (Movie Mode)
**Mục tiêu**: Đạt độ trễ < 250ms, không nhấp nháy phụ đề, không nóng máy khi xem phim dài.
- [ ] `FrameDiffDetector`: Tính MAD / dHash trên vùng ROI với chu kỳ ~180ms; bỏ qua frame nếu không có thay đổi đáng kể.
- [ ] `RegionSelectorOverlay`: Giao diện kéo khung chọn vùng phụ đề trực quan trên màn hình (lưu tỉ lệ `%` theo cả Portrait & Landscape).
- [ ] `MovieSubtitleOverlay`: Thanh phụ đề tối giản kiểu rạp phim, hỗ trợ song ngữ, chỉnh độ mờ nền (`0%–90%`), cỡ chữ (`14sp–24sp`), hiệu ứng crossfade 100ms mượt mà.
- [ ] *(Tuỳ chọn nâng cao)* Thêm Adapter **Online AI (Gemini Flash-Lite)** với cơ chế timeout fallback 600ms về ML Kit để giữ realtime tuyệt đối.

---

## Phase 6: Kiểm thử thực tế & Polish (QA Checklist)
- [ ] **Độ trễ & FPS**: Đo end-to-end latency trong `Movie Mode` trên video YouTube/Anime (mục tiêu < 250ms, không drop frame video phát nền).
- [ ] **Xoay màn hình (Portrait ↔ Landscape)**: Đảm bảo `VirtualDisplay`, vùng ROI và vị trí `FloatingControlPill` / `MovieSubtitleOverlay` thích ứng đúng `WindowMetrics` mới.
- [ ] **Chạm xuyên qua Overlay**: Người dùng vẫn tua video, bấm Play/Pause, cuộn web bình thường khi overlay đang hiển thị.
- [ ] **Kiểm tra Bộ nhớ & Pin**: Đảm bảo `Image.close()` luôn chạy ở mọi nhánh lỗi, không rò rỉ `Bitmap` hay `WindowManager` view khi tắt Service.
- [ ] **Kiểm tra Light/Dark Mode & Accessibility**: Độ tương phản chữ ≥ 4.5:1 trên cả nền sáng/tối và nền video phức tạp; vùng chạm tối thiểu `44dp`.
