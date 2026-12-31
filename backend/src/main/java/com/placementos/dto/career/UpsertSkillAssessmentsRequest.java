package com.placementos.dto.career;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpsertSkillAssessmentsRequest(
        @NotEmpty(message = "At least one skill assessment is required")
        @Size(max = 100, message = "Cannot update more than 100 skill assessments in a single request")
        List<@NotNull(message = "Assessment item must not be null") @Valid SkillAssessmentItemRequest> items
) {
}
