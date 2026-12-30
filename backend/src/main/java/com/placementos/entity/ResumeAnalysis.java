package com.placementos.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(
        name = "resume_analyses",
        indexes = {
                @Index(name = "idx_analysis_user_id", columnList = "user_id"),
                @Index(name = "idx_analysis_resume_id", columnList = "resume_id"),
                @Index(name = "idx_analysis_user_created", columnList = "user_id, created_at")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class ResumeAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ResumeDocument resume;

    @Column(name = "job_title", length = 150)
    private String jobTitle;

    @Column(name = "company_name", length = 150)
    private String companyName;

    @Column(name = "job_description", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String jobDescription;

    @Column(name = "match_score", nullable = false)
    private Double matchScore;

    @Column(name = "matched_skills", columnDefinition = "TEXT")
    private String matchedSkills;

    @Column(name = "missing_skills", columnDefinition = "TEXT")
    private String missingSkills;

    @Column(name = "recommendations", columnDefinition = "TEXT")
    private String recommendations;

    @Column(name = "resume_skills", columnDefinition = "TEXT")
    private String resumeSkills;

    @Column(name = "job_skills", columnDefinition = "TEXT")
    private String jobSkills;

    @Column(name = "strengths", columnDefinition = "TEXT")
    private String strengths;

    @Column(name = "project_highlights", columnDefinition = "TEXT")
    private String projectHighlights;

    @Column(name = "education_highlights", columnDefinition = "TEXT")
    private String educationHighlights;

    @Column(name = "experience_highlights", columnDefinition = "TEXT")
    private String experienceHighlights;

    @Column(name = "score_explanation", length = 700)
    private String scoreExplanation;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ResumeAnalysis() {
        // Required by JPA
    }

    public ResumeAnalysis(
            User user,
            ResumeDocument resume,
            String jobTitle,
            String companyName,
            String jobDescription,
            Double matchScore,
            String matchedSkills,
            String missingSkills,
            String recommendations
    ) {
        this.user = user;
        this.resume = resume;
        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.jobDescription = jobDescription;
        this.matchScore = matchScore;
        this.matchedSkills = matchedSkills;
        this.missingSkills = missingSkills;
        this.recommendations = recommendations;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public ResumeDocument getResume() {
        return resume;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getJobDescription() {
        return jobDescription;
    }

    public Double getMatchScore() {
        return matchScore;
    }

    public String getMatchedSkills() {
        return matchedSkills;
    }

    public String getMissingSkills() {
        return missingSkills;
    }

    public String getRecommendations() {
        return recommendations;
    }

    public String getResumeSkills() {
        return resumeSkills;
    }

    public void setResumeSkills(String resumeSkills) {
        this.resumeSkills = resumeSkills;
    }

    public String getJobSkills() {
        return jobSkills;
    }

    public void setJobSkills(String jobSkills) {
        this.jobSkills = jobSkills;
    }

    public String getStrengths() {
        return strengths;
    }

    public void setStrengths(String strengths) {
        this.strengths = strengths;
    }

    public String getProjectHighlights() {
        return projectHighlights;
    }

    public void setProjectHighlights(String projectHighlights) {
        this.projectHighlights = projectHighlights;
    }

    public String getEducationHighlights() {
        return educationHighlights;
    }

    public void setEducationHighlights(String educationHighlights) {
        this.educationHighlights = educationHighlights;
    }

    public String getExperienceHighlights() {
        return experienceHighlights;
    }

    public void setExperienceHighlights(String experienceHighlights) {
        this.experienceHighlights = experienceHighlights;
    }

    public String getScoreExplanation() {
        return scoreExplanation;
    }

    public void setScoreExplanation(String scoreExplanation) {
        this.scoreExplanation = scoreExplanation;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}