package com.placementos.repository;

import com.placementos.entity.JobInterviewRound;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface JobInterviewRoundRepository extends JpaRepository<JobInterviewRound, Long> {

    List<JobInterviewRound> findAllByJobApplicationIdAndUserIdOrderByRoundNumberAscScheduledAtAsc(
            Long jobApplicationId,
            Long userId
    );

    Optional<JobInterviewRound> findByIdAndJobApplicationIdAndUserId(
            Long id,
            Long jobApplicationId,
            Long userId
    );

    boolean existsByJobApplicationIdAndRoundNumber(Long jobApplicationId, int roundNumber);

    boolean existsByJobApplicationIdAndRoundNumberAndIdNot(Long jobApplicationId, int roundNumber, Long excludedId);

    @Query("""
            SELECT r FROM JobInterviewRound r
            JOIN FETCH r.jobApplication
            WHERE r.user.id = :userId
              AND r.scheduledAt IS NOT NULL
              AND r.scheduledAt >= :fromInclusive
              AND r.outcome = com.placementos.entity.RoundOutcome.SCHEDULED
            ORDER BY r.scheduledAt ASC
            """)
    List<JobInterviewRound> findUpcomingScheduledByUserId(
            @Param("userId") Long userId,
            @Param("fromInclusive") Instant fromInclusive
    );

    List<JobInterviewRound> findAllByUserId(Long userId);

    void deleteAllByJobApplicationIdAndUserId(Long jobApplicationId, Long userId);
}
