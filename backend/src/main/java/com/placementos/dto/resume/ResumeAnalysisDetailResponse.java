package com.placementos.dto.resume;

import java.time.Instant;
import java.util.List;

/**
 * Rich analysis detail returned to the owning user.
 * Never exposes extracted resume text or internal storage paths.
 */
public record ResumeAnalysisDetailResponse(
        Long id,
        Long resumeId,
        String resumeLabel,
        String resumeFilename,
        String jobTitle,
        String companyName,
        String jobDescription,
        Double matchScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> resumeSkills,
        List<String> jobSkills,
        List<String> strengths,
        List<String> recommendations,
        List<String> projectHighlights,
        List<String> educationHighlights,
        List<String> experienceHighlights,
        String explanation,
        String scoreDisclaimer,
        Instant createdAt
) {
}
