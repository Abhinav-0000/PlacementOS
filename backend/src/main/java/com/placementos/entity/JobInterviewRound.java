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
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(
        name = "job_interview_rounds",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_job_rounds_app_number",
                        columnNames = {"job_application_id", "round_number"}
                )
        },
        indexes = {
                @Index(name = "idx_job_rounds_user_scheduled", columnList = "user_id, scheduled_at"),
                @Index(name = "idx_job_rounds_app_id", columnList = "job_application_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class JobInterviewRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_application_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private JobApplication jobApplication;

    @Column(name = "round_number", nullable = false)
    private int roundNumber;

    @Column(name = "round_name", nullable = false, length = 120)
    private String roundName;

    @Enumerated(EnumType.STRING)
    @Column(name = "round_type", nullable = false, length = 24)
    private RoundType roundType;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 20)
    private RoundOutcome outcome;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected JobInterviewRound() {
        // Required by JPA
    }

    public JobInterviewRound(
            User user,
            JobApplication jobApplication,
            int roundNumber,
            String roundName,
            RoundType roundType,
            Instant scheduledAt,
            RoundOutcome outcome,
            String notes
    ) {
        this.user = user;
        this.jobApplication = jobApplication;
        this.roundNumber = roundNumber;
        this.roundName = roundName;
        this.roundType = roundType;
        this.scheduledAt = scheduledAt;
        this.outcome = outcome;
        this.notes = notes;
    }

    @PrePersist
    @PreUpdate
    private void normalize() {
        if (this.roundName != null) {
            this.roundName = this.roundName.trim();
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

    public JobApplication getJobApplication() {
        return jobApplication;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public void setRoundNumber(int roundNumber) {
        this.roundNumber = roundNumber;
    }

    public String getRoundName() {
        return roundName;
    }

    public void setRoundName(String roundName) {
        this.roundName = roundName;
    }

    public RoundType getRoundType() {
        return roundType;
    }

    public void setRoundType(RoundType roundType) {
        this.roundType = roundType;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(Instant scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public RoundOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(RoundOutcome outcome) {
        this.outcome = outcome;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
