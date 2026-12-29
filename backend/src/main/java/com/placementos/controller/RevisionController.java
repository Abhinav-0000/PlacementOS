package com.placementos.controller;

import com.placementos.common.ApiResponse;
import com.placementos.dto.revision.RevisionDueResponse;
import com.placementos.dto.revision.RevisionHistoryResponse;
import com.placementos.dto.revision.RevisionItemResponse;
import com.placementos.dto.revision.RevisionStatsResponse;
import com.placementos.dto.revision.RevisionSubmissionResponse;
import com.placementos.dto.revision.SubmitRevisionRequest;
import com.placementos.security.UserPrincipal;
import com.placementos.service.RevisionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/revisions")
public class RevisionController {

    private final RevisionService revisionService;

    public RevisionController(RevisionService revisionService) {
        this.revisionService = revisionService;
    }

    @GetMapping("/due")
    public ResponseEntity<ApiResponse<RevisionDueResponse>> getDue(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(revisionService.getDueRevisions(principal.getId())));
    }

    @GetMapping("/upcoming")
    public ResponseEntity<ApiResponse<List<RevisionItemResponse>>> getUpcoming(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "30") @Min(1) @Max(180) int days
    ) {
        return ResponseEntity.ok(ApiResponse.ok(revisionService.getUpcomingRevisions(principal.getId(), days)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<RevisionStatsResponse>> getStats(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(revisionService.getStats(principal.getId())));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<RevisionHistoryResponse>>> getHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long problemId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(revisionService.getHistory(principal.getId(), problemId)));
    }

    @PostMapping("/{problemId}/review")
    public ResponseEntity<ApiResponse<RevisionSubmissionResponse>> submitReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long problemId,
            @Valid @RequestBody SubmitRevisionRequest request
    ) {
        RevisionSubmissionResponse response = revisionService.submitRevision(
                principal.getId(),
                problemId,
                request
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Revision recorded successfully", response));
    }
}
