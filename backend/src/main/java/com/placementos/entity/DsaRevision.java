package com.placementos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(
        name = "dsa_revisions",
        indexes = {
                @Index(name = "idx_dsa_revisions_user_reviewed_at", columnList = "user_id, reviewed_at"),
                @Index(name = "idx_dsa_revisions_user_problem", columnList = "user_id, problem_id"),
                @Index(name = "idx_dsa_revisions_problem_reviewed_at", columnList = "problem_id, reviewed_at")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class DsaRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private DsaProblem problem;

    @Enumerated(EnumType.STRING)
    @Column(name = "recall_result", nullable = false, length = 16)
    private RecallResult recallResult;

    @Column(name = "confidence", nullable = false)
    private int confidence;

    @Column(name = "time_taken_minutes", nullable = false)
    private int timeTakenMinutes;

    @Column(name = "solved_independently", nullable = false)
    private boolean solvedIndependently;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "previous_interval_days", nullable = false)
    private int previousIntervalDays;

    @Column(name = "new_interval_days", nullable = false)
    private int newIntervalDays;

    @Column(name = "explanation", nullable = false, length = 500)
    private String explanation;

    @Column(name = "reviewed_at", nullable = false)
    private Instant reviewedAt;

    @Column(name = "next_review_at", nullable = false)
    private Instant nextReviewAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DsaRevision() {
        // Required by JPA
    }

    public DsaRevision(
            User user,
            DsaProblem problem,
            RecallResult recallResult,
            int confidence,
            int timeTakenMinutes,
            boolean solvedIndependently,
            String notes,
            int previousIntervalDays,
            int newIntervalDays,
            String explanation,
            Instant reviewedAt,
            Instant nextReviewAt
    ) {
        this.user = user;
        this.problem = problem;
        this.recallResult = recallResult;
        this.confidence = confidence;
        this.timeTakenMinutes = timeTakenMinutes;
        this.solvedIndependently = solvedIndependently;
        this.notes = notes;
        this.previousIntervalDays = previousIntervalDays;
        this.newIntervalDays = newIntervalDays;
        this.explanation = explanation;
        this.reviewedAt = reviewedAt;
        this.nextReviewAt = nextReviewAt;
    }

    @PrePersist
    private void normalize() {
        if (this.notes != null) {
            String trimmed = this.notes.trim();
            this.notes = trimmed.isEmpty() ? null : trimmed;
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public DsaProblem getProblem() {
        return problem;
    }

    public RecallResult getRecallResult() {
        return recallResult;
    }

    public int getConfidence() {
        return confidence;
    }

    public int getTimeTakenMinutes() {
        return timeTakenMinutes;
    }

    public boolean isSolvedIndependently() {
        return solvedIndependently;
    }

    public String getNotes() {
        return notes;
    }

    public int getPreviousIntervalDays() {
        return previousIntervalDays;
    }

    public int getNewIntervalDays() {
        return newIntervalDays;
    }

    public String getExplanation() {
        return explanation;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getNextReviewAt() {
        return nextReviewAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
