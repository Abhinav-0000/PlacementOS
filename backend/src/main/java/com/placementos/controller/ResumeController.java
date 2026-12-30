package com.placementos.controller;

import com.placementos.common.ApiResponse;
import com.placementos.dto.resume.AnalyzeResumeRequest;
import com.placementos.dto.resume.ResumeAnalysisDetailResponse;
import com.placementos.dto.resume.ResumeAnalysisSummaryResponse;
import com.placementos.dto.resume.ResumeResponse;
import com.placementos.dto.resume.ResumeStatsResponse;
import com.placementos.security.UserPrincipal;
import com.placementos.service.ResumeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeResponse>> upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) @Size(max = 150) String title
    ) {
        ResumeResponse uploaded = resumeService.uploadResume(principal.getId(), file, title);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume uploaded and parsed successfully", uploaded));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.listResumes(principal.getId())));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<ResumeStatsResponse>> stats(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getStats(principal.getId())));
    }

    @GetMapping("/analyses")
    public ResponseEntity<ApiResponse<List<ResumeAnalysisSummaryResponse>>> listAnalyses(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @Positive Long resumeId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.listAnalyses(principal.getId(), resumeId)));
    }

    @GetMapping("/analyses/{analysisId}")
    public ResponseEntity<ApiResponse<ResumeAnalysisDetailResponse>> getAnalysisDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable @Positive Long analysisId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getAnalysisDetail(principal.getId(), analysisId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ResumeResponse>> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable @Positive Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getResume(principal.getId(), id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable @Positive Long id
    ) {
        resumeService.deleteResume(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<ApiResponse<ResumeAnalysisDetailResponse>> analyze(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable @Positive Long id,
            @Valid @RequestBody AnalyzeResumeRequest request
    ) {
        ResumeAnalysisDetailResponse result = resumeService.analyzeResume(principal.getId(), id, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume analysis completed", result));
    }
}
