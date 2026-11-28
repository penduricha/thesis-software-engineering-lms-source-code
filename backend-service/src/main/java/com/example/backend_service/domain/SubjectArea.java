package com.example.backend_service.domain;

public enum SubjectArea {
    INTRO_PROG("Nhập Môn Lập Trình"),
    PROG_TECH("Kỹ Thuật Lập Trình"),
    DISCRETE_MATH("Toán Rời Rạc"),
    DSA("Cấu Trúc Dữ Liệu & Giải Thuật");

    private final String displayName;

    SubjectArea(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
