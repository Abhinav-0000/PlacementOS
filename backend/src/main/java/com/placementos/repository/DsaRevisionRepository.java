package com.placementos.repository;

import com.placementos.entity.DsaRevision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DsaRevisionRepository extends JpaRepository<DsaRevision, Long> {

    @Query("""
            SELECT r FROM DsaRevision r
            JOIN FETCH r.problem
            WHERE r.user.id = :userId
            ORDER BY r.reviewedAt DESC, r.id DESC
            """)
    List<DsaRevision> findAllByUserIdWithProblemOrderByReviewedAtDesc(@Param("userId") Long userId);

    @Query("""
            SELECT r FROM DsaRevision r
            JOIN FETCH r.problem
            WHERE r.user.id = :userId AND r.problem.id = :problemId
            ORDER BY r.reviewedAt DESC, r.id DESC
            """)
    List<DsaRevision> findAllByUserIdAndProblemIdWithProblemOrderByReviewedAtDesc(
            @Param("userId") Long userId,
            @Param("problemId") Long problemId
    );

    void deleteAllByProblemIdAndUserId(Long problemId, Long userId);
}
