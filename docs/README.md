# ScreenLingo — Tài Liệu Thiết Kế & Kế Hoạch Triển Khai

Bộ tài liệu thiết kế ứng dụng dịch màn hình realtime **ScreenLingo** (`com.wang.screenlingo`) theo phong cách **iOS tối giản**, tích hợp **Google ML Kit AI** và hỗ trợ chế độ **Xem phim Realtime**.

## Danh mục tài liệu

1. **[01-PRODUCT-ARCHITECTURE.md](file:///Users/mwang/TOOL_CODE/app/docs/01-PRODUCT-ARCHITECTURE.md)**
   - Luồng trải nghiệm *"Mở app → Tự dịch ngay"* (Auto-Start + Quick Settings Tile).
   - Kiến trúc Pipeline 5 tầng (Capture → Frame Diff & ROI → OCR → Language ID & Translate → Overlay).
   - 3 Preset hoạt động (`Đọc App`, `Xem Phim Realtime`, `Dịch Vùng Chọn`), 4+ vị trí hiển thị & cơ chế Copy 1 chạm.
2. **[02-IOS-THEME-UI-UX-DESIGN.md](file:///Users/mwang/TOOL_CODE/app/docs/02-IOS-THEME-UI-UX-DESIGN.md)**
   - Design System chuẩn iOS Light & Dark trên Jetpack Compose (Tokens màu, Typography, Frosted Glass, Hairlines, Haptics).
   - Bố cục chi tiết `HomeScreen`, `FloatingControlPill`, `MovieSubtitleOverlay`, Context Menu Copy và Onboarding 2 bước.
3. **[03-TECHNICAL-SPECS-AND-LIBRARIES.md](file:///Users/mwang/TOOL_CODE/app/docs/03-TECHNICAL-SPECS-AND-LIBRARIES.md)**
   - Thư viện Google AI (ML Kit Text Recognition v2, Language ID, On-Device Translation, tuỳ chọn Gemini Hybrid).
   - Quyền & cấu hình `AndroidManifest.xml` tương thích Android 7–16 (`minSdk 24`, `targetSdk 36`).
   - Cấu trúc package `com.wang.screenlingo` & ngân sách độ trễ (< 250ms cho Movie Mode).
4. **[04-ROADMAP-IMPLEMENTATION-PLAN.md](file:///Users/mwang/TOOL_CODE/app/docs/04-ROADMAP-IMPLEMENTATION-PLAN.md)**
   - Lộ trình triển khai 6 Phase từ Foundation → AI Engine → Capture Service → Overlay & Copy → Movie Realtime → QA Checklist.
