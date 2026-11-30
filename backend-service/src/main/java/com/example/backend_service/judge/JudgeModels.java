package com.example.backend_service.judge;

import com.example.backend_service.domain.Verdict;
import java.util.List;

public final class JudgeModels {

    private JudgeModels() {
    }

    public record CaseInput(
            Long testCaseId,
            int orderIndex,
            String stdinData,
            String expectedOutput
    ) {
    }

    public record CaseResult(
            Long testCaseId,
            int orderIndex,
            Verdict verdict,
            int executionTimeMs,
            String outputPreview
    ) {
    }

    public record JudgeSummary(
            Verdict overallVerdict,
            int passedTestCount,
            int totalTestCount,
            int maxExecutionTimeMs,
            int estimatedMemoryKb,
            String compileMessage,
            List<CaseResult> caseResults
    ) {
    }

    public record CustomRunResult(
            Verdict verdict,
            int executionTimeMs,
            String stdout,
            String stderr,
            String compileMessage
    ) {
    }
}
