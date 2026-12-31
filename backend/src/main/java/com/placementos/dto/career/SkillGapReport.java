package com.placementos.dto.career;

import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.SkillPriorityTier;

import java.util.List;

/**
 * Result of comparing a user's evidence profile against a target career role's requirements.
 * Every requirement appears in exactly one mutually exclusive bucket:
 * STRONG, NEEDS_IMPROVEMENT, MISSING, or BONUS.
 */
public record SkillGapReport(
        Long roleId,
        String roleCode,
        String roleName,
        int totalRequirements,
        int strongCount,
        int needsImprovementCount,
        int missingCount,
        int bonusCount,
        int totalEstimatedHoursRemaining,
        List<SkillGapItem> allItems,
        List<SkillGapItem> strongSkills,
        List<SkillGapItem> needsImprovementSkills,
        List<SkillGapItem> missingSkills,
        List<SkillGapItem> bonusSkills
) {
    public enum GapClassification {
        STRONG,
        NEEDS_IMPROVEMENT,
        MISSING,
        BONUS
    }

    public record SkillGapItem(
            Long skillId,
            String skillSlug,
            String skillName,
            SkillCategory category,
            SkillPriorityTier priorityTier,
            boolean required,
            int requiredLevel,
            int selfAssessedLevel,
            int verifiedEvidenceLevel,
            double verifiedEvidenceScore,
            int currentEstimatedLevel,
            int skillGap,
            SkillConfidence confidence,
            boolean mentionedInResume,
            GapClassification classification,
            double weight,
            double priorityScore,
            int estimatedLearningHours,
            String explanation
    ) {
    }
}
