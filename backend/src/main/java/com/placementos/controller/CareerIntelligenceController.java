package com.placementos.controller;

import com.placementos.common.ApiResponse;
import com.placementos.dto.career.CareerEvidenceResponse;
import com.placementos.dto.career.CareerProfileResponse;
import com.placementos.dto.career.CareerReadinessResult;
import com.placementos.dto.career.CreateReadinessSnapshotRequest;
import com.placementos.dto.career.GenerateRoadmapRequest;
import com.placementos.dto.career.ReadinessSnapshotResponse;
import com.placementos.dto.career.RoadmapPlanResult;
import com.placementos.dto.career.SkillAssessmentResponse;
import com.placementos.dto.career.SkillGapReport;
import com.placementos.dto.career.UpdateCareerProfileRequest;
import com.placementos.dto.career.UpdateRoadmapItemStatusRequest;
import com.placementos.dto.career.UpsertSkillAssessmentsRequest;
import com.placementos.exception.ApiException;
import com.placementos.security.UserPrincipal;
import com.placementos.service.CareerIntelligenceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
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

/**
 * Authenticated Career Intelligence Engine REST APIs.
 * Every operation derives user identity strictly from {@link UserPrincipal#getId()}.
 */
@Validated
@RestController
@RequestMapping("/api/v1/career")
public class CareerIntelligenceController {

    private final CareerIntelligenceService careerService;

    public CareerIntelligenceController(CareerIntelligenceService careerService) {
        this.careerService = careerService;
    }

    // -------------------------------------------------------------------------
    // Career Profile
    // -------------------------------------------------------------------------

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<CareerProfileResponse>> getProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getProfile(principal.getId())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<CareerProfileResponse>> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateCareerProfileRequest request
    ) {
        CareerProfileResponse saved = careerService.upsertProfile(principal.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Career profile updated successfully", saved));
    }

    // -------------------------------------------------------------------------
    // Skill Assessments
    // -------------------------------------------------------------------------

    @GetMapping("/assessments")
    public ResponseEntity<ApiResponse<List<SkillAssessmentResponse>>> listAssessments(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.listAssessments(principal.getId())));
    }

    @PutMapping("/assessments")
    public ResponseEntity<ApiResponse<List<SkillAssessmentResponse>>> upsertAssessments(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpsertSkillAssessmentsRequest request
    ) {
        List<SkillAssessmentResponse> updated = careerService.upsertAssessments(principal.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Skill assessments updated successfully", updated));
    }

    // -------------------------------------------------------------------------
    // Evidence & Skill Gap
    // -------------------------------------------------------------------------

    @GetMapping("/evidence")
    public ResponseEntity<ApiResponse<CareerEvidenceResponse>> getEvidence(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getEvidence(principal.getId(), roleId)));
    }

    @GetMapping("/skill-gap")
    public ResponseEntity<ApiResponse<SkillGapReport>> getSkillGap(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getSkillGap(principal.getId(), roleId)));
    }

    // -------------------------------------------------------------------------
    // Learning Roadmap
    // -------------------------------------------------------------------------

    @GetMapping("/roadmap")
    public ResponseEntity<ApiResponse<RoadmapPlanResult>> getRoadmap(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getRoadmap(principal.getId(), roleId)));
    }

    @PostMapping("/roadmap/generate")
    public ResponseEntity<ApiResponse<RoadmapPlanResult>> generateRoadmap(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId,
            @Valid @RequestBody(required = false) GenerateRoadmapRequest body
    ) {
        Long resolvedRoleId = resolveExplicitRoleId(roleId, body != null ? body.roleId() : null);
        RoadmapPlanResult plan = careerService.generateRoadmap(principal.getId(), resolvedRoleId);
        return ResponseEntity.ok(ApiResponse.ok("Roadmap generated successfully", plan));
    }

    @PatchMapping("/roadmap/items/{itemId}")
    public ResponseEntity<ApiResponse<RoadmapPlanResult.PlannedRoadmapItem>> updateRoadmapItemStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable @Positive Long itemId,
            @Valid @RequestBody UpdateRoadmapItemStatusRequest request
    ) {
        RoadmapPlanResult.PlannedRoadmapItem updated =
                careerService.updateRoadmapItemStatus(principal.getId(), itemId, request.status());
        return ResponseEntity.ok(ApiResponse.ok("Roadmap item status updated successfully", updated));
    }

    // -------------------------------------------------------------------------
    // Career Readiness & Historical Snapshots
    // -------------------------------------------------------------------------

    @GetMapping("/readiness")
    public ResponseEntity<ApiResponse<CareerReadinessResult>> getReadiness(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getReadiness(principal.getId(), roleId)));
    }

    @GetMapping("/readiness/compare")
    public ResponseEntity<ApiResponse<List<CareerReadinessResult>>> compareReadiness(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.compareReadinessAcrossRoles(principal.getId())));
    }

    @PostMapping("/readiness/snapshots")
    public ResponseEntity<ApiResponse<ReadinessSnapshotResponse>> saveReadinessSnapshot(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId,
            @Valid @RequestBody(required = false) CreateReadinessSnapshotRequest body
    ) {
        Long resolvedRoleId = resolveExplicitRoleId(roleId, body != null ? body.roleId() : null);
        ReadinessSnapshotResponse saved = careerService.saveReadinessSnapshot(principal.getId(), resolvedRoleId);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Readiness snapshot saved successfully", saved));
    }

    @GetMapping("/readiness/snapshots")
    public ResponseEntity<ApiResponse<List<ReadinessSnapshotResponse>>> listReadinessSnapshots(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.listReadinessSnapshots(principal.getId(), roleId)));
    }

    private Long resolveExplicitRoleId(Long queryRoleId, Long bodyRoleId) {
        if (queryRoleId != null && bodyRoleId != null && !queryRoleId.equals(bodyRoleId)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "Query parameter 'roleId' and request body 'roleId' must match when both are provided"
            );
        }
        return queryRoleId != null ? queryRoleId : bodyRoleId;
    }
}
