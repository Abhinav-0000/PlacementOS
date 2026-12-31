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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Objects;

/**
 * Directed prerequisite edge: {@code prerequisiteSkill} should be learned before {@code skill}.
 */
@Entity
@Table(
        name = "skill_prerequisites",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_skill_prereq_edge",
                        columnNames = {"skill_id", "prerequisite_skill_id"}
                )
        },
        indexes = {
                @Index(name = "idx_skill_prereq_skill", columnList = "skill_id"),
                @Index(name = "idx_skill_prereq_prereq", columnList = "prerequisite_skill_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class SkillPrerequisite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prerequisite_skill_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Skill prerequisiteSkill;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SkillPrerequisite() {
        // Required by JPA
    }

    public SkillPrerequisite(Skill skill, Skill prerequisiteSkill) {
        if (skill == null || prerequisiteSkill == null) {
            throw new IllegalArgumentException("Both skill and prerequisiteSkill are required");
        }
        if (skill == prerequisiteSkill
                || (skill.getSlug() != null && Objects.equals(skill.getSlug(), prerequisiteSkill.getSlug()))) {
            throw new IllegalArgumentException("A skill cannot list itself as a prerequisite");
        }
        this.skill = skill;
        this.prerequisiteSkill = prerequisiteSkill;
    }

    @PrePersist
    private void validate() {
        if (skill.getId() != null && Objects.equals(skill.getId(), prerequisiteSkill.getId())) {
            throw new IllegalArgumentException("A skill cannot list itself as a prerequisite");
        }
    }

    public Long getId() {
        return id;
    }

    public Skill getSkill() {
        return skill;
    }

    public Skill getPrerequisiteSkill() {
        return prerequisiteSkill;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
