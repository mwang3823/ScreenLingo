package com.wang.screenlingo.data.model

enum class DisplayMode(val labelVi: String, val shortLabel: String) {
    OVERLAY_REPLACE("Ghi đè lên chữ", "Ghi đè"),
    ADJACENT_TOP("Phía trên", "Trên"),
    ADJACENT_BOTTOM("Phía dưới", "Dưới"),
    ADJACENT_LEFT("Bên trái", "Trái"),
    ADJACENT_RIGHT("Bên phải", "Phải"),
    SUBTITLE_BAR("Thanh phụ đề phim", "Phụ đề")
}

enum class TranslationPreset(val labelVi: String, val subtitleVi: String) {
    APP_READER("Đọc App", "Tự động dịch"),
    MOVIE_REALTIME("Xem Phim", "Realtime"),
    REGION_SELECT("Vùng Chọn", "Tập trung")
}
