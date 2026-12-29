package com.placementos.dto.revision;

import com.placementos.entity.RecallResult;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitRevisionRequest(
        @NotNull(message = "Recall result is required")
        RecallResult recallResult,

        @NotNull(message = "Confidence level is required")
        @Min(value = 1, message = "Confidence must be between 1 and 5")
        @Max(value = 5, message = "Confidence must be between 1 and 5")
        Integer confidence,

        @NotNull(message = "Time taken is required")
        @Min(value = 1, message = "Time taken must be at least 1 minute")
        @Max(value = 600, message = "Time taken must not exceed 600 minutes")
        Integer timeTakenMinutes,

        @NotNull(message = "Independent solving flag is required")
        Boolean solvedIndependently,

        @Size(max = 3000, message = "Notes must not exceed 3000 characters")
        String notes
) {
}
