# ScreenLingo — Đặc Tả Kỹ Thuật & Thư Viện Google AI

> Tài liệu kỹ thuật khớp với cấu hình hiện tại của project `/Users/mwang/TOOL_CODE/app`:
> - `AGP`: `9.1.1` | `Kotlin`: `2.2.10` | `Compose BOM`: `2024.09.00`
> - `minSdk`: `24` | `targetSdk`: `36` | `compileSdk`: `36`

---

## 1. Thư viện Google AI & Hệ sinh thái đề xuất

### 1.1 Bộ thư viện cốt lõi (Chạy On-Device, Realtime, Miễn phí)

1. **Google ML Kit Text Recognition v2 (OCR đa ngôn ngữ)**:
   - Latin: `com.google.mlkit:text-recognition:16.0.1`
   - Trung (Chinese): `com.google.mlkit:text-recognition-chinese:16.0.1`
   - Nhật (Japanese): `com.google.mlkit:text-recognition-japanese:16.0.1`
   - Hàn (Korean): `com.google.mlkit:text-recognition-korean:16.0.1`
   - Devanagari (tuỳ chọn mở rộng): `com.google.mlkit:text-recognition-devanagari:16.0.1`
   - *Lợi ích*: Nhận diện chữ trực tiếp trên thiết bị, trả về từng khối (`TextBlock`) và dòng (`Line`) kèm toạ độ `Rect` chính xác để vẽ ghi đè hoặc neo bên cạnh.

2. **Google ML Kit Language Identification**:
   - `com.google.mlkit:language-id:17.0.6`
   - *Lợi ích*: Tự động nhận diện ngôn ngữ đang hiển thị trên màn hình (< 5ms) để chọn đúng translator và bỏ qua nếu đoạn chữ đã là ngôn ngữ đích (ví dụ Tiếng Việt).

3. **Google ML Kit On-Device Translation**:
   - `com.google.mlkit:translate:17.0.3`
   - *Lợi ích*: Hỗ trợ 50+ ngôn ngữ (bao gồm `TranslateLanguage.VIETNAMESE`, `ENGLISH`, `CHINESE`, `JAPANESE`, `KOREAN`, `FRENCH`, `GERMAN`, `SPANISH`, `THAI`...). Sau khi tải gói (~30MB/ngôn ngữ), quá trình dịch chạy hoàn toàn offline trong **10–40ms**, lý tưởng cho **xem phim realtime**.

4. **Google Play Services Coroutines Bridge**:
   - `org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1`
   - Cho phép gọi `.await()` trên các `Task<T>` của ML Kit một cách sạch sẽ trong `CoroutineScope`.

5. **Lưu trữ cài đặt & Trạng thái**:
   - `androidx.datastore:datastore-preferences:1.1.1` (Lưu cặp ngôn ngữ, vị trí hiển thị, preset, độ mờ nền, bật/tắt auto-start).
   - `androidx.compose.material:material-icons-extended` (bổ sung icon tối giản nét mảnh tương thích style iOS).

### 1.2 Thư viện Tuỳ chọn Nâng cao (Online AI / Context-Aware)

Khi người dùng bật chế độ **"Dịch AI Ngữ Cảnh (Online)"** (dành cho hội thoại phim nhiều thành ngữ/slang hoặc truyện tranh cần tự nhiên hơn):
- **Google Gemini API (Android SDK / REST)**: `com.google.ai.client.generativeai:generativeai` hoặc gọi trực tiếp Gemini Flash-Lite REST endpoint với prompt tối giản cho phụ đề + LRU Cache để tiết kiệm quota.
- Cơ chế fallback tự động: nếu mất mạng hoặc quá 600ms chưa phản hồi → tự chuyển về **ML Kit On-Device** ngay lập tức để không làm gián đoạn việc xem phim.

### 1.3 Gợi ý cập nhật `gradle/libs.versions.toml`

```toml
[versions]
# ... giữ nguyên cấu hình hiện tại ...
mlkitTextRecognition = "16.0.1"
mlkitLanguageId = "17.0.6"
mlkitTranslate = "17.0.3"
coroutinesPlayServices = "1.8.1"
datastore = "1.1.1"
lifecycleService = "2.8.7"

[libraries]
mlkit-text-latin = { group = "com.google.mlkit", name = "text-recognition", version.ref = "mlkitTextRecognition" }
mlkit-text-chinese = { group = "com.google.mlkit", name = "text-recognition-chinese", version.ref = "mlkitTextRecognition" }
mlkit-text-japanese = { group = "com.google.mlkit", name = "text-recognition-japanese", version.ref = "mlkitTextRecognition" }
mlkit-text-korean = { group = "com.google.mlkit", name = "text-recognition-korean", version.ref = "mlkitTextRecognition" }
mlkit-language-id = { group = "com.google.mlkit", name = "language-id", version.ref = "mlkitLanguageId" }
mlkit-translate = { group = "com.google.mlkit", name = "translate", version.ref = "mlkitTranslate" }
kotlinx-coroutines-play-services = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-play-services", version.ref = "coroutinesPlayServices" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
androidx-lifecycle-service = { group = "androidx.lifecycle", name = "lifecycle-service", version.ref = "lifecycleService" }
```

*(Lưu ý khi triển khai thực tế: kiểm tra version mới nhất trên Maven Google tại thời điểm sync Gradle).*

---

## 2. Quyền & Yêu cầu Hệ thống (`targetSdk = 36`)

Trong `AndroidManifest.xml` cần khai báo:

```xml
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.INTERNET" />
```

Và khai báo Service chuẩn Android 14+ / 15 / 16:

```xml
<service
    android:name=".service.ScreenTranslationService"
    android:exported="false"
    android:foregroundServiceType="mediaProjection" />

<service
    android:name=".service.ScreenLingoTileService"
    android:exported="true"
    android:icon="@drawable/ic_tile_translate"
    android:label="@string/tile_label"
    android:permission="android.permission.BIND_QUICK_SETTINGS_TILE">
    <intent-filter>
        <action android:name="android.service.quicksettings.action.QS_TILE" />
    </intent-filter>
</service>
```

### Lưu ý quan trọng cho Android 14–16 (`targetSdk 36`):
1. Phải gọi `startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)` **trước** khi gọi `mediaProjectionManager.getMediaProjection(resultCode, data)`.
2. Bắt buộc đăng ký `MediaProjection.Callback` (`onStop()` / `onCapturedContentVisibilityChanged()` / `onCapturedContentResize()`) để dọn dẹp `VirtualDisplay`, `ImageReader` và tự tắt overlay khi hệ thống thu hồi quyền quay màn hình.
3. Khi người dùng xoay ngang màn hình xem phim (`Configuration.ORIENTATION_LANDSCAPE`), `onConfigurationChanged` trong Service hoặc `ComponentCallbacks` phải **resize `VirtualDisplay` và tạo lại `ImageReader`** theo `WindowMetrics` mới để không bị méo khung hình hoặc lệch toạ độ OCR!

---

## 3. Cấu trúc Package Đề Xuất (`com.wang.screenlingo`)

```text
com.wang.screenlingo/
├── ScreenLingoApp.kt                  # Application class (khởi tạo DI/Singleton nhẹ & NotificationChannel)
├── MainActivity.kt                    # Entry point: Auto-start check, Permission launcher, Navigation
├── data/
│   ├── model/
│   │   ├── DisplayMode.kt             # OVERLAY_REPLACE, ADJACENT_TOP/BOTTOM/LEFT/RIGHT, SUBTITLE_BAR
│   │   ├── TranslationPreset.kt       # APP_READER, MOVIE_REALTIME, REGION_SELECT
│   │   ├── TranslationSettings.kt     # Ngôn ngữ nguồn/đích, opacity, fontSize, autoStart, tapToCopy
│   │   └── TranslatedBlock.kt         # id, originalText, translatedText, boundingBox, bgColor, textColor
│   └── repository/
│       └── SettingsRepository.kt      # DataStore Preferences wrapper (Flow<TranslationSettings>)
├── capture/
│   ├── ScreenCaptureManager.kt        # MediaProjection + VirtualDisplay + ImageReader lifecycle
│   ├── FrameDiffDetector.kt           # Tính dHash / MAD trên vùng ROI để bỏ qua frame giống nhau
│   └── ColorSampler.kt                # Lấy mẫu màu nền quanh boundingBox cho chế độ Ghi đè
├── ocr/
│   ├── OcrEngine.kt                   # Wrapper ML Kit TextRecognition v2 (chuyển đổi script theo ngôn ngữ)
│   └── SubtitleLineMerger.kt          # Gom các dòng phụ đề gần nhau theo Y & X thành câu hoàn chỉnh
├── translation/
│   ├── LanguageDetector.kt            # ML Kit Language Identification
│   ├── TranslationEngine.kt           # Interface chung cho ML Kit On-Device & Online Hybrid
│   ├── MlKitTranslationEngine.kt      # Pool Translator + quản lý tải model offline
│   └── TranslationCache.kt            # LRU Cache + Fuzzy Match (Levenshtein ≥ 92%) chống nhấp nháy
├── overlay/
│   ├── OverlayLifecycleOwner.kt       # LifecycleOwner + SavedStateRegistryOwner cho ComposeView trong Service
│   ├── FloatingControlPill.kt         # Viên thuốc điều khiển nổi (thu gọn sát mép, Pause/Play, Đổi mode)
│   ├── TranslationOverlayLayer.kt     # Render OVERLAY_REPLACE / ADJACENT (Top/Bottom/Left/Right)
│   ├── MovieSubtitleOverlay.kt        # Thanh phụ đề xem phim Realtime + Song ngữ + Tap to Copy
│   ├── RegionSelectorOverlay.kt       # Khung kéo chọn vùng ROI trên màn hình
│   └── CopyToastPill.kt               # Pill thông báo "Đã sao chép" kiểu Dynamic Island
├── service/
│   ├── ScreenTranslationService.kt    # ForegroundService điều phối Capture -> Diff -> OCR -> Translate -> Overlay
│   └── ScreenLingoTileService.kt      # Quick Settings Tile 1-chạm
└── ui/
    ├── theme/
    │   ├── Color.kt                   # Bộ token iOS Light & Dark
    │   ├── Theme.kt                   # ScreenLingoTheme (mặc định tắt Dynamic Color để giữ chất iOS)
    │   └── Type.kt                    # Typography iOS-inspired
    ├── components/
    │   ├── IosGroupedCard.kt          # Card bo góc 16dp, hairline divider 0.5dp
    │   ├── IosSwitch.kt               # Công tắc gạt màu xanh lá #34C759 có spring animation
    │   └── LanguagePickerSheet.kt     # Bottom sheet chọn ngôn ngữ + trạng thái tải model offline
    └── home/
        ├── HomeScreen.kt              # Màn hình chính tối giản
        ├── HomeViewModel.kt           # StateFlow kết nối SettingsRepository & Service state
        └── PermissionOnboardingSheet.kt # Hướng dẫn cấp 2 quyền nhanh gọn
```

---

## 4. Tối ưu Hiệu năng & Độ trễ cho Chế độ Xem Phim Realtime

| Giai đoạn | Ngân sách thời gian (Mục tiêu) | Kỹ thuật tối ưu |
| :--- | :--- | :--- |
| Chụp frame & Crop ROI | `~5–10 ms` | Dùng `ImageReader.acquireLatestImage()`, copy đúng vùng ROI (`Bitmap.createBitmap` tái sử dụng buffer nếu kích thước không đổi), đóng `Image` ngay trong `try/finally`. |
| Frame Diffing (Gate) | `~2–4 ms` | Downscale ROI xuống `64x32` trên buffer nhỏ; nếu MAD < ngưỡng → **kết thúc chu kỳ ngay (0ms OCR, 0ms Dịch)**. |
| ML Kit Text Recognition | `~50–120 ms` | Chỉ chạy trên phần ROI thay vì toàn màn hình 1080p/2K; chỉ nạp 1 `TextRecognizer` tương ứng ngôn ngữ nguồn đã chọn (hoặc Latin mặc định). |
| ML Kit Translate + Cache | `~1–30 ms` | Nếu câu khớp cache / fuzzy ≥ 92% → `0 ms`; nếu câu mới → dịch on-device không qua mạng. |
| Render Overlay Compose | `< 16 ms` | Dùng `StateFlow` truyền danh sách `TranslatedBlock`, hạn chế recompose bằng `key(block.id)` và `graphicsLayer` cho hiệu ứng mờ/hiện. |
| **Tổng độ trễ End-to-End** | **`~80–180 ms`** | Đáp ứng mượt mà tốc độ chuyển thoại phim (~1.5–4 giây/câu) mà không gây giật video hay nóng máy. |
