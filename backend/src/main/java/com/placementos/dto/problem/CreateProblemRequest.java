package com.placementos.dto.problem;

import com.placementos.entity.Difficulty;
import com.placementos.entity.ProblemStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateProblemRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 2, max = 180, message = "Title must be between 2 and 180 characters")
        String title,

        @Size(max = 500, message = "Problem URL must not exceed 500 characters")
        @Pattern(
                regexp = "^$|^https?://\\S+$",
                message = "Problem URL must start with http:// or https://"
        )
        String problemUrl,

        @NotNull(message = "Difficulty is required")
        Difficulty difficulty,

        @NotBlank(message = "Topic is required")
        @Size(min = 2, max = 80, message = "Topic must be between 2 and 80 characters")
        String topic,

        @NotNull(message = "Status is required")
        ProblemStatus status,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters")
        String notes,

        LocalDate dateSolved
) {
}
