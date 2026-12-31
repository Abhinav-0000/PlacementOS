package com.placementos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Entity
@Table(
        name = "readiness_snapshots",
        indexes = {
                @Index(name = "idx_readiness_snap_user_role_calc", columnList = "user_id, role_id, calculated_at")
        }
)
public class ReadinessSnapshot {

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

    @Column(name = "overall_score", nullable = false)
    private double overallScore;

    @Column(name = "skill_coverage_score", nullable = false)
    private double skillCoverageScore;

    @Column(name = "dsa_score", nullable = false)
    private double dsaScore;

    @Column(name = "revision_score", nullable = false)
    private double revisionScore;

    @Column(name = "resume_score", nullable = false)
    private double resumeScore;

    @Column(name = "roadmap_score", nullable = false)
    private double roadmapScore;

    @Column(name = "breakdown_json", nullable = false, columnDefinition = "TEXT")
    private String breakdownJson;

    @Column(name = "gaps_json", columnDefinition = "TEXT")
    private String gapsJson;

    @Column(name = "formula_version", nullable = false, length = 20)
    private String formulaVersion = "v1.0";

    @Column(name = "calculated_at", nullable = false, updatable = false)
    private Instant calculatedAt;

    protected ReadinessSnapshot() {
        // Required by JPA
    }

    public ReadinessSnapshot(
            User user,
            CareerRole role,
            double overallScore,
            double skillCoverageScore,
            double dsaScore,
            double revisionScore,
            double resumeScore,
            double roadmapScore,
            String breakdownJson,
            String gapsJson,
            String formulaVersion,
            Instant calculatedAt
    ) {
        this.user = user;
        this.role = role;
        this.overallScore = overallScore;
        this.skillCoverageScore = skillCoverageScore;
        this.dsaScore = dsaScore;
        this.revisionScore = revisionScore;
        this.resumeScore = resumeScore;
        this.roadmapScore = roadmapScore;
        this.breakdownJson = breakdownJson;
        this.gapsJson = gapsJson;
        this.formulaVersion = formulaVersion;
        this.calculatedAt = calculatedAt;
    }

    @PrePersist
    private void validate() {
        validateScore(overallScore, "overallScore");
        validateScore(skillCoverageScore, "skillCoverageScore");
        validateScore(dsaScore, "dsaScore");
        validateScore(revisionScore, "revisionScore");
        validateScore(resumeScore, "resumeScore");
        validateScore(roadmapScore, "roadmapScore");
        if (this.formulaVersion == null || this.formulaVersion.isBlank()) {
            this.formulaVersion = "v1.0";
        }
        if (this.calculatedAt == null) {
            this.calculatedAt = Instant.now();
        }
    }

    private void validateScore(double value, String field) {
        if (value < 0.0 || value > 100.0) {
            throw new IllegalArgumentException(field + " must be between 0 and 100");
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

    public double getOverallScore() {
        return overallScore;
    }

    public double getSkillCoverageScore() {
        return skillCoverageScore;
    }

    public double getDsaScore() {
        return dsaScore;
    }

    public double getRevisionScore() {
        return revisionScore;
    }

    public double getResumeScore() {
        return resumeScore;
    }

    public double getRoadmapScore() {
        return roadmapScore;
    }

    public String getBreakdownJson() {
        return breakdownJson;
    }

    public String getGapsJson() {
        return gapsJson;
    }

    public String getFormulaVersion() {
        return formulaVersion;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }
}
