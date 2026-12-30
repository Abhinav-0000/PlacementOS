package com.placementos.controller;

import com.placementos.common.ApiResponse;
import com.placementos.dto.job.CreateJobApplicationRequest;
import com.placementos.dto.job.CreateRoundRequest;
import com.placementos.dto.job.JobAnalyticsResponse;
import com.placementos.dto.job.JobApplicationDetailResponse;
import com.placementos.dto.job.JobApplicationResponse;
import com.placementos.dto.job.JobRoundResponse;
import com.placementos.dto.job.UpdateJobApplicationRequest;
import com.placementos.dto.job.UpdateJobStatusRequest;
import com.placementos.dto.job.UpdateRoundRequest;
import com.placementos.entity.JobApplicationStatus;
import com.placementos.security.UserPrincipal;
import com.placementos.service.JobAnalyticsService;
import com.placementos.service.JobApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/jobs")
public class JobApplicationController {

    private final JobApplicationService jobApplicationService;
    private final JobAnalyticsService jobAnalyticsService;

    public JobApplicationController(
            JobApplicationService jobApplicationService,
            JobAnalyticsService jobAnalyticsService
    ) {
        this.jobApplicationService = jobApplicationService;
        this.jobAnalyticsService = jobAnalyticsService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<JobApplicationResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) JobApplicationStatus status,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        List<JobApplicationResponse> applications = jobApplicationService.listApplications(
                principal.getId(),
                search,
                status,
                location,
                sortBy,
                sortDir
        );
        return ResponseEntity.ok(ApiResponse.ok(applications));
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<JobAnalyticsResponse>> analytics(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "90") @Min(1) @Max(365) int rangeDays
    ) {
        return ResponseEntity.ok(ApiResponse.ok(jobAnalyticsService.getAnalytics(principal.getId(), rangeDays)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobApplicationDetailResponse>> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(jobApplicationService.getApplicationDetail(principal.getId(), id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<JobApplicationDetailResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateJobApplicationRequest request
    ) {
        JobApplicationDetailResponse created = jobApplicationService.createApplication(principal.getId(), request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job application created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<JobApplicationDetailResponse>> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateJobApplicationRequest request
    ) {
        JobApplicationDetailResponse updated = jobApplicationService.updateApplication(principal.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Job application updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<JobApplicationDetailResponse>> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateJobStatusRequest request
    ) {
        JobApplicationDetailResponse updated = jobApplicationService.updateStatus(principal.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Application status updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        jobApplicationService.deleteApplication(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rounds")
    public ResponseEntity<ApiResponse<JobRoundResponse>> addRound(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CreateRoundRequest request
    ) {
        JobRoundResponse created = jobApplicationService.addRound(principal.getId(), id, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Interview round added successfully", created));
    }

    @PutMapping("/{id}/rounds/{roundId}")
    public ResponseEntity<ApiResponse<JobRoundResponse>> updateRound(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long roundId,
            @Valid @RequestBody UpdateRoundRequest request
    ) {
        JobRoundResponse updated = jobApplicationService.updateRound(principal.getId(), id, roundId, request);
        return ResponseEntity.ok(ApiResponse.ok("Interview round updated successfully", updated));
    }

    @DeleteMapping("/{id}/rounds/{roundId}")
    public ResponseEntity<Void> deleteRound(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long roundId
    ) {
        jobApplicationService.deleteRound(principal.getId(), id, roundId);
        return ResponseEntity.noContent().build();
    }
}
