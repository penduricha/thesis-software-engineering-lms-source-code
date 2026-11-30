package com.example.backend_service.dto;

import com.example.backend_service.domain.Difficulty;
import com.example.backend_service.domain.ProgrammingLanguage;
import com.example.backend_service.domain.SubjectArea;
import com.example.backend_service.domain.Verdict;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class ProblemDtos {

    private ProblemDtos() {
    }

    public record TestCaseDto(
            Long testCaseId,
            int orderIndex,
            @NotNull(message = "Dữ liệu đầu vào (stdin) không được null.")
            String stdinData,
            @NotBlank(message = "Kết quả mong đợi (stdout) không được để trống.")
            String expectedOutput,
            boolean sample,
            String explanation
    ) {
    }

    public record SampleTestCaseResponse(
            int orderIndex,
            String stdinData,
            String expectedOutput,
            String explanation
    ) {
    }

    public record ProblemSummaryResponse(
            Long problemId,
            String problemCode,
            String title,
            SubjectArea subjectArea,
            String subjectDisplayName,
            Difficulty difficulty,
            int timeLimitMs,
            int memoryLimitMb,
            int totalTestCases,
            int sampleTestCases,
            LocalDateTime updatedAt
    ) {
    }

    public record ProblemDetailLecturerResponse(
            Long problemId,
            String problemCode,
            String title,
            SubjectArea subjectArea,
            String subjectDisplayName,
            Difficulty difficulty,
            String description,
            String inputFormat,
            String outputFormat,
            String constraintsInfo,
            int timeLimitMs,
            int memoryLimitMb,
            String starterCodeC,
            String starterCodeCpp,
            List<TestCaseDto> testCases,
            LocalDateTime updatedAt
    ) {
    }

    public record ProblemDetailStudentResponse(
            Long problemId,
            String problemLabel,
            String problemCode,
            String title,
            SubjectArea subjectArea,
            Difficulty difficulty,
            String description,
            String inputFormat,
            String outputFormat,
            String constraintsInfo,
            int timeLimitMs,
            int memoryLimitMb,
            String starterCodeC,
            String starterCodeCpp,
            List<SampleTestCaseResponse> sampleTestCases
    ) {
    }

    public record UpsertProblemRequest(
            @NotBlank(message = "Mã bài tập không được để trống.")
            @Size(max = 30)
            String problemCode,
            @NotBlank(message = "Tiêu đề bài tập không được để trống.")
            @Size(max = 150)
            String title,
            @NotNull(message = "Chủ đề môn học không được để trống.")
            SubjectArea subjectArea,
            @NotNull(message = "Độ khó không được để trống.")
            Difficulty difficulty,
            @NotBlank(message = "Nội dung đề bài không được để trống.")
            String description,
            @NotBlank(message = "Định dạng đầu vào (Input) không được để trống.")
            String inputFormat,
            @NotBlank(message = "Định dạng đầu ra (Output) không được để trống.")
            String outputFormat,
            String constraintsInfo,
            @Min(100) @Max(15000)
            int timeLimitMs,
            @Min(16) @Max(1024)
            int memoryLimitMb,
            String starterCodeC,
            String starterCodeCpp,
            @NotEmpty(message = "Bài tập phải có ít nhất 1 bộ kiểm thử (test case).")
            @Valid
            List<TestCaseDto> testCases
    ) {
    }

    public record DryRunRequest(
            @NotNull ProgrammingLanguage language,
            @NotBlank String sourceCode,
            @Min(100) @Max(15000) int timeLimitMs,
            @Min(16) @Max(1024) int memoryLimitMb,
            @NotEmpty @Valid List<TestCaseDto> testCases
    ) {
    }

    public record DryRunCaseResult(
            int orderIndex,
            Verdict verdict,
            int executionTimeMs,
            String actualOutputPreview
    ) {
    }

    public record DryRunResponse(
            Verdict overallVerdict,
            int passedTestCount,
            int totalTestCount,
            int maxExecutionTimeMs,
            String compileMessage,
            List<DryRunCaseResult> caseResults
    ) {
    }
}
