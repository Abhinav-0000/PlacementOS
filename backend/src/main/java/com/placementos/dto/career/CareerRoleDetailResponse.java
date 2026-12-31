package com.placementos.dto.career;

import java.util.List;

public record CareerRoleDetailResponse(
        Long id,
        String code,
        String name,
        String tagline,
        String description,
        int dsaTargetPoints,
        int displayOrder,
        List<RoleSkillResponse> skills
) {
}
