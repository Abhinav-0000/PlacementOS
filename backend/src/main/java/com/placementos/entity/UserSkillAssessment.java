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
        name = "user_skill_assessments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_skill_assess_pair",
                        columnNames = {"user_id", "skill_id"}
                )
        },
        indexes = {
                @Index(name = "idx_user_skill_assess_user", columnList = "user_id"),
                @Index(name = "idx_user_skill_assess_skill", columnList = "skill_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class UserSkillAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Skill skill;

    @Column(name = "self_assessed_level", nullable = false)
    private int selfAssessedLevel = 0;

    @Column(name = "evidence_score", nullable = false)
    private double evidenceScore = 0.0;

    @Column(name = "evidence_level", nullable = false)
    private int evidenceLevel = 0;

    @Column(name = "effective_level", nullable = false)
    private int effectiveLevel = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "confidence", nullable = false, length = 16)
    private SkillConfidence confidence = SkillConfidence.NONE;

    @Column(name = "evidence_summary_json", columnDefinition = "TEXT")
    private String evidenceSummaryJson;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "assessed_at")
    private Instant assessedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserSkillAssessment() {
        // Required by JPA
    }

    public UserSkillAssessment(User user, Skill skill, int selfAssessedLevel, String notes, Instant assessedAt) {
        this.user = user;
        this.skill = skill;
        this.selfAssessedLevel = selfAssessedLevel;
        this.notes = notes;
        this.assessedAt = assessedAt;
    }

    @PrePersist
    @PreUpdate
    private void validate() {
        validateLevel(selfAssessedLevel, "selfAssessedLevel");
        validateLevel(evidenceLevel, "evidenceLevel");
        validateLevel(effectiveLevel, "effectiveLevel");
        if (evidenceScore < 0.0 || evidenceScore > 100.0) {
            throw new IllegalArgumentException("evidenceScore must be between 0 and 100");
        }
        if (this.notes != null) {
            String trimmed = this.notes.trim();
            this.notes = trimmed.isEmpty() ? null : trimmed;
        }
    }

    private void validateLevel(int value, String field) {
        if (value < 0 || value > 4) {
            throw new IllegalArgumentException(field + " must be between 0 and 4");
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Skill getSkill() {
        return skill;
    }

    public int getSelfAssessedLevel() {
        return selfAssessedLevel;
    }

    public void setSelfAssessedLevel(int selfAssessedLevel) {
        this.selfAssessedLevel = selfAssessedLevel;
    }

    public double getEvidenceScore() {
        return evidenceScore;
    }

    public void setEvidenceScore(double evidenceScore) {
        this.evidenceScore = evidenceScore;
    }

    public int getEvidenceLevel() {
        return evidenceLevel;
    }

    public void setEvidenceLevel(int evidenceLevel) {
        this.evidenceLevel = evidenceLevel;
    }

    public int getEffectiveLevel() {
        return effectiveLevel;
    }

    public void setEffectiveLevel(int effectiveLevel) {
        this.effectiveLevel = effectiveLevel;
    }

    public SkillConfidence getConfidence() {
        return confidence;
    }

    public void setConfidence(SkillConfidence confidence) {
        this.confidence = confidence;
    }

    public String getEvidenceSummaryJson() {
        return evidenceSummaryJson;
    }

    public void setEvidenceSummaryJson(String evidenceSummaryJson) {
        this.evidenceSummaryJson = evidenceSummaryJson;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(Instant assessedAt) {
        this.assessedAt = assessedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
