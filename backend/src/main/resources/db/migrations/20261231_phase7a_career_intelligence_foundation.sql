-- PlacementOS Phase 7A — Career Intelligence Engine Foundation (MySQL 8+)
--
-- Creates 8 normalized tables WITHOUT modifying or dropping any Phase 1–6 table or row:
--   1. career_roles
--   2. skills
--   3. skill_prerequisites
--   4. role_skill_requirements
--   5. user_career_profiles
--   6. user_skill_assessments
--   7. user_roadmap_items
--   8. readiness_snapshots
--
-- Compatibility:
--   - Uses signed BIGINT for PKs and FKs to match existing Phase 1–6 users.id column type.
--   - Uses TEXT for JSON payloads to stay consistent with Phase 6 (resume_analyses) and H2 MODE=MySQL.
--   - Uses CREATE TABLE IF NOT EXISTS so repeated execution is safe and preserves existing data.
--   - Reference catalogue rows (roles, skills, prerequisites, requirements) are seeded idempotently
--     at application startup by CareerCatalogSeeder after DAG cycle validation.
--
-- Usage:
--   mysql -u <user> -p <database> < backend/src/main/resources/db/migrations/20261231_phase7a_career_intelligence_foundation.sql

-- 1. Career Roles Catalogue
CREATE TABLE IF NOT EXISTS career_roles (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    code              VARCHAR(40)  NOT NULL,
    name              VARCHAR(100) NOT NULL,
    tagline           VARCHAR(180) NOT NULL,
    description       VARCHAR(600) NOT NULL,
    dsa_target_points INT          NOT NULL,
    display_order     INT          NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_career_roles_code UNIQUE (code),
    CONSTRAINT chk_career_roles_dsa_target CHECK (dsa_target_points > 0),
    INDEX idx_career_roles_display_order (display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Canonical Skill Catalogue
CREATE TABLE IF NOT EXISTS skills (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    slug            VARCHAR(80)  NOT NULL,
    name            VARCHAR(100) NOT NULL,
    category        VARCHAR(30)  NOT NULL,
    description     VARCHAR(400) NOT NULL,
    estimated_hours INT          NOT NULL,
    resource_hint   VARCHAR(255) NULL,
    is_core_cs      BIT(1)       NOT NULL DEFAULT b'0',
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_skills_slug UNIQUE (slug),
    CONSTRAINT uk_skills_name UNIQUE (name),
    CONSTRAINT chk_skills_estimated_hours CHECK (estimated_hours > 0),
    INDEX idx_skills_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Directed Skill Prerequisite DAG Edges
-- Note: A self-loop CHECK (skill_id <> prerequisite_skill_id) is intentionally omitted because
-- MySQL 8.0.16+ rejects CHECK constraints on columns participating in FOREIGN KEY ... ON DELETE
-- CASCADE referential actions (Error 3823). Self-loops are enforced at the application layer in
-- SkillPrerequisite (constructor + @PrePersist) and CareerCatalogDefinitions.validateCatalogue().
CREATE TABLE IF NOT EXISTS skill_prerequisites (
    id                    BIGINT      NOT NULL AUTO_INCREMENT,
    skill_id              BIGINT      NOT NULL,
    prerequisite_skill_id BIGINT      NOT NULL,
    created_at            DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_skill_prereq_edge UNIQUE (skill_id, prerequisite_skill_id),
    CONSTRAINT fk_skill_prereq_skill FOREIGN KEY (skill_id)
        REFERENCES skills (id) ON DELETE CASCADE,
    CONSTRAINT fk_skill_prereq_prereq FOREIGN KEY (prerequisite_skill_id)
        REFERENCES skills (id) ON DELETE CASCADE,
    INDEX idx_skill_prereq_prereq (prerequisite_skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Career-to-Skill Requirement Matrix
CREATE TABLE IF NOT EXISTS role_skill_requirements (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    role_id        BIGINT      NOT NULL,
    skill_id       BIGINT      NOT NULL,
    required_level INT         NOT NULL,
    weight         DOUBLE      NOT NULL,
    priority_tier  VARCHAR(20) NOT NULL,
    is_required    BIT(1)      NOT NULL DEFAULT b'1',
    created_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_role_skill_req_pair UNIQUE (role_id, skill_id),
    CONSTRAINT chk_role_skill_req_level CHECK (required_level BETWEEN 1 AND 4),
    CONSTRAINT chk_role_skill_req_weight CHECK (weight > 0),
    CONSTRAINT fk_role_skill_req_role FOREIGN KEY (role_id)
        REFERENCES career_roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_skill_req_skill FOREIGN KEY (skill_id)
        REFERENCES skills (id) ON DELETE CASCADE,
    INDEX idx_role_skill_req_skill (skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. User Career Profile (1:1 extension keeping Phase 2 users table untouched)
CREATE TABLE IF NOT EXISTS user_career_profiles (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    user_id            BIGINT      NOT NULL,
    target_role_id     BIGINT      NOT NULL,
    weekly_study_hours INT         NOT NULL DEFAULT 10,
    created_at         DATETIME(6) NOT NULL,
    updated_at         DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_career_profiles_user UNIQUE (user_id),
    CONSTRAINT chk_user_career_profiles_hours CHECK (weekly_study_hours BETWEEN 1 AND 80),
    CONSTRAINT fk_user_career_profiles_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_career_profiles_role FOREIGN KEY (target_role_id)
        REFERENCES career_roles (id),
    INDEX idx_user_career_profiles_role (target_role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. User Skill Assessments (self-level + computed cross-module evidence)
CREATE TABLE IF NOT EXISTS user_skill_assessments (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    user_id               BIGINT       NOT NULL,
    skill_id              BIGINT       NOT NULL,
    self_assessed_level   INT          NOT NULL DEFAULT 0,
    evidence_score        DOUBLE       NOT NULL DEFAULT 0,
    evidence_level        INT          NOT NULL DEFAULT 0,
    effective_level       INT          NOT NULL DEFAULT 0,
    confidence            VARCHAR(16)  NOT NULL DEFAULT 'NONE',
    evidence_summary_json TEXT         NULL,
    notes                 VARCHAR(500) NULL,
    assessed_at           DATETIME(6)  NULL,
    created_at            DATETIME(6)  NOT NULL,
    updated_at            DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_skill_assess_pair UNIQUE (user_id, skill_id),
    CONSTRAINT chk_user_skill_assess_self CHECK (self_assessed_level BETWEEN 0 AND 4),
    CONSTRAINT chk_user_skill_assess_ev_lvl CHECK (evidence_level BETWEEN 0 AND 4),
    CONSTRAINT chk_user_skill_assess_eff_lvl CHECK (effective_level BETWEEN 0 AND 4),
    CONSTRAINT chk_user_skill_assess_ev_score CHECK (evidence_score BETWEEN 0 AND 100),
    CONSTRAINT fk_user_skill_assess_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_skill_assess_skill FOREIGN KEY (skill_id)
        REFERENCES skills (id) ON DELETE CASCADE,
    INDEX idx_user_skill_assess_skill (skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Personalized User Roadmap Items
CREATE TABLE IF NOT EXISTS user_roadmap_items (
    id                       BIGINT       NOT NULL AUTO_INCREMENT,
    user_id                  BIGINT       NOT NULL,
    role_id                  BIGINT       NOT NULL,
    skill_id                 BIGINT       NOT NULL,
    step_order               INT          NOT NULL,
    phase_label              VARCHAR(24)  NOT NULL,
    status                   VARCHAR(20)  NOT NULL DEFAULT 'NOT_STARTED',
    target_level             INT          NOT NULL,
    effective_level_snapshot INT          NOT NULL DEFAULT 0,
    gap_score                DOUBLE       NOT NULL DEFAULT 0,
    is_blocked               BIT(1)       NOT NULL DEFAULT b'0',
    blocked_by_json          TEXT         NULL,
    reason                   VARCHAR(500) NULL,
    estimated_hours          INT          NOT NULL,
    completed_at             DATETIME(6)  NULL,
    created_at               DATETIME(6)  NOT NULL,
    updated_at               DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_roadmap_user_role_skill UNIQUE (user_id, role_id, skill_id),
    CONSTRAINT chk_user_roadmap_step_order CHECK (step_order >= 1),
    CONSTRAINT chk_user_roadmap_target_lvl CHECK (target_level BETWEEN 1 AND 4),
    CONSTRAINT chk_user_roadmap_eff_lvl CHECK (effective_level_snapshot BETWEEN 0 AND 4),
    CONSTRAINT chk_user_roadmap_est_hours CHECK (estimated_hours >= 0),
    CONSTRAINT fk_user_roadmap_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roadmap_role FOREIGN KEY (role_id)
        REFERENCES career_roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roadmap_skill FOREIGN KEY (skill_id)
        REFERENCES skills (id) ON DELETE CASCADE,
    INDEX idx_user_roadmap_user_role_order (user_id, role_id, step_order),
    INDEX idx_user_roadmap_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Historical Career Readiness Snapshots
CREATE TABLE IF NOT EXISTS readiness_snapshots (
    id                   BIGINT      NOT NULL AUTO_INCREMENT,
    user_id              BIGINT      NOT NULL,
    role_id              BIGINT      NOT NULL,
    overall_score        DOUBLE      NOT NULL,
    skill_coverage_score DOUBLE      NOT NULL,
    dsa_score            DOUBLE      NOT NULL,
    revision_score       DOUBLE      NOT NULL,
    resume_score         DOUBLE      NOT NULL,
    roadmap_score        DOUBLE      NOT NULL,
    breakdown_json       TEXT        NOT NULL,
    gaps_json            TEXT        NULL,
    formula_version      VARCHAR(20) NOT NULL DEFAULT 'v1.0',
    calculated_at        DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_readiness_overall CHECK (overall_score BETWEEN 0 AND 100),
    CONSTRAINT chk_readiness_skill_cov CHECK (skill_coverage_score BETWEEN 0 AND 100),
    CONSTRAINT chk_readiness_dsa CHECK (dsa_score BETWEEN 0 AND 100),
    CONSTRAINT chk_readiness_revision CHECK (revision_score BETWEEN 0 AND 100),
    CONSTRAINT chk_readiness_resume CHECK (resume_score BETWEEN 0 AND 100),
    CONSTRAINT chk_readiness_roadmap CHECK (roadmap_score BETWEEN 0 AND 100),
    CONSTRAINT fk_readiness_snap_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_readiness_snap_role FOREIGN KEY (role_id)
        REFERENCES career_roles (id) ON DELETE CASCADE,
    INDEX idx_readiness_snap_user_role_calc (user_id, role_id, calculated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
