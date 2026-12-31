package com.placementos.dto.career;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Updates the authenticated user's target career role and weekly study hours.
 * If {@code weeklyStudyHours} is {@code null}, creating a new profile defaults to 10 hours/week,
 * while updating an existing profile preserves the currently saved value.
 */
public record UpdateCareerProfileRequest(
        @NotNull(message = "Target career role ID is required")
        @Positive(message = "Target career role ID must be positive")
        Long roleId,

        @Min(value = 1, message = "Weekly study hours must be at least 1")
        @Max(value = 80, message = "Weekly study hours must not exceed 80")
        Integer weeklyStudyHours
) {
}
