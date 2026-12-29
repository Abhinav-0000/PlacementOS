package com.placementos.dto.revision;

import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.ProblemStatus;

import java.time.Instant;
import java.time.LocalDate;

public record RevisionItemResponse(
        Long problemId,
        String title,
        String problemUrl,
        Difficulty difficulty,
        String topic,
        ProblemStatus status,
        LocalDate dateSolved,
        Instant lastReviewedAt,
        Instant nextReviewAt,
        int currentIntervalDays,
        int revisionCount,
        int revisionStreak,
        String bucket
) {
    public static RevisionItemResponse from(DsaProblem problem, String bucket) {
        return new RevisionItemResponse(
                problem.getId(),
                problem.getTitle(),
                problem.getProblemUrl(),
                problem.getDifficulty(),
                problem.getTopic(),
                problem.getStatus(),
                problem.getDateSolved(),
                problem.getLastReviewedAt(),
                problem.getNextReviewAt(),
                problem.getCurrentIntervalDays(),
                problem.getRevisionCount(),
                problem.getRevisionStreak(),
                bucket
        );
    }
}
