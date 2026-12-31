package com.placementos.dto.career;

import java.time.Instant;
import java.util.List;

/**
 * Transparent, explainable role-specific career readiness result (formula v1.0).
 */
public record CareerReadinessResult(
        Long roleId,
        String roleCode,
        String roleName,
        String formulaVersion,
        double overallScore,
        double technicalSkillScore,
        double coreSkillCoverage,
        double dsaScore,
        double revisionScore,
        double resumeScore,
        double roadmapCompletionScore,
        List<PillarBreakdown> pillars,
        List<String> importantMissingSkills,
        List<String> strongestSkills,
        List<String> recommendations,
        List<String> dataCaveats,
        Instant calculatedAt
) {
    public record PillarBreakdown(
            String key,
            String label,
            double weightPercent,
            double score,
            double weightedContribution,
            String explanation
    ) {
    }
}
