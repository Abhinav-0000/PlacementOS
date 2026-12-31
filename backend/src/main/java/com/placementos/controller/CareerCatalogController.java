package com.placementos.controller;

import com.placementos.common.ApiResponse;
import com.placementos.dto.career.CareerRoleDetailResponse;
import com.placementos.dto.career.CareerRoleResponse;
import com.placementos.dto.career.RoleSkillResponse;
import com.placementos.service.CareerIntelligenceService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public, read-only career catalogue endpoints (reference data only; zero user data).
 * Kept intentionally separate from authenticated user operations in CareerIntelligenceController.
 */
@Validated
@RestController
@RequestMapping("/api/v1/career/roles")
public class CareerCatalogController {

    private final CareerIntelligenceService careerService;

    public CareerCatalogController(CareerIntelligenceService careerService) {
        this.careerService = careerService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CareerRoleResponse>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.ok(careerService.listRoles()));
    }

    @GetMapping("/{roleId}")
    public ResponseEntity<ApiResponse<CareerRoleDetailResponse>> getRoleDetail(
            @PathVariable @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getRoleDetail(roleId)));
    }

    @GetMapping("/{roleId}/skills")
    public ResponseEntity<ApiResponse<List<RoleSkillResponse>>> getRoleSkills(
            @PathVariable @Positive Long roleId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(careerService.getRoleSkills(roleId)));
    }
}
