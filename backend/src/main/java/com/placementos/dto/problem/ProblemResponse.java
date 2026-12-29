package com.placementos.dto.problem;

import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.ProblemStatus;

import java.time.Instant;
import java.time.LocalDate;

public record ProblemResponse(
        Long id,
        String title,
        String problemUrl,
        Difficulty difficulty,
        String topic,
        ProblemStatus status,
        String notes,
        LocalDate dateSolved,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProblemResponse from(DsaProblem problem) {
        return new ProblemResponse(
                problem.getId(),
                problem.getTitle(),
                problem.getProblemUrl(),
                problem.getDifficulty(),
                problem.getTopic(),
                problem.getStatus(),
                problem.getNotes(),
                problem.getDateSolved(),
                problem.getCreatedAt(),
                problem.getUpdatedAt()
        );
    }
}
