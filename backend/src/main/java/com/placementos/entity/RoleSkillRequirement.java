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
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(
        name = "role_skill_requirements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_role_skill_req_pair",
                        columnNames = {"role_id", "skill_id"}
                )
        },
        indexes = {
                @Index(name = "idx_role_skill_req_role", columnList = "role_id"),
                @Index(name = "idx_role_skill_req_skill", columnList = "skill_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class RoleSkillRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CareerRole role;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Skill skill;

    @Column(name = "required_level", nullable = false)
    private int requiredLevel;

    @Column(name = "weight", nullable = false)
    private double weight;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_tier", nullable = false, length = 20)
    private SkillPriorityTier priorityTier;

    @Column(name = "is_required", nullable = false)
    private boolean required;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RoleSkillRequirement() {
        // Required by JPA
    }

    public RoleSkillRequirement(
            CareerRole role,
            Skill skill,
            int requiredLevel,
            double weight,
            SkillPriorityTier priorityTier,
            boolean required
    ) {
        this.role = role;
        this.skill = skill;
        this.requiredLevel = requiredLevel;
        this.weight = weight;
        this.priorityTier = priorityTier;
        this.required = required;
    }

    @PrePersist
    @PreUpdate
    private void validate() {
        if (this.requiredLevel < 1 || this.requiredLevel > 4) {
            throw new IllegalArgumentException("requiredLevel must be between 1 and 4");
        }
        if (this.weight <= 0.0) {
            throw new IllegalArgumentException("weight must be positive");
        }
    }

    public Long getId() {
        return id;
    }

    public CareerRole getRole() {
        return role;
    }

    public Skill getSkill() {
        return skill;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public void setRequiredLevel(int requiredLevel) {
        this.requiredLevel = requiredLevel;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public SkillPriorityTier getPriorityTier() {
        return priorityTier;
    }

    public void setPriorityTier(SkillPriorityTier priorityTier) {
        this.priorityTier = priorityTier;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
