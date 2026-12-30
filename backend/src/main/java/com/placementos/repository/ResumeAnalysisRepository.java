package com.placementos.repository;

import com.placementos.entity.ResumeAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResumeAnalysisRepository extends JpaRepository<ResumeAnalysis, Long> {

    Optional<ResumeAnalysis> findByIdAndUser_Id(Long id, Long userId);

    List<ResumeAnalysis> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    List<ResumeAnalysis> findAllByResume_IdAndUser_IdOrderByCreatedAtDesc(
            Long resumeId,
            Long userId
    );

    @Query("""
            SELECT a FROM ResumeAnalysis a
            JOIN FETCH a.resume
            WHERE a.user.id = :userId
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    List<ResumeAnalysis> findAllByUserIdWithResumeOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("""
            SELECT a FROM ResumeAnalysis a
            JOIN FETCH a.resume
            WHERE a.user.id = :userId AND a.resume.id = :resumeId
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    List<ResumeAnalysis> findAllByUserIdAndResumeIdWithResumeOrderByCreatedAtDesc(
            @Param("userId") Long userId,
            @Param("resumeId") Long resumeId
    );

    @Query("""
            SELECT a FROM ResumeAnalysis a
            JOIN FETCH a.resume
            WHERE a.id = :analysisId AND a.user.id = :userId
            """)
    Optional<ResumeAnalysis> findByIdAndUserIdWithResume(
            @Param("analysisId") Long analysisId,
            @Param("userId") Long userId
    );

    @Query("""
            SELECT a.resume.id AS resumeId, COUNT(a.id) AS total
            FROM ResumeAnalysis a
            WHERE a.user.id = :userId
            GROUP BY a.resume.id
            """)
    List<ResumeAnalysisCount> countGroupedByResumeId(@Param("userId") Long userId);

    @Query("""
            SELECT COUNT(a.id) AS totalAnalyses,
                   COALESCE(AVG(a.matchScore), 0.0) AS averageMatchScore,
                   COALESCE(MAX(a.matchScore), 0.0) AS highestMatchScore
            FROM ResumeAnalysis a
            WHERE a.user.id = :userId
            """)
    ResumeAnalysisAggregate getAggregateStats(@Param("userId") Long userId);

    Optional<ResumeAnalysis> findFirstByUser_IdOrderByCreatedAtDescIdDesc(Long userId);

    long countByResume_IdAndUser_Id(Long resumeId, Long userId);

    void deleteAllByResume_IdAndUser_Id(Long resumeId, Long userId);

    interface ResumeAnalysisCount {
        Long getResumeId();
        long getTotal();
    }

    interface ResumeAnalysisAggregate {
        long getTotalAnalyses();
        Double getAverageMatchScore();
        Double getHighestMatchScore();
    }
}
