package com.example.backend_service.dto;

import com.example.backend_service.domain.ContestType;
import com.example.backend_service.domain.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class ContestDtos {

    private ContestDtos() {
    }

    public record ContestProblemInput(
            @NotNull Long problemId,
            @NotBlank @Size(max = 10) String problemLabel,
            int orderIndex
    ) {
    }

    public record ContestProblemItem(
            Long problemId,
            String problemLabel,
            int orderIndex,
            String problemCode,
            String title,
            Difficulty difficulty,
            int timeLimitMs,
            int memoryLimitMb,
            boolean solvedByMe,
            int myAttempts
    ) {
    }

    public record ContestSummaryResponse(
            Long contestId,
            Long courseId,
            String courseName,
            String className,
            String title,
            ContestType contestType,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int durationMinutes,
            int penaltyMinutes,
            boolean passwordProtected,
            boolean allowC,
            boolean allowCpp,
            String status,
            int problemCount,
            long participantCount,
            boolean joinedByMe
    ) {
    }

    public record ContestDetailResponse(
            ContestSummaryResponse contest,
            LocalDateTime serverTime,
            Long remainingSeconds,
            List<ContestProblemItem> problems
    ) {
    }

    public record UpsertContestRequest(
            @NotNull(message = "Mã lớp học phần không được để trống.")
            Long courseId,
            @NotBlank(message = "Tiêu đề kỳ thi không được để trống.")
            @Size(max = 150)
            String title,
            @NotNull(message = "Loại kỳ thi không được để trống.")
            ContestType contestType,
            @NotNull(message = "Thời gian bắt đầu không được để trống.")
            LocalDateTime startTime,
            @NotNull(message = "Thời gian kết thúc không được để trống.")
            LocalDateTime endTime,
            @Min(5) @Max(1440)
            int durationMinutes,
            String accessPassword,
            Boolean clearPassword,
            @Min(0) @Max(120)
            int penaltyMinutes,
            boolean allowC,
            boolean allowCpp,
            @NotEmpty(message = "Kỳ thi phải có ít nhất 1 bài tập.")
            @Valid
            List<ContestProblemInput> problems
    ) {
    }

    public record JoinContestRequest(
            String accessPassword
    ) {
    }

    public record JoinContestResponse(
            Long contestId,
            LocalDateTime joinedAt,
            long remainingSeconds
    ) {
    }
}
