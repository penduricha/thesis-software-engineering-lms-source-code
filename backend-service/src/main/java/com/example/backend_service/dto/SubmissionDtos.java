package com.example.backend_service.dto;

import com.example.backend_service.domain.ProgrammingLanguage;
import com.example.backend_service.domain.Verdict;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public final class SubmissionDtos {

    private SubmissionDtos() {
    }

    public record SubmitSolutionRequest(
            @NotNull(message = "Mã bài tập không được để trống.")
            Long problemId,
            @NotNull(message = "Ngôn ngữ lập trình không được để trống (C hoặc CPP).")
            ProgrammingLanguage language,
            @NotBlank(message = "Mã nguồn nộp không được để trống.")
            String sourceCode
    ) {
    }

    public record CustomRunRequest(
            @NotNull Long problemId,
            @NotNull ProgrammingLanguage language,
            @NotBlank String sourceCode,
            String stdinData
    ) {
    }

    public record CustomRunResponse(
            Verdict verdict,
            String verdictDescription,
            int executionTimeMs,
            String stdout,
            String stderr,
            String compileMessage
    ) {
    }

    public record SubmissionSummaryResponse(
            Long submissionId,
            Long contestId,
            String contestTitle,
            Long problemId,
            String problemLabel,
            String problemCode,
            String problemTitle,
            String studentId,
            String studentName,
            ProgrammingLanguage language,
            Verdict verdict,
            String verdictDescription,
            int passedTestCount,
            int totalTestCount,
            int executionTimeMs,
            int memoryKb,
            LocalDateTime submittedAt
    ) {
    }

    public record TestCaseVerdictResponse(
            int orderIndex,
            boolean sample,
            Verdict verdict,
            int executionTimeMs,
            String stdinPreview,
            String expectedPreview,
            String actualPreview
    ) {
    }

    public record SubmissionDetailResponse(
            SubmissionSummaryResponse summary,
            String sourceCode,
            String compileMessage,
            List<TestCaseVerdictResponse> testResults
    ) {
    }

    public record SaveDraftRequest(
            @NotNull Long problemId,
            @NotNull ProgrammingLanguage language,
            @NotNull String sourceCode
    ) {
    }

    public record DraftResponse(
            Long problemId,
            ProgrammingLanguage language,
            String sourceCode,
            LocalDateTime updatedAt
    ) {
    }
}
