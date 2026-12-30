package com.placementos.dto.job;

import com.placementos.entity.JobInterviewRound;
import com.placementos.entity.RoundOutcome;
import com.placementos.entity.RoundType;

import java.time.Instant;

public record JobRoundResponse(
        Long id,
        Long jobApplicationId,
        int roundNumber,
        String roundName,
        RoundType roundType,
        Instant scheduledAt,
        RoundOutcome outcome,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public static JobRoundResponse from(JobInterviewRound round) {
        return new JobRoundResponse(
                round.getId(),
                round.getJobApplication().getId(),
                round.getRoundNumber(),
                round.getRoundName(),
                round.getRoundType(),
                round.getScheduledAt(),
                round.getOutcome(),
                round.getNotes(),
                round.getCreatedAt(),
                round.getUpdatedAt()
        );
    }
}
