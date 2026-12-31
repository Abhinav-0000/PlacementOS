package com.placementos.dto.career;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SkillAssessmentItemRequest(
        @NotNull(message = "Skill ID is required")
        @Positive(message = "Skill ID must be positive")
        Long skillId,

        @NotNull(message = "Self-assessed proficiency level is required")
        @Min(value = 0, message = "Proficiency level must be between 0 and 4")
        @Max(value = 4, message = "Proficiency level must be between 0 and 4")
        Integer selfAssessedLevel,

        @Size(max = 500, message = "Notes must not exceed 500 characters")
        String notes
) {
}
