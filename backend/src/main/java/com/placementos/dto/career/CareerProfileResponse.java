package com.placementos.dto.career;

import java.time.Instant;

public record CareerProfileResponse(
        Long id,
        Long targetRoleId,
        String targetRoleCode,
        String targetRoleName,
        int weeklyStudyHours,
        Instant updatedAt
) {
}
