package com.placementos.dto.career;

import com.placementos.entity.SkillConfidence;

import java.util.List;
import java.util.Map;

/**
 * Deterministic evidence aggregation result for a single authenticated user.
 * Keeps self-assessed proficiency strictly separate from verified evidence.
 */
public record CareerEvidenceReport(
        Long userId,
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
    public SkillEvidence getSkillEvidence(String slug) {
        return skillsBySlug.getOrDefault(slug, SkillEvidence.empty(slug));
    }

    public record SkillEvidence(
            String skillSlug,
            int selfAssessedLevel,
            double verifiedEvidenceScore,
            int verifiedEvidenceLevel,
            int estimatedLevel,
            SkillConfidence confidence,
            boolean mentionedInResume,
            boolean completedInRoadmap,
            int linkedDsaSolvedCount,
            int linkedRevisionCount,
            String notes,
            List<String> sources,
            String explanation
    ) {
        public static SkillEvidence empty(String slug) {
            return new SkillEvidence(
                    slug,
                    0,
                    0.0,
                    0,
                    0,
                    SkillConfidence.NONE,
                    false,
                    false,
                    0,
                    0,
                    null,
                    List.of(),
                    "No self-assessment or verified evidence recorded yet."
            );
        }
    }
}
