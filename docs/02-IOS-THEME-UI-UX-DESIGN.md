# ScreenLingo — Thiết Kế Giao Diện Tối Giản Chuẩn iOS (UI/UX Spec)

> Phong cách thiết kế: **iOS Minimalist Utility (Cupertino-Inspired)** kết hợp **Swiss Clean Typography** trên nền tảng **Jetpack Compose** (`ScreenLingoTheme`).

---

## 1. Triết lý thiết kế (Design Principles)

1. **Tối giản tuyệt đối (1 màn hình chính + 1 Floating Pill)**:
   - Không tab bar rườm rà, không dashboard rối mắt, không quảng cáo hay pop-up dư thừa.
   - Mở app là thấy ngay công tắc bật/tắt dịch màn hình, cặp ngôn ngữ, 3 preset nhanh và danh sách cấu hình gom nhóm kiểu **iOS Settings (Inset Grouped)**.
2. **Ngôn ngữ hình ảnh chuẩn Apple iOS (HIG)**:
   - Bật **Light & Dark Mode** chuẩn xác (tắt `dynamicColor` mặc định của Material You để giữ đồng bộ màu iOS, hoặc chỉ cho chọn trong mục Giao diện).
   - Bề mặt **Frosted Glass / Translucent** (`RenderEffect.createBlurEffect` trên Android 12+ và fallback nền mờ alpha tinh tế trên Android 7–11).
   - Đường viền mảnh **Hairline (`0.5.dp`)**, bo góc liên tục **Squircle / Rounded (`14.dp` – `24.dp`)**, **iOS Switch** xanh lá (`#34C759`), nút bấm xanh hệ thống (`#007AFF`), và **Haptic Feedback** ở mọi thao tác gạt/chạm copy.
3. **Thao tác 1 tay & Chống chạm nhầm khi xem phim**:
   - Mọi vùng chạm tối thiểu **44×44dp** (khoảng cách giữa các nút tối thiểu **8dp**).
   - Hỗ trợ **Safe Area / WindowInsets** (`statusBars`, `navigationBars`, `displayCutout`) để không bị che bởi tai thỏ/camera đục lỗ hay thanh cử chỉ khi xoay ngang xem phim.

---

## 2. Hệ thống Design Tokens (`ui/theme/`)

### 2.1 Bảng màu Light & Dark chuẩn iOS

| Token | Light Mode | Dark Mode | Mục đích sử dụng |
| :--- | :--- | :--- | :--- |
| `iosBackground` | `#F2F2F7` | `#000000` | Nền chính màn hình (System Grouped Background) |
| `iosSurfaceCard` | `#FFFFFF` | `#1C1C1E` | Thẻ nhóm cài đặt (Secondary System Grouped) |
| `iosSurfaceElevated` | `#FFFFFF` | `#2C2C2E` | Modal / Bottom Sheet / Floating Menu |
| `iosGlassSurface` | `rgba(255,255,255,0.78)` | `rgba(28,28,30,0.78)` | Floating Pill & Overlay bong bóng |
| `iosPrimary` | `#007AFF` | `#0A84FF` | Nút hành động chính, link, icon nổi bật |
| `iosSuccess` | `#34C759` | `#30D158` | Toggle đang BẬT, trạng thái "Đang dịch" |
| `iosWarning` | `#FF9500` | `#FF9F0A` | Cảnh báo thiếu gói ngôn ngữ / mạng |
| `iosDestructive` | `#FF3B30` | `#FF453A` | Dừng khẩn cấp, xoá gói ngôn ngữ offline |
| `iosTextPrimary` | `#000000` | `#FFFFFF` | Tiêu đề, chữ chính (Contrast ≥ 4.5:1) |
| `iosTextSecondary` | `#3C3C43` (60%) | `#EBEBF5` (60%) | Nhãn phụ, mô tả cài đặt |
| `iosSeparator` | `#3C3C43` (18%) | `#545458` (45%) | Đường kẻ phân cách `0.5.dp` trong card |

### 2.2 Typography (`Type.kt`)

Sử dụng `FontFamily.SansSerif` (hệ thống Roboto/Inter tối ưu metric gần SF Pro) với tỷ lệ rõ ràng, dễ đọc:
- **Large Title**: `32.sp`, `Bold`, letter-spacing `-0.5.sp` (Tiêu đề màn hình chính kiểu iOS Navigation Bar).
- **Headline / Card Title**: `17.sp`, `SemiBold`.
- **Body**: `16.sp`, `Normal`, line-height `22.sp`.
- **Footnote / Setting Subtitle**: `13.sp`, `Normal`.
- **Subtitle Overlay**: Configurable `14.sp` – `24.sp`, `Medium`/`SemiBold`, hỗ trợ viền bóng đổ nhẹ (`Shadow`) khi xem phim để đọc rõ trên mọi nền sáng/tối.

---

## 3. Bố cục chi tiết các Màn hình & Overlay

### 3.1 Màn hình chính (`HomeScreen`) — Cấu trúc tối giản 1 trang

```text
┌─────────────────────────────────────────┐
│  ScreenLingo                      [? ]  │  ← iOS Large Header + Guide icon
├─────────────────────────────────────────┤
│  ┌───────────────────────────────────┐  │
│  │  ● Đang sẵn sàng / Đang dịch      │  │  ← Status Hero Card (bo góc 22dp)
│  │                                   │  │
│  │   [  BẬT DỊCH MÀN HÌNH   (●)  ]   │  │  ← Hero Action Toggle / Big Pill CTA
│  │   Tự động dịch khi mở app   (○)   │  │  ← Quick Auto-Start switch
│  └───────────────────────────────────┘  │
│                                         │
│  ┌───────────────────────────────────┐  │
│  │  [Tự phát hiện ▾]  ⇄  [Tiếng Việt]│  │  ← Language Pair Pill Card
│  └───────────────────────────────────┘  │
│                                         │
│  CHẾ ĐỘ NHANH (PRESETS)                 │
│  ┌───────────┐ ┌───────────┐ ┌────────┐ │
│  │  Đọc App  │ │ Xem Phim  │ │ Vùng   │ │  ← 3 Segmented / Preset Chips
│  │  Tự động  │ │ Realtime  │ │ Chọn   │ │
│  └───────────┘ └───────────┘ └────────┘ │
│                                         │
│  HIỂN THỊ BẢN DỊCH                      │  ← iOS Inset Grouped Section
│  ┌───────────────────────────────────┐  │
│  │ Kiểu hiển thị       Ghi đè lên chữ│  │  → [Ghi đè | Trên | Dưới | Trái | Phải | Phụ đề]
│  ├───────────────────────────────────┤  │
│  │ Chạm để Copy             [Toggle] │  │
│  ├───────────────────────────────────┤  │
│  │ Hiện cả chữ gốc (Song ngữ)[Toggle]│  │
│  ├───────────────────────────────────┤  │
│  │ Độ mờ nền phụ đề          ████░░  │  │
│  └───────────────────────────────────┘  │
│                                         │
│  CÔNG NGHỆ AI & OFFLINE                 │
│  ┌───────────────────────────────────┐  │
│  │ Bộ dịch      Google ML Kit (Nhanh)│  │
│  ├───────────────────────────────────┤  │
│  │ Gói ngôn ngữ offline      3 đã tải│  │
│  └───────────────────────────────────┘  │
└─────────────────────────────────────────┘
```

### 3.2 Thanh điều khiển nổi (Floating Control Pill — Dynamic Island / AssistiveTouch Style)

Khi đang chạy dịch màn hình ở các app khác:
- **Trạng thái Thu gọn (Idle Edge Dock)**: Tự dính nhẹ vào mép trái/phải màn hình thành một vạch pill mờ (`6.dp × 44.dp` hoặc nút tròn `36.dp` bán trong suốt, opacity 45%) — **không che nội dung phim**.
- **Trạng thái Mở rộng (Compact Pill)** khi chạm vào:
  ```text
  [ ▶/⏸ ]  [ Chế độ: Phim ▾ ]  [ Vị trí: Dưới ▾ ]  [ ✂ Vùng ]  [ ✕ ]
  ```
  - **▶ / ⏸**: Tạm dừng hoặc tiếp tục dịch ngay lập tức.
  - **Chế độ**: Chuyển nhanh giữa *Toàn màn hình* ↔ *Xem phim Realtime*.
  - **Vị trí**: Đổi nhanh kiểu hiển thị (*Ghi đè* / *Trên* / *Dưới* / *Trái* / *Phải* / *Phụ đề*).
  - **✂ Vùng (ROI)**: Kéo khung chữ nhật chọn vùng quét phụ đề (hoặc đặt lại mặc định 22% cạnh dưới).
  - **✕**: Tắt dịch màn hình.

### 3.3 Chi tiết 4+ Kiểu hiển thị bản dịch & Thuật toán Neo toạ độ

Mỗi `TranslatedBlock` có `originalRect: Rect` và `translatedText: String`:

1. **Ghi đè trực tiếp (`OVERLAY_REPLACE`)**:
   - Vẽ hộp bo góc `6.dp` đè đúng lên `originalRect` (mở rộng padding `4.dp`).
   - Màu nền hộp được lấy từ **Adaptive Edge Sampling** (lấy trung vị màu các pixel viền quanh `originalRect`) để hoà vào giao diện web/truyện/app tự nhiên, chữ tự chọn màu tương phản trắng hoặc đen theo độ sáng nền (luminance check).
   - Tự động co kích thước chữ (`autoSizeText` từ `10.sp` → `22.sp`) để vừa khít diện tích hộp gốc.

2. **Bên cạnh (`ADJACENT`: `TOP` / `BOTTOM` / `LEFT` / `RIGHT`)**:
   - Người dùng chọn hướng ưu tiên trong cài đặt.
   - Bong bóng kiểu iOS Frosted Card (nền kính mờ, viền `0.5.dp` trắng/xám nhạt, đổ bóng rất nhẹ).
   - **Smart Edge Clamping**:
     - Nếu chọn `TOP` nhưng `originalRect.top` quá sát thanh trạng thái → tự động lật xuống `BOTTOM`.
     - Nếu chọn `RIGHT` nhưng chạm mép phải màn hình → tự động lật sang `LEFT` hoặc thu hẹp `maxWidth` + xuống dòng.

3. **Thanh Phụ Đề Phim (`SUBTITLE_BAR`) — Chế độ Xem Phim Realtime**:
   - Khung phụ đề tối giản đặt ở đáy màn hình (hoặc vị trí người dùng kéo đặt), hỗ trợ cả **Portrait & Landscape**.
   - **Không chớp giật**: Khi chuyển câu thoại mới, dùng `AnimatedContent` crossfade siêu nhanh (`100ms` — nhanh hơn chuẩn UI thường để kịp nhịp phim).
   - Hỗ trợ **Song ngữ** (dòng chữ gốc mờ `70%` cỡ nhỏ ở trên + dòng chữ dịch rõ nét ở dưới) để người học ngoại ngữ vừa xem phim vừa học.

4. **Tương tác Copy & Đọc chi tiết**:
   - **Tap 1 lần** vào bất kỳ bong bóng hoặc thanh phụ đề:
     - Copy ngay `translatedText` vào `ClipboardManager`.
     - Rung nhẹ + hiện pill `"Đã sao chép"` ở cạnh trên màn hình trong `1.2s`.
   - **Long-Press**:
     - Tạm pause quét frame trong lúc người dùng đang thao tác.
     - Hiện **iOS Context Menu** nổi ngay tại điểm nhấn với các lựa chọn:
       - `Sao chép bản dịch`
       - `Sao chép văn bản gốc`
       - `Sao chép cả hai`
       - `Chọn từng từ` (mở `SelectionContainer` cho phép bôi đen 1 cụm từ cụ thể để copy hoặc tra từ điển).

---

## 4. Onboarding & Cấp quyền Không Ma Sát (Zero-Friction Permission Flow)

Để đảm bảo **"Mở app → Tự dịch ngay"** mà vẫn tuân thủ chính sách Android:
- **Lần đầu mở app**: Hiện 1 Bottom Sheet kiểu iOS gọn gàng với 2 bước có thanh tiến trình rõ ràng:
  1. **Quyền hiển thị trên ứng dụng khác** (`SYSTEM_ALERT_WINDOW`) → nút *"Cho phép"* mở thẳng cài đặt của app.
  2. **Quyền đọc màn hình** (`MediaProjection` system dialog) + **Thông báo foreground** (`POST_NOTIFICATIONS` Android 13+).
- **Từ lần mở thứ 2**:
  - Nếu tuỳ chọn *"Tự dịch khi mở app"* đang BẬT → khi vào `MainActivity`, tự động kích hoạt luồng `MediaProjection` (Android 14+ yêu cầu xác nhận system dialog 1 lần mỗi phiên projection — app tự động bật dialog ngay khi mở app hoặc dùng Quick Tile, sau khi bấm "Start now" app tự `moveTaskToBack(true)` để người dùng quay lại ngay màn hình phim/app trước đó!).
