package com.placementos.dto.career;

import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.RoadmapPhase;
import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.SkillPriorityTier;

import java.time.Instant;
import java.util.List;

/**
 * Output of deterministic prerequisite-ordered roadmap generation.
 */
public record RoadmapPlanResult(
        Long roleId,
        String roleCode,
        String roleName,
        int weeklyStudyHours,
        int totalItems,
        int completedCount,
        int inProgressCount,
        int remainingCount,
        int totalEstimatedHoursRemaining,
        int estimatedWeeksRemaining,
        List<PlannedRoadmapItem> items,
        List<String> skippedMasteredSkills
) {
    public record PlannedRoadmapItem(
            Long id,
            Long skillId,
            String skillSlug,
            String skillName,
            SkillCategory category,
            SkillPriorityTier priorityTier,
            int stepOrder,
            RoadmapPhase phaseLabel,
            RoadmapItemStatus status,
            int targetLevel,
            int currentEstimatedLevel,
            double gapScore,
            SkillConfidence confidence,
            boolean blocked,
            List<String> prerequisites,
            List<String> blockedBy,
            String reason,
            int estimatedHours,
            Instant completedAt
    ) {
    }
}
