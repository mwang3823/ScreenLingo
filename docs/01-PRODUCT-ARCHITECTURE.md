# ScreenLingo — Kiến Trúc Sản Phẩm & Luồng Dịch Màn Hình Realtime

> Tài liệu định hướng sản phẩm và kiến trúc xử lý cho ứng dụng **ScreenLingo** (`com.wang.screenlingo`, Android `minSdk 24` / `targetSdk 36`).

---

## 1. Mục tiêu cốt lõi & Trải nghiệm "Mở app → Tự dịch"

Người dùng yêu cầu trải nghiệm **tức thì, tối giản và không rườm rà**:
1. **Mở app → Tự kích hoạt (Auto-Start Flow)**:
   - Ngay khi mở app lần đầu: hướng dẫn cấp đúng 2 quyền cần thiết theo từng bước tối giản kiểu iOS (`Overlay` + `Screen Capture`).
   - Từ lần mở thứ 2 trở đi (khi bật tuỳ chọn *"Tự dịch khi mở app"*): app tự động xin/khôi phục phiên `MediaProjection`, kích hoạt thanh điều khiển nổi (**Floating Pill**) và **thu nhỏ app về nền** (hoặc chuyển sang trạng thái sẵn sàng) để dịch ngay nội dung trên màn hình hiện tại.
   - Hỗ trợ **Quick Settings Tile** (kéo thanh trạng thái Android bấm 1 chạm) để bật/tắt dịch màn hình từ bất kỳ ứng dụng nào (YouTube, Netflix, Manga, Game, Trình duyệt) mà không cần mở lại app.
2. **Dịch nhanh, chính xác & chạy Offline/Realtime**:
   - Mặc định dùng bộ **Google ML Kit On-Device AI** (Text Recognition v2 + Language ID + On-device Translation) để đạt độ trễ thấp (~120–250ms/khung hình) và không tốn chi phí API hay phụ thuộc mạng khi xem phim.
   - Hỗ trợ chế độ **Smart Hybrid (Tuỳ chọn Online)**: dùng Google Gemini / Cloud Translation khi người dùng cần dịch ngữ cảnh phức tạp (phim nhiều tiếng lóng, hội thoại ngắn) kết hợp cache câu để không lặp request.

---

## 2. Kiến trúc tổng thể (Pipeline 5 tầng)

```mermaid
flowchart LR
    A["1. Screen Capture<br/>MediaProjection + ImageReader"] --> B["2. Frame Gate & ROI<br/>Crop vùng + Frame Diff"]
    B -->|"Có thay đổi text"| C["3. Google ML Kit OCR<br/>TextRecognition v2"]
    B -->|"Không đổi"| B_SKIP["Bỏ qua frame"]
    C --> D["4. Language ID & Translate<br/>ML Kit Translate + LRU Cache"]
    D --> E["5. Floating Overlay Engine<br/>Overlay / Adjacent / Movie Subtitle"]
    E --> F["Tap / Long-press<br/>Copy nhanh & Song ngữ"]
```

### Chi tiết từng tầng:

1. **Screen Capture (`capture/`)**:
   - Dùng `MediaProjectionManager` tạo `VirtualDisplay` gắn với `ImageReader` (`PixelFormat.RGBA_8888`, `maxImages = 2`).
   - Hỗ trợ tự động cập nhật kích thước `VirtualDisplay` khi người dùng **xoay ngang màn hình (Landscape)** để xem phim toàn màn hình.
   - **Quan trọng**: Tự động loại trừ hoặc ẩn tạm thời lớp overlay của chính ScreenLingo (hoặc lọc bỏ bounding box trùng toạ độ overlay / dùng `DisplayManager` flags hoặc kỹ thuật ẩn lớp text dịch trong `WindowManager` / vùng exclude) để **OCR không đọc nhầm chính chữ đã dịch** gây vòng lặp dịch chồng lặp!
     - *Giải pháp thực tế tối ưu cho xem phim & đọc app*:
       - Ở **Chế độ Phụ đề Phim (ROI Mode)**: Vùng quét OCR là vùng phụ đề gốc (ví dụ 25% dưới màn hình), còn thanh phụ đề dịch của app đặt ở vị trí riêng hoặc được masking vùng toạ độ khi truyền bitmap vào ML Kit (`Masking overlay rects` bằng màu đen/xám trước khi chạy OCR).
       - Ở **Chế độ Ghi đè (Overlay Replace)**: Khi phát hiện màn hình thay đổi đáng kể hoặc người dùng chạm nút Quét / Auto-trigger, ẩn nhanh layer chữ dịch trong 1 frame (hoặc dùng `SurfaceControl`/alpha = 0 trong ~30ms), chụp 1 frame sạch, rồi hiện lại ngay để tránh nhấp nháy.

2. **Frame Gate & ROI (`capture/FrameDiffDetector.kt`) — Bí quyết chạy mượt khi xem phim**:
   - Không chạy OCR trên mọi frame 60fps (sẽ nóng máy và lag).
   - Dùng `Ticker` kiểm tra mỗi **150ms–250ms** (tương đương 4–6 FPS kiểm tra thay đổi — quá đủ cho tốc độ đọc phụ đề phim).
   - **Crop ROI (Region of Interest)**: Nếu đang bật *Movie Mode*, chỉ cắt phần hình ảnh trong khung phụ đề (do người dùng kéo chọn hoặc mặc định 22% cạnh dưới). Giảm 75–80% số pixel cần xử lý!
   - **Frame Diffing (So sánh khung hình nhanh)**:
     - Downscale ROI xuống lưới nhỏ (ví dụ `64x32` grayscale) và tính **MAD (Mean Absolute Difference)** hoặc **dHash** so với frame trước.
     - Nếu mức thay đổi dưới ngưỡng (`threshold` cấu hình được, vd 2–4%): **bỏ qua**, giữ nguyên phụ đề đang hiển thị → **0% tải ML Kit khi phim đang giữ nguyên câu thoại**.
     - Khi khung hình đổi vượt ngưỡng → chờ ổn định ngắn (~60–80ms debounce nếu là hiệu ứng fade-in phụ đề) hoặc chạy OCR ngay.

3. **Google ML Kit OCR (`ocr/OcrEngine.kt`)**:
   - Tích hợp **ML Kit Text Recognition v2** hỗ trợ đa hệ chữ:
     - `TextRecognitionOptions` cho Latin (Anh, Pháp, Đức, Tây Ban Nha, Việt...)
     - `ChineseTextRecognizerOptions` (Trung)
     - `JapaneseTextRecognizerOptions` (Nhật)
     - `KoreanTextRecognizerOptions` (Hàn)
   - Trả về cấu trúc phân cấp: `TextBlock` → `Line` → `Element` kèm `boundingBox: Rect` chính xác trên toạ độ màn hình.
   - Tự động gộp các `Line` gần nhau theo trục Y trong chế độ phụ đề phim thành 1 câu hoàn chỉnh trước khi dịch (tránh dịch rời từng dòng làm mất ngữ nghĩa!).

4. **Language Detection, Translation & Caching (`translation/`)**:
   - **ML Kit Language Identification**: Kiểm tra nhanh xem block text có phải ngôn ngữ đích (ví dụ Tiếng Việt) hay không. Nếu đã là Tiếng Việt → **bỏ qua không dịch/không đè**, giữ nguyên màn hình sạch sẽ!
   - **ML Kit On-Device Translation**:
     - Quản lý tải trước (Pre-download) gói ngôn ngữ thông dụng (Anh ↔ Việt, Trung ↔ Việt, Nhật ↔ Việt, Hàn ↔ Việt) qua Wi-Fi hoặc theo yêu cầu.
     - Giữ `Translator` instance trong pool theo cặp ngôn ngữ để tái sử dụng, không khởi tạo lại mỗi frame.
   - **Translation LRU Cache + Fuzzy Match**:
     - Lưu cache 500 câu gần nhất trong RAM.
     - So sánh chuỗi chuẩn hoá (trim + bỏ ký tự nhiễu OCR như `|`, `_` ở viền): nếu khớp ≥ 92% (Levenshtein similarity) với câu frame ngay trước đó → giữ nguyên bản dịch cũ để **chống giật/nhảy chữ** khi OCR nhận diện sai 1–2 ký tự giữa các frame phim!

5. **Floating Overlay Engine (`overlay/`)**:
   - Sử dụng `WindowManager` với `TYPE_APPLICATION_OVERLAY` và Compose `ComposeView` (gắn `LifecycleOwner` + `SavedStateRegistryOwner` tuỳ chỉnh cho Service).
   - Tất cả các box kết quả dịch mặc định `FLAG_NOT_FOCUSABLE` để người dùng vẫn **vuốt, bấm Play/Pause video, cuộn trang bình thường xuyên qua overlay** (trừ lúc chạm trực tiếp vào thẻ dịch để Copy).

---

## 3. Các Chế Độ Hoạt Động (Presets)

Để người dùng không phải chỉnh nhiều thông số phức tạp, màn hình chính cung cấp 3 Preset 1-chạm:

| Chế độ | Mô tả | Cách hiển thị mặc định | Tốc độ quét |
| :--- | :--- | :--- | :--- |
| **Đọc & Lướt App** (Mặc định) | Tự động dịch mọi chữ khi mở app khác (web, báo, mạng xã hội, game) | **Ghi đè (Overlay Replace)** hoặc **Bên dưới** | Quét khi màn hình ngừng cuộn (~350ms settle) |
| **Xem Phim Realtime** | Tối ưu cho YouTube, Netflix, Bilibili, Anime | **Thanh Phụ Đề Phim (Subtitle Bar)** đặt ở vùng phụ đề | Liên tục theo ROI (~180ms/lần check diff) |
| **Dịch Vùng Chọn** | Kéo khung chọn vùng bất kỳ trên màn hình để dịch tập trung | **Cửa sổ nổi cạnh bên / Trên / Dưới** | Theo thay đổi trong vùng chọn |

---

## 4. Tính năng Vị trí Hiển thị & Copy Tiện lợi

1. **4 Vị trí hiển thị có thể cấu hình linh hoạt**:
   - `OVERLAY_REPLACE`: **Ghi đè trực tiếp lên text gốc** — Tự lấy mẫu màu nền (dominant edge color sampling) quanh `boundingBox` để che text gốc mượt mà và đặt text dịch đè lên đúng vị trí.
   - `TOP`: Hiển thị thẻ dịch ngay **phía trên** text gốc.
   - `BOTTOM`: Hiển thị thẻ dịch ngay **phía dưới** text gốc.
   - `LEFT` / `RIGHT`: Hiển thị thẻ dịch **bên trái / bên phải** text gốc (tự động đảo bên nếu chạm mép màn hình).
   - `SUBTITLE_BAR`: Gom toàn bộ text trong vùng ROI thành 1 thanh phụ đề chuẩn rạp phim (hỗ trợ bật/tắt **Song ngữ**: dòng trên chữ gốc nhỏ, dòng dưới chữ dịch to rõ).
2. **Thao tác Copy 1 chạm & Đa lựa chọn**:
   - **Chạm 1 lần** vào bất kỳ thẻ dịch / thanh phụ đề nào → **Copy ngay bản dịch** vào Clipboard, rung nhẹ (`HapticFeedbackType.TextHandleMove`) và hiện thông báo viên thuốc iOS (`"Đã sao chép"`) trong 1.2 giây.
   - **Nhấn giữ (Long Press)** → Mở Menu popover kiểu iOS Context Menu nhỏ gọn ngay tại chỗ:
     - *Sao chép bản dịch*
     - *Sao chép văn bản gốc*
     - *Sao chép cả song ngữ (Gốc + Dịch)*
     - *Mở rộng / Ghim để đọc & chọn từng từ* (SelectionText sheet)
