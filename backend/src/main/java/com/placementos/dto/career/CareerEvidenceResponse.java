package com.placementos.dto.career;

import com.placementos.dto.career.CareerEvidenceReport.SkillEvidence;

import java.util.Map;

/**
 * Public API response DTO for career evidence aggregation.
 * Maps from the internal {@link CareerEvidenceReport} without exposing internal user IDs.
 */
public record CareerEvidenceResponse(
        int dsaSolvedTotal,
        int easySolved,
        int mediumSolved,
        int hardSolved,
        double dsaWeightedPoints,
        int totalRevisions,
        double independentRecallRate,
        double averageRevisionConfidence,
        boolean hasParsedResume,
        int resumeAnalysesCount,
        double averageResumeJdMatchScore,
        Map<String, SkillEvidence> skillsBySlug
) {
    public static CareerEvidenceResponse from(CareerEvidenceReport report) {
        return new CareerEvidenceResponse(
                report.dsaSolvedTotal(),
                report.easySolved(),
                report.mediumSolved(),
                report.hardSolved(),
                report.dsaWeightedPoints(),
                report.totalRevisions(),
                report.independentRecallRate(),
                report.averageRevisionConfidence(),
                report.hasParsedResume(),
                report.resumeAnalysesCount(),
                report.averageResumeJdMatchScore(),
                report.skillsBySlug()
        );
    }
}
