package com.example.backend_service.controller;

import com.example.backend_service.dto.ContestDtos.*;
import com.example.backend_service.dto.ProblemDtos.ProblemDetailStudentResponse;
import com.example.backend_service.dto.ScoreboardDtos.ScoreboardResponse;
import com.example.backend_service.security.AuthenticatedUser;
import com.example.backend_service.service.ContestService;
import com.example.backend_service.service.ScoreboardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/contests")
public class ContestController {

    private final ContestService contestService;
    private final ScoreboardService scoreboardService;

    public ContestController(ContestService contestService, ScoreboardService scoreboardService) {
        this.contestService = contestService;
        this.scoreboardService = scoreboardService;
    }

    @GetMapping
    public ResponseEntity<List<ContestSummaryResponse>> listContests(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) Long courseId
    ) {
        return ResponseEntity.ok(contestService.listContests(user, courseId));
    }

    @GetMapping("/{contestId}")
    public ResponseEntity<ContestDetailResponse> getContestDetail(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId
    ) {
        return ResponseEntity.ok(contestService.getContestDetail(user, contestId));
    }

    @GetMapping("/{contestId}/problems/{problemId}")
    public ResponseEntity<ProblemDetailStudentResponse> getContestProblemStatement(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId,
            @PathVariable Long problemId
    ) {
        return ResponseEntity.ok(contestService.getContestProblemStatement(user, contestId, problemId));
    }

    @PostMapping("/{contestId}/join")
    public ResponseEntity<JoinContestResponse> joinContest(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId,
            @RequestBody(required = false) JoinContestRequest request
    ) {
        return ResponseEntity.ok(contestService.joinContest(user, contestId, request));
    }

    @PostMapping
    public ResponseEntity<ContestDetailResponse> createContest(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpsertContestRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contestService.createContest(user, request));
    }

    @PutMapping("/{contestId}")
    public ResponseEntity<ContestDetailResponse> updateContest(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId,
            @Valid @RequestBody UpsertContestRequest request
    ) {
        return ResponseEntity.ok(contestService.updateContest(user, contestId, request));
    }

    @DeleteMapping("/{contestId}")
    public ResponseEntity<Map<String, String>> deleteContest(@PathVariable Long contestId) {
        contestService.deleteContest(contestId);
        return ResponseEntity.ok(Map.of("message", "Đã xóa kỳ thi."));
    }

    @GetMapping("/{contestId}/scoreboard")
    public ResponseEntity<ScoreboardResponse> getScoreboard(@PathVariable Long contestId) {
        return ResponseEntity.ok(scoreboardService.getContestScoreboard(contestId));
    }
}
