package com.example.backend_service.controller;

import com.example.backend_service.dto.SubmissionDtos.*;
import com.example.backend_service.security.AuthenticatedUser;
import com.example.backend_service.service.SubmissionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping("/contests/{contestId}/submissions")
    public ResponseEntity<SubmissionDetailResponse> submitSolution(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId,
            @Valid @RequestBody SubmitSolutionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(submissionService.submitSolution(user, contestId, request));
    }

    @PostMapping("/contests/{contestId}/run")
    public ResponseEntity<CustomRunResponse> runCustomCode(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId,
            @Valid @RequestBody CustomRunRequest request
    ) {
        return ResponseEntity.ok(submissionService.runCustomCode(user, contestId, request));
    }

    @GetMapping("/contests/{contestId}/submissions")
    public ResponseEntity<List<SubmissionSummaryResponse>> listContestSubmissions(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId
    ) {
        return ResponseEntity.ok(submissionService.listContestSubmissions(user, contestId));
    }

    @GetMapping("/submissions/me")
    public ResponseEntity<List<SubmissionSummaryResponse>> listMySubmissions(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(submissionService.listMyAllSubmissions(user));
    }

    @GetMapping("/submissions/{submissionId}")
    public ResponseEntity<SubmissionDetailResponse> getSubmissionDetail(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long submissionId
    ) {
        return ResponseEntity.ok(submissionService.getSubmissionDetail(user, submissionId));
    }

    @PutMapping("/contests/{contestId}/drafts")
    public ResponseEntity<DraftResponse> saveDraft(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId,
            @Valid @RequestBody SaveDraftRequest request
    ) {
        return ResponseEntity.ok(submissionService.saveDraft(user, contestId, request));
    }

    @GetMapping("/contests/{contestId}/drafts")
    public ResponseEntity<List<DraftResponse>> getDrafts(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long contestId
    ) {
        return ResponseEntity.ok(submissionService.getDrafts(user, contestId));
    }
}
