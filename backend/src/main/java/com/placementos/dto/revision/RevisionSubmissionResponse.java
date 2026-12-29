package com.placementos.dto.revision;

import java.time.Instant;

public record RevisionSubmissionResponse(
        RevisionHistoryResponse revision,
        int previousIntervalDays,
        int newIntervalDays,
        int newStreak,
        Instant nextReviewAt,
        String explanation
) {
}
