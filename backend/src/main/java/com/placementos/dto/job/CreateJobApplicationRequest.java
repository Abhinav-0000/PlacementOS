package com.placementos.dto.job;

import com.placementos.entity.JobApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateJobApplicationRequest(
        @NotBlank(message = "Company name is required")
        @Size(min = 1, max = 150, message = "Company name must not exceed 150 characters")
        String companyName,

        @NotBlank(message = "Job role is required")
        @Size(min = 2, max = 150, message = "Job role must be between 2 and 150 characters")
        String jobRole,

        @Size(max = 10000, message = "Job description must not exceed 10000 characters")
        String jobDescription,

        @Size(max = 500, message = "Job URL must not exceed 500 characters")
        @Pattern(
                regexp = "^$|^https?://\\S+$",
                message = "Job URL must start with http:// or https://"
        )
        String jobUrl,

        @Size(max = 120, message = "Location must not exceed 120 characters")
        String location,

        LocalDate applicationDeadline,

        @NotNull(message = "Application status is required")
        JobApplicationStatus status,

        LocalDate appliedAt,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters")
        String notes
) {
}
