package com.example.backend_service.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class ScoreboardDtos {

    private ScoreboardDtos() {
    }

    public record ContestProblemHeader(
            Long problemId,
            String problemLabel,
            String problemCode,
            String title,
            int totalSubmissions,
            int acceptedCount
    ) {
    }

    public record ProblemStandingCell(
            Long problemId,
            String problemLabel,
            boolean solved,
            boolean firstToSolve,
            int attempts,
            int wrongAttemptsBeforeAc,
            Integer solvedMinute,
            Integer problemPenalty
    ) {
    }

    public record ScoreboardRow(
            int rank,
            String studentId,
            String studentName,
            int solvedCount,
            int totalPenaltyMinutes,
            LocalDateTime lastAcceptedAt,
            List<ProblemStandingCell> problemCells
    ) {
    }

    public record ScoreboardResponse(
            Long contestId,
            String contestTitle,
            int penaltyMinutesPerWrongAttempt,
            LocalDateTime generatedAt,
            List<ContestProblemHeader> problems,
            List<ScoreboardRow> rows,
            Map<String, Long> verdictDistribution
    ) {
    }
}
