package com.example.backend_service.domain;

public enum Verdict {
    PENDING("Đang chờ chấm"),
    RUNNING("Đang chạy kiểm thử"),
    AC("Accepted"),
    WA("Wrong Answer"),
    TLE("Time Limit Exceeded"),
    MLE("Memory Limit Exceeded"),
    OLE("Output Limit Exceeded"),
    RE("Runtime Error"),
    CE("Compilation Error"),
    IE("Internal Judge Error");

    private final String description;

    Verdict(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean countsAsPenaltyAttempt() {
        return this == WA || this == TLE || this == MLE || this == OLE || this == RE;
    }
}
