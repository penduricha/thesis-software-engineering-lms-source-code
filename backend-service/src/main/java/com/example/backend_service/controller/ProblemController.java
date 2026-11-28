package com.example.backend_service.controller;

import com.example.backend_service.domain.Difficulty;
import com.example.backend_service.domain.SubjectArea;
import com.example.backend_service.dto.ProblemDtos.*;
import com.example.backend_service.security.AuthenticatedUser;
import com.example.backend_service.service.ProblemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/problems")
public class ProblemController {

    private final ProblemService problemService;

    public ProblemController(ProblemService problemService) {
        this.problemService = problemService;
    }

    @GetMapping
    public ResponseEntity<List<ProblemSummaryResponse>> searchProblems(
            @RequestParam(required = false) SubjectArea subjectArea,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(problemService.searchProblems(subjectArea, difficulty, keyword));
    }

    @GetMapping("/{problemId}")
    public ResponseEntity<ProblemDetailLecturerResponse> getProblemDetail(@PathVariable Long problemId) {
        return ResponseEntity.ok(problemService.getProblemDetailForLecturer(problemId));
    }

    @PostMapping
    public ResponseEntity<ProblemDetailLecturerResponse> createProblem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpsertProblemRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(problemService.createProblem(user, request));
    }

    @PutMapping("/{problemId}")
    public ResponseEntity<ProblemDetailLecturerResponse> updateProblem(
            @PathVariable Long problemId,
            @Valid @RequestBody UpsertProblemRequest request
    ) {
        return ResponseEntity.ok(problemService.updateProblem(problemId, request));
    }

    @DeleteMapping("/{problemId}")
    public ResponseEntity<Map<String, String>> deleteProblem(@PathVariable Long problemId) {
        problemService.deleteProblem(problemId);
        return ResponseEntity.ok(Map.of("message", "Đã xóa bài tập khỏi ngân hàng."));
    }

    @PostMapping("/dry-run")
    public ResponseEntity<DryRunResponse> dryRun(@Valid @RequestBody DryRunRequest request) {
        return ResponseEntity.ok(problemService.dryRunSolution(request));
    }
}
