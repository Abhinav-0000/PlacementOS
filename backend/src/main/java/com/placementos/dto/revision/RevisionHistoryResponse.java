package com.placementos.dto.revision;

import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaRevision;
import com.placementos.entity.RecallResult;

import java.time.Instant;

public record RevisionHistoryResponse(
        Long id,
        Long problemId,
        String problemTitle,
        String problemTopic,
        Difficulty problemDifficulty,
        RecallResult recallResult,
        int confidence,
        int timeTakenMinutes,
        boolean solvedIndependently,
        String notes,
        int previousIntervalDays,
        int newIntervalDays,
        String explanation,
        Instant reviewedAt,
        Instant nextReviewAt,
        Instant createdAt
) {
    public static RevisionHistoryResponse from(DsaRevision revision) {
        return new RevisionHistoryResponse(
                revision.getId(),
                revision.getProblem().getId(),
                revision.getProblem().getTitle(),
                revision.getProblem().getTopic(),
                revision.getProblem().getDifficulty(),
                revision.getRecallResult(),
                revision.getConfidence(),
                revision.getTimeTakenMinutes(),
                revision.isSolvedIndependently(),
                revision.getNotes(),
                revision.getPreviousIntervalDays(),
                revision.getNewIntervalDays(),
                revision.getExplanation(),
                revision.getReviewedAt(),
                revision.getNextReviewAt(),
                revision.getCreatedAt()
        );
    }
}
