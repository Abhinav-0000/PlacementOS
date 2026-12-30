package com.placementos.dto.resume;

import java.time.Instant;

public record ResumeStatsResponse(
        long totalResumes,
        long totalAnalyses,
        double averageMatchScore,
        double highestMatchScore,
        LatestAnalysisItem latestAnalysis
) {
    public record LatestAnalysisItem(
            Long id,
            Long resumeId,
            String jobTitle,
            String companyName,
            Double matchScore,
            Instant createdAt
    ) {
    }
}
