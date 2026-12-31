package com.placementos.dto.career;

import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillConfidence;

import java.time.Instant;
import java.util.List;

public record SkillAssessmentResponse(
        Long id,
        Long skillId,
        String skillSlug,
        String skillName,
        SkillCategory category,
        int selfAssessedLevel,
        double verifiedEvidenceScore,
        int verifiedEvidenceLevel,
        int effectiveLevel,
        SkillConfidence confidence,
        boolean mentionedInResume,
        String notes,
        List<String> sources,
        String explanation,
        Instant assessedAt,
        Instant updatedAt
) {
}
