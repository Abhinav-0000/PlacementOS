package com.placementos.dto.career;

public record CareerRoleResponse(
        Long id,
        String code,
        String name,
        String tagline,
        String description,
        int dsaTargetPoints,
        int displayOrder,
        long skillCount,
        long coreSkillCount
) {
}
