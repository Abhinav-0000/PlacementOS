package com.placementos.dto.resume;

import java.time.Instant;

public record ResumeAnalysisSummaryResponse(
        Long id,
        Long resumeId,
        String resumeLabel,
        String resumeFilename,
        String jobTitle,
        String companyName,
        Double matchScore,
        int matchedCount,
        int missingCount,
        Instant createdAt
) {
}
