package com.placementos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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
        name = "career_roles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_career_roles_code", columnNames = "code")
        },
        indexes = {
                @Index(name = "idx_career_roles_display_order", columnList = "display_order")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class CareerRole {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "tagline", nullable = false, length = 180)
    private String tagline;

    @Column(name = "description", nullable = false, length = 600)
    private String description;

    @Column(name = "dsa_target_points", nullable = false)
    private int dsaTargetPoints;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CareerRole() {
        // Required by JPA
    }

    public CareerRole(
            String code,
            String name,
            String tagline,
            String description,
            int dsaTargetPoints,
            int displayOrder
    ) {
        this.code = code;
        this.name = name;
        this.tagline = tagline;
        this.description = description;
        this.dsaTargetPoints = dsaTargetPoints;
        this.displayOrder = displayOrder;
    }

    @PrePersist
    @PreUpdate
    private void normalize() {
        if (this.code != null) {
            this.code = this.code.trim().toUpperCase(Locale.ROOT);
        }
        if (this.name != null) {
            this.name = this.name.trim();
        }
        if (this.tagline != null) {
            this.tagline = this.tagline.trim();
        }
        if (this.description != null) {
            this.description = this.description.trim();
        }
        if (this.dsaTargetPoints <= 0) {
            throw new IllegalArgumentException("dsaTargetPoints must be positive");
        }
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTagline() {
        return tagline;
    }

    public void setTagline(String tagline) {
        this.tagline = tagline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getDsaTargetPoints() {
        return dsaTargetPoints;
    }

    public void setDsaTargetPoints(int dsaTargetPoints) {
        this.dsaTargetPoints = dsaTargetPoints;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
