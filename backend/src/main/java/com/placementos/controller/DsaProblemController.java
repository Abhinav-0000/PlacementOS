package com.placementos.controller;

import com.placementos.common.ApiResponse;
import com.placementos.dto.problem.CreateProblemRequest;
import com.placementos.dto.problem.ProblemResponse;
import com.placementos.dto.problem.ProblemStatsResponse;
import com.placementos.dto.problem.UpdateProblemRequest;
import com.placementos.entity.Difficulty;
import com.placementos.entity.ProblemStatus;
import com.placementos.security.UserPrincipal;
import com.placementos.service.DsaProblemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/problems")
public class DsaProblemController {

    private final DsaProblemService problemService;

    public DsaProblemController(DsaProblemService problemService) {
        this.problemService = problemService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProblemResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) ProblemStatus status,
            @RequestParam(required = false) String search
    ) {
        List<ProblemResponse> problems = problemService.listProblems(
                principal.getId(),
                difficulty,
                topic,
                status,
                search
        );
        return ResponseEntity.ok(ApiResponse.ok(problems));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<ProblemStatsResponse>> stats(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ProblemStatsResponse stats = problemService.getStats(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(stats));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProblemResponse>> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        ProblemResponse problem = problemService.getProblem(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok(problem));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProblemResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateProblemRequest request
    ) {
        ProblemResponse created = problemService.createProblem(principal.getId(), request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Problem created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProblemResponse>> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProblemRequest request
    ) {
        ProblemResponse updated = problemService.updateProblem(principal.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Problem updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        problemService.deleteProblem(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
