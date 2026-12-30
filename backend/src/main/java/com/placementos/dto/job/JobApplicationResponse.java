package com.placementos.dto.job;

import com.placementos.entity.JobApplication;
import com.placementos.entity.JobApplicationStatus;

import java.time.Instant;
import java.time.LocalDate;

public record JobApplicationResponse(
        Long id,
        String companyName,
        String jobRole,
        String jobDescription,
        String jobUrl,
        String location,
        LocalDate applicationDeadline,
        JobApplicationStatus status,
        LocalDate appliedAt,
        String notes,
        int roundCount,
        Instant nextScheduledRoundAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static JobApplicationResponse from(
            JobApplication application,
            int roundCount,
            Instant nextScheduledRoundAt
    ) {
        return new JobApplicationResponse(
                application.getId(),
                application.getCompanyName(),
                application.getJobRole(),
                application.getJobDescription(),
                application.getJobUrl(),
                application.getLocation(),
                application.getApplicationDeadline(),
                application.getStatus(),
                application.getAppliedAt(),
                application.getNotes(),
                roundCount,
                nextScheduledRoundAt,
                application.getCreatedAt(),
                application.getUpdatedAt()
        );
    }
}
