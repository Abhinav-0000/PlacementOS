package com.placementos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.time.Instant;

/**
 * Immutable timeline entry for a job application.
 * Captures structured previous_status / new_status on status transitions so
 * funnel analytics stay accurate even after later moves (e.g. INTERVIEW -> REJECTED).
 */
@Entity
@Table(
        name = "job_application_events",
        indexes = {
                @Index(name = "idx_job_events_app_occurred", columnList = "job_application_id, occurred_at"),
                @Index(name = "idx_job_events_user_occurred", columnList = "user_id, occurred_at"),
                @Index(name = "idx_job_events_user_new_status", columnList = "user_id, new_status")
        }
)
public class JobApplicationEvent {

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

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private JobEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private JobApplicationStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 20)
    private JobApplicationStatus newStatus;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "details", length = 500)
    private String details;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected JobApplicationEvent() {
        // Required by JPA
    }

    public JobApplicationEvent(
            User user,
            JobApplication jobApplication,
            JobEventType eventType,
            JobApplicationStatus previousStatus,
            JobApplicationStatus newStatus,
            String title,
            String details,
            Instant occurredAt
    ) {
        this.user = user;
        this.jobApplication = jobApplication;
        this.eventType = eventType;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.title = title;
        this.details = details;
        this.occurredAt = occurredAt;
    }

    @PrePersist
    private void normalize() {
        if (this.title != null) {
            this.title = this.title.trim();
        }
        if (this.details != null) {
            String trimmed = this.details.trim();
            this.details = trimmed.isEmpty() ? null : trimmed;
        }
        if (this.occurredAt == null) {
            this.occurredAt = Instant.now();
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

    public JobEventType getEventType() {
        return eventType;
    }

    public JobApplicationStatus getPreviousStatus() {
        return previousStatus;
    }

    public JobApplicationStatus getNewStatus() {
        return newStatus;
    }

    public String getTitle() {
        return title;
    }

    public String getDetails() {
        return details;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
