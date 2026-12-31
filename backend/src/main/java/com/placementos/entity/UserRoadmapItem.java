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
        name = "user_roadmap_items",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_roadmap_user_role_skill",
                        columnNames = {"user_id", "role_id", "skill_id"}
                )
        },
        indexes = {
                @Index(name = "idx_user_roadmap_user_role_order", columnList = "user_id, role_id, step_order"),
                @Index(name = "idx_user_roadmap_user_status", columnList = "user_id, status")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class UserRoadmapItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CareerRole role;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Skill skill;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "phase_label", nullable = false, length = 24)
    private RoadmapPhase phaseLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RoadmapItemStatus status = RoadmapItemStatus.NOT_STARTED;

    @Column(name = "target_level", nullable = false)
    private int targetLevel;

    @Column(name = "effective_level_snapshot", nullable = false)
    private int effectiveLevelSnapshot = 0;

    @Column(name = "gap_score", nullable = false)
    private double gapScore = 0.0;

    @Column(name = "is_blocked", nullable = false)
    private boolean blocked = false;

    @Column(name = "blocked_by_json", columnDefinition = "TEXT")
    private String blockedByJson;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "estimated_hours", nullable = false)
    private int estimatedHours;

    @Column(name = "completed_at")
    private Instant completedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserRoadmapItem() {
        // Required by JPA
    }

    public UserRoadmapItem(
            User user,
            CareerRole role,
            Skill skill,
            int stepOrder,
            RoadmapPhase phaseLabel,
            int targetLevel,
            int effectiveLevelSnapshot,
            double gapScore,
            boolean blocked,
            String blockedByJson,
            String reason,
            int estimatedHours
    ) {
        this.user = user;
        this.role = role;
        this.skill = skill;
        this.stepOrder = stepOrder;
        this.phaseLabel = phaseLabel;
        this.targetLevel = targetLevel;
        this.effectiveLevelSnapshot = effectiveLevelSnapshot;
        this.gapScore = gapScore;
        this.blocked = blocked;
        this.blockedByJson = blockedByJson;
        this.reason = reason;
        this.estimatedHours = estimatedHours;
    }

    @PrePersist
    @PreUpdate
    private void validate() {
        if (this.stepOrder < 1) {
            throw new IllegalArgumentException("stepOrder must be at least 1");
        }
        if (this.targetLevel < 1 || this.targetLevel > 4) {
            throw new IllegalArgumentException("targetLevel must be between 1 and 4");
        }
        if (this.effectiveLevelSnapshot < 0 || this.effectiveLevelSnapshot > 4) {
            throw new IllegalArgumentException("effectiveLevelSnapshot must be between 0 and 4");
        }
        if (this.estimatedHours < 0) {
            throw new IllegalArgumentException("estimatedHours cannot be negative");
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public CareerRole getRole() {
        return role;
    }

    public Skill getSkill() {
        return skill;
    }

    public int getStepOrder() {
        return stepOrder;
    }

    public void setStepOrder(int stepOrder) {
        this.stepOrder = stepOrder;
    }

    public RoadmapPhase getPhaseLabel() {
        return phaseLabel;
    }

    public void setPhaseLabel(RoadmapPhase phaseLabel) {
        this.phaseLabel = phaseLabel;
    }

    public RoadmapItemStatus getStatus() {
        return status;
    }

    public void setStatus(RoadmapItemStatus status) {
        this.status = status;
    }

    public int getTargetLevel() {
        return targetLevel;
    }

    public void setTargetLevel(int targetLevel) {
        this.targetLevel = targetLevel;
    }

    public int getEffectiveLevelSnapshot() {
        return effectiveLevelSnapshot;
    }

    public void setEffectiveLevelSnapshot(int effectiveLevelSnapshot) {
        this.effectiveLevelSnapshot = effectiveLevelSnapshot;
    }

    public double getGapScore() {
        return gapScore;
    }

    public void setGapScore(double gapScore) {
        this.gapScore = gapScore;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public String getBlockedByJson() {
        return blockedByJson;
    }

    public void setBlockedByJson(String blockedByJson) {
        this.blockedByJson = blockedByJson;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }

    public void setEstimatedHours(int estimatedHours) {
        this.estimatedHours = estimatedHours;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
