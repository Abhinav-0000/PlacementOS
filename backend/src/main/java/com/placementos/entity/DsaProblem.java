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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "dsa_problems",
        indexes = {
                @Index(name = "idx_dsa_problems_user_id", columnList = "user_id"),
                @Index(name = "idx_dsa_problems_user_status", columnList = "user_id, status"),
                @Index(name = "idx_dsa_problems_user_difficulty", columnList = "user_id, difficulty"),
                @Index(name = "idx_dsa_problems_user_topic", columnList = "user_id, topic"),
                @Index(name = "idx_dsa_problems_user_date_solved", columnList = "user_id, date_solved"),
                @Index(name = "idx_dsa_problems_user_next_review", columnList = "user_id, next_review_at")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class DsaProblem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "problem_url", length = 500)
    private String problemUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 16)
    private Difficulty difficulty;

    @Column(name = "topic", nullable = false, length = 80)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProblemStatus status;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "date_solved")
    private LocalDate dateSolved;

    @Column(name = "next_review_at")
    private Instant nextReviewAt;

    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    @Column(name = "current_interval_days", nullable = false, columnDefinition = "int default 0")
    private int currentIntervalDays = 0;

    @Column(name = "revision_count", nullable = false, columnDefinition = "int default 0")
    private int revisionCount = 0;

    @Column(name = "revision_streak", nullable = false, columnDefinition = "int default 0")
    private int revisionStreak = 0;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DsaProblem() {
        // Required by JPA
    }

    public DsaProblem(
            User user,
            String title,
            String problemUrl,
            Difficulty difficulty,
            String topic,
            ProblemStatus status,
            String notes,
            LocalDate dateSolved
    ) {
        this.user = user;
        this.title = title;
        this.problemUrl = problemUrl;
        this.difficulty = difficulty;
        this.topic = topic;
        this.status = status;
        this.notes = notes;
        this.dateSolved = dateSolved;
    }

    @PrePersist
    @PreUpdate
    private void normalize() {
        if (this.title != null) {
            this.title = this.title.trim();
        }
        if (this.topic != null) {
            this.topic = this.topic.trim();
        }
        if (this.problemUrl != null) {
            String trimmed = this.problemUrl.trim();
            this.problemUrl = trimmed.isEmpty() ? null : trimmed;
        }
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getProblemUrl() {
        return problemUrl;
    }

    public void setProblemUrl(String problemUrl) {
        this.problemUrl = problemUrl;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public ProblemStatus getStatus() {
        return status;
    }

    public void setStatus(ProblemStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDate getDateSolved() {
        return dateSolved;
    }

    public void setDateSolved(LocalDate dateSolved) {
        this.dateSolved = dateSolved;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getNextReviewAt() {
        return nextReviewAt;
    }

    public void setNextReviewAt(Instant nextReviewAt) {
        this.nextReviewAt = nextReviewAt;
    }

    public Instant getLastReviewedAt() {
        return lastReviewedAt;
    }

    public void setLastReviewedAt(Instant lastReviewedAt) {
        this.lastReviewedAt = lastReviewedAt;
    }

    public int getCurrentIntervalDays() {
        return currentIntervalDays;
    }

    public void setCurrentIntervalDays(int currentIntervalDays) {
        this.currentIntervalDays = currentIntervalDays;
    }

    public int getRevisionCount() {
        return revisionCount;
    }

    public void setRevisionCount(int revisionCount) {
        this.revisionCount = revisionCount;
    }

    public int getRevisionStreak() {
        return revisionStreak;
    }

    public void setRevisionStreak(int revisionStreak) {
        this.revisionStreak = revisionStreak;
    }
}
