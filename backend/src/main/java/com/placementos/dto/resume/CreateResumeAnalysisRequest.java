package com.placementos.dto.resume;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateResumeAnalysisRequest(

        @NotNull
        @Positive
        Long resumeId,

        @Size(max = 150)
        String jobTitle,

        @Size(max = 150)
        String companyName,

        @NotBlank
        @Size(max = 20000)
        String jobDescription

) {
}
