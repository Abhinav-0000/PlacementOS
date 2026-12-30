package com.placementos.dto.job;

import com.placementos.entity.RoundOutcome;
import com.placementos.entity.RoundType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record UpdateRoundRequest(
        @NotNull(message = "Round number is required")
        @Min(value = 1, message = "Round number must be at least 1")
        Integer roundNumber,

        @NotBlank(message = "Round name is required")
        @Size(min = 2, max = 120, message = "Round name must be between 2 and 120 characters")
        String roundName,

        @NotNull(message = "Round type is required")
        RoundType roundType,

        Instant scheduledAt,

        @NotNull(message = "Round outcome is required")
        RoundOutcome outcome,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters")
        String notes
) {
}
