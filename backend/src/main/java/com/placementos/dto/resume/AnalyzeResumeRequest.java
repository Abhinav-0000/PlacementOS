package com.placementos.dto.resume;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/v1/resumes/{id}/analyze.
 * Resume identity comes strictly from the authenticated path resource, never the body.
 */
public record AnalyzeResumeRequest(
        @Size(max = 150, message = "Job title must not exceed 150 characters")
        String jobTitle,

        @Size(max = 150, message = "Company name must not exceed 150 characters")
        String companyName,

        @NotBlank(message = "Job description is required")
        @Size(min = 20, max = 20000, message = "Job description must be between 20 and 20000 characters")
        String jobDescription
) {
}
