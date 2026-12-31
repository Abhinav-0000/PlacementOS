package com.placementos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(
        name = "skills",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_skills_slug", columnNames = "slug"),
                @UniqueConstraint(name = "uk_skills_name", columnNames = "name")
        },
        indexes = {
                @Index(name = "idx_skills_category", columnList = "category")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", nullable = false, length = 80)
    private String slug;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private SkillCategory category;

    @Column(name = "description", nullable = false, length = 400)
    private String description;

    @Column(name = "estimated_hours", nullable = false)
    private int estimatedHours;

    @Column(name = "resource_hint", length = 255)
    private String resourceHint;

    @Column(name = "is_core_cs", nullable = false)
    private boolean coreCs;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Skill() {
        // Required by JPA
    }

    public Skill(
            String slug,
            String name,
            SkillCategory category,
            String description,
            int estimatedHours,
            String resourceHint,
            boolean coreCs
    ) {
        this.slug = slug;
        this.name = name;
        this.category = category;
        this.description = description;
        this.estimatedHours = estimatedHours;
        this.resourceHint = resourceHint;
        this.coreCs = coreCs;
    }

    @PrePersist
    @PreUpdate
    private void normalize() {
        if (this.slug != null) {
            this.slug = this.slug.trim().toLowerCase(Locale.ROOT);
        }
        if (this.name != null) {
            this.name = this.name.trim();
        }
        if (this.description != null) {
            this.description = this.description.trim();
        }
        if (this.resourceHint != null) {
            String trimmed = this.resourceHint.trim();
            this.resourceHint = trimmed.isEmpty() ? null : trimmed;
        }
        if (this.estimatedHours <= 0) {
            throw new IllegalArgumentException("estimatedHours must be positive");
        }
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SkillCategory getCategory() {
        return category;
    }

    public void setCategory(SkillCategory category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }

    public void setEstimatedHours(int estimatedHours) {
        this.estimatedHours = estimatedHours;
    }

    public String getResourceHint() {
        return resourceHint;
    }

    public void setResourceHint(String resourceHint) {
        this.resourceHint = resourceHint;
    }

    public boolean isCoreCs() {
        return coreCs;
    }

    public void setCoreCs(boolean coreCs) {
        this.coreCs = coreCs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
