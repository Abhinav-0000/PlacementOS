package com.placementos.dto.career;

import java.time.Instant;
import java.util.List;

public record ReadinessSnapshotResponse(
        Long id,
        Long roleId,
        String roleCode,
        String roleName,
        double overallScore,
        double technicalSkillScore,
        double dsaScore,
        double revisionScore,
        double resumeScore,
        double roadmapCompletionScore,
        List<CareerReadinessResult.PillarBreakdown> pillars,
        List<String> importantMissingSkills,
        String formulaVersion,
        Instant calculatedAt
) {
}
