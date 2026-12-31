package com.placementos.dto.career;

import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillPriorityTier;

import java.util.List;

public record RoleSkillResponse(
        Long skillId,
        String slug,
        String name,
        SkillCategory category,
        String description,
        int estimatedHours,
        String resourceHint,
        boolean coreCs,
        int requiredLevel,
        String requiredLevelLabel,
        double weight,
        SkillPriorityTier priorityTier,
        boolean required,
        List<String> prerequisites
) {
}
