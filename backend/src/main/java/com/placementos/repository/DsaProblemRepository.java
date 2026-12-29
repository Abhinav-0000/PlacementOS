package com.placementos.repository;

import com.placementos.entity.DsaProblem;
import com.placementos.entity.ProblemStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DsaProblemRepository
        extends JpaRepository<DsaProblem, Long>, JpaSpecificationExecutor<DsaProblem> {

    Optional<DsaProblem> findByIdAndUserId(Long id, Long userId);

    List<DsaProblem> findAllByUserIdOrderByUpdatedAtDesc(Long userId);

    List<DsaProblem> findAllByUserIdAndNextReviewAtIsNotNullAndNextReviewAtBeforeOrderByNextReviewAtAsc(
            Long userId,
            Instant cutoffExclusive
    );

    List<DsaProblem> findAllByUserIdAndNextReviewAtGreaterThanEqualAndNextReviewAtBeforeOrderByNextReviewAtAsc(
            Long userId,
            Instant startInclusive,
            Instant endExclusive
    );

    List<DsaProblem> findAllByUserIdAndStatusAndNextReviewAtIsNullOrderByUpdatedAtDesc(
            Long userId,
            ProblemStatus status
    );
}
