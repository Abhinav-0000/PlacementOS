package com.placementos.dto.job;

import com.placementos.entity.JobApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateJobStatusRequest(
        @NotNull(message = "Application status is required")
        JobApplicationStatus status,

        @Size(max = 400, message = "Note must not exceed 400 characters")
        String note
) {
}
