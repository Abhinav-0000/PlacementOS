package com.placementos.dto.career;

import jakarta.validation.constraints.Positive;

public record GenerateRoadmapRequest(
        @Positive(message = "Career role ID must be positive")
        Long roleId
) {
}
