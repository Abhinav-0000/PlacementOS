package com.placementos.dto.resume;

import com.placementos.entity.ResumeAnalysis;
import java.time.Instant;

public record ResumeAnalysisResponse(
        Long id,
        Long resumeId,
        String jobTitle,
        String companyName,
        Double matchScore,
        String matchedSkills,
        String missingSkills,
        String recommendations,
        Instant createdAt
) {
    public static ResumeAnalysisResponse from(ResumeAnalysis analysis) {
        return new ResumeAnalysisResponse(
                analysis.getId(),
                analysis.getResume().getId(),
                analysis.getJobTitle(),
                analysis.getCompanyName(),
                analysis.getMatchScore(),
                analysis.getMatchedSkills(),
                analysis.getMissingSkills(),
                analysis.getRecommendations(),
                analysis.getCreatedAt()
        );
    }
}
