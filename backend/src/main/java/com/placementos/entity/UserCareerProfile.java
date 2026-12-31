package com.placementos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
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

/**
 * 1:1 career-preferences extension for {@link User} so the Phase 2 users table stays untouched.
 */
@Entity
@Table(
        name = "user_career_profiles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_user_career_profiles_user", columnNames = "user_id")
        },
        indexes = {
                @Index(name = "idx_user_career_profiles_role", columnList = "target_role_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class UserCareerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_role_id", nullable = false)
    private CareerRole targetRole;

    @Column(name = "weekly_study_hours", nullable = false)
    private int weeklyStudyHours = 10;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserCareerProfile() {
        // Required by JPA
    }

    public UserCareerProfile(User user, CareerRole targetRole, int weeklyStudyHours) {
        this.user = user;
        this.targetRole = targetRole;
        this.weeklyStudyHours = weeklyStudyHours;
    }

    @PrePersist
    @PreUpdate
    private void validate() {
        if (this.weeklyStudyHours < 1 || this.weeklyStudyHours > 80) {
            throw new IllegalArgumentException("weeklyStudyHours must be between 1 and 80");
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public CareerRole getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(CareerRole targetRole) {
        this.targetRole = targetRole;
    }

    public int getWeeklyStudyHours() {
        return weeklyStudyHours;
    }

    public void setWeeklyStudyHours(int weeklyStudyHours) {
        this.weeklyStudyHours = weeklyStudyHours;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
