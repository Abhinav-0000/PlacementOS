# PlacementOS — Database Schema & ER Diagram

**Document Version:** 1.0 (Phase 0 — Architecture & Planning)
**Database Engine:** MySQL 8.0+ (`InnoDB`, `utf8mb4` / `utf8mb4_unicode_ci`)
**Migration Tool:** Flyway (`src/main/resources/db/migration/V{n}__*.sql`)
**Total Tables:** 25 normalized tables (16 core requested entities + 9 focused supporting/junction tables)

---

## 1. Schema Design Principles

1. **Primary Keys:** `BIGINT UNSIGNED AUTO_INCREMENT` for fast InnoDB clustered indexes and compact foreign keys. Public URLs use `user_profiles.portfolio_slug` so sequential user IDs are never exposed publicly.
2. **Timestamps:** Stored in **UTC** as `DATETIME(3)`. Every mutable table tracks `created_at` and `updated_at`.
3. **Strict Normalization with Practical JSON:** Core relationships, filterable metrics, and foreign keys are strictly normalized relational columns/tables. Semi-structured AI payloads (suggestion arrays, missed concepts, snapshot breakdowns) use MySQL `JSON` columns so the schema stays clean without creating dozens of tiny throwaway tables.
4. **No Binary Blobs in MySQL:** PDFs live behind `FileStorageService`; `resumes` stores metadata, `storage_key`, `sha256_hash`, and `extracted_text`.
5. **Cascade Policy:**
   - User-owned records (`refresh_tokens`, `user_profiles`, `solved_problems`, `resumes`, `job_applications`, `interviews`, `projects`, `learning_goals`, etc.) use `ON DELETE CASCADE` from `users`.
   - Shared catalog links (`problems.created_by_user_id`, `interview_questions.skill_id`, `learning_goals.skill_id`, `resume_analysis.job_application_id`, `interviews.resume_id`) use `ON DELETE SET NULL` to preserve history.
6. **Multi-tenant Safety:** Every user-owned table carries a `user_id` FK (even child tables like `revision_history` and `job_application_rounds` where helpful for fast indexed ownership checks and dashboard queries).

---

## 2. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    users ||--|| user_profiles : "has profile"
    users ||--o{ refresh_tokens : "owns tokens"
    users ||--o{ user_skills : "tracks"
    users ||--o{ skill_evidence : "accumulates"
    users ||--o{ solved_problems : "logs"
    users ||--o{ learning_goals : "plans"
    users ||--o{ resumes : "uploads"
    users ||--o{ job_applications : "tracks"
    users ||--o{ interviews : "takes"
    users ||--o{ projects : "builds"
    users ||--o{ portfolio_credentials : "lists"
    users ||--o{ readiness_snapshots : "snapshots"
    users ||--o{ detected_patterns : "receives"
    users o|--o{ problems : "creates custom"

    skills o|--o{ skills : "parent skill"
    skills ||--o{ user_skills : "measured for"
    skills ||--o{ problem_skills : "tagged on"
    skills ||--o{ project_skills : "used in"
    skills ||--o{ job_required_skills : "required by"
    skills ||--o{ role_skill_benchmarks : "weighted for"
    skills o|--o{ interview_questions : "tests"
    skills o|--o{ learning_goals : "targets"

    user_skills ||--o{ skill_evidence : "supported by"

    problems ||--o{ problem_skills : "has skills"
    problems ||--o{ solved_problems : "attempted as"
    solved_problems ||--o{ revision_history : "revised in"

    job_applications ||--o{ job_application_rounds : "has rounds"
    job_applications ||--o{ job_required_skills : "requires"
    job_applications o|--o{ resume_analysis : "compared in"
    job_applications o|--o{ interviews : "contextualizes"

    resumes ||--o{ resume_analysis : "analyzed into"
    resumes o|--o{ interviews : "basis for"

    interviews ||--o{ interview_questions : "contains"
    interview_questions ||--o| interview_answers : "answered by"

    projects ||--o{ project_skills : "uses skills"
    learning_goals o|--o{ learning_goals : "subtask of"
```

---

## 3. Complete Table Specifications

### Group A: Authentication & User Profiles

#### 1. `users`
Core authentication identity. Kept lean so security checks are fast.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `email` | `VARCHAR(255)` | NOT NULL, UNIQUE (lowercased before save) |
| `password_hash` | `VARCHAR(255)` | NOT NULL (BCrypt cost 12) |
| `role` | `ENUM('ROLE_STUDENT','ROLE_ADMIN')` | NOT NULL, DEFAULT `'ROLE_STUDENT'` |
| `is_active` | `BOOLEAN` | NOT NULL, DEFAULT `TRUE` |
| `email_verified` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `last_login_at` | `DATETIME(3)` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(email)`

#### 2. `refresh_tokens`
Persisted, revocable refresh tokens (supports logout, rotation, and password-change invalidation).

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE (SHA-256 hex of raw token) |
| `expires_at` | `DATETIME(3)` | NOT NULL |
| `revoked_at` | `DATETIME(3)` | NULL (non-null = revoked) |
| `user_agent` | `VARCHAR(255)` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(token_hash)`, `INDEX(user_id, revoked_at, expires_at)`

#### 3. `user_profiles`
1:1 extended student profile, preferences, and public portfolio header.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, UNIQUE, FK → `users(id)` ON DELETE CASCADE |
| `full_name` | `VARCHAR(120)` | NOT NULL |
| `headline` | `VARCHAR(160)` | NULL |
| `bio` | `TEXT` | NULL |
| `college_name` | `VARCHAR(180)` | NULL |
| `degree` | `VARCHAR(100)` | NULL |
| `branch` | `VARCHAR(100)` | NULL |
| `graduation_year` | `SMALLINT UNSIGNED` | NULL |
| `cgpa` | `DECIMAL(4,2)` | NULL, CHECK (`cgpa >= 0 AND cgpa <= 10`) |
| `location` | `VARCHAR(120)` | NULL |
| `github_url` | `VARCHAR(255)` | NULL |
| `linkedin_url` | `VARCHAR(255)` | NULL |
| `website_url` | `VARCHAR(255)` | NULL |
| `portfolio_slug` | `VARCHAR(80)` | NOT NULL, UNIQUE |
| `is_portfolio_public` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `target_role` | `ENUM('JAVA_BACKEND','FRONTEND','FULL_STACK','SDE','DATA_ANALYST')` | NOT NULL, DEFAULT `'SDE'` |
| `theme_preference` | `ENUM('DARK','LIGHT','SYSTEM')` | NOT NULL, DEFAULT `'DARK'` |
| `daily_problem_goal` | `TINYINT UNSIGNED` | NOT NULL, DEFAULT `2` |
| `weekly_hours_goal` | `DECIMAL(4,1)` | NOT NULL, DEFAULT `14.0` |
| `avatar_url` | `VARCHAR(500)` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(user_id)`, `UNIQUE(portfolio_slug)`

---

### Group B: Skills & Evidence-Based Skill Graph

#### 4. `skills`
Master normalized taxonomy supporting hierarchical parent→child DAG/tree nodes (e.g., `Java` → `OOP`, `Collections`, `Spring Boot`).

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `name` | `VARCHAR(100)` | NOT NULL, UNIQUE |
| `slug` | `VARCHAR(100)` | NOT NULL, UNIQUE |
| `category` | `ENUM('DSA','LANGUAGE','FRAMEWORK','CORE_CS','DATABASE','SYSTEM_DESIGN','DEVOPS','FRONTEND','DATA','SOFT_SKILL')` | NOT NULL |
| `parent_skill_id` | `BIGINT UNSIGNED` | NULL, FK → `skills(id)` ON DELETE SET NULL |
| `description` | `VARCHAR(500)` | NULL |
| `is_core_cs` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `created_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(name)`, `UNIQUE(slug)`, `INDEX(category)`, `INDEX(parent_skill_id)`

#### 5. `user_skills`
Aggregated, evidence-backed mastery record for a user & skill pair.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `skill_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `skills(id)` ON DELETE CASCADE |
| `evidence_score` | `DECIMAL(5,2)` | NOT NULL, DEFAULT `0.00`, CHECK (`0 <= evidence_score <= 100`) |
| `confidence_level` | `ENUM('NONE','LOW','MEDIUM','HIGH','VERIFIED')` | NOT NULL, DEFAULT `'NONE'` |
| `self_declared_level` | `ENUM('BEGINNER','INTERMEDIATE','ADVANCED')` | NULL |
| `evidence_count` | `INT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `status` | `ENUM('MISSING','WEAK','DEVELOPING','STRONG')` | NOT NULL, DEFAULT `'MISSING'` |
| `last_evidenced_at` | `DATETIME(3)` | NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(user_id, skill_id)`, `INDEX(user_id, evidence_score)`, `INDEX(user_id, status)`

#### 6. `skill_evidence`
Traceable proof edges powering the **Evidence-Based Skill Graph** drill-down.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_skill_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `user_skills(id)` ON DELETE CASCADE |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `source_type` | `ENUM('DSA_PROBLEM','PROJECT','MOCK_INTERVIEW','RESUME','CERTIFICATION','ASSESSMENT')` | NOT NULL |
| `source_id` | `BIGINT UNSIGNED` | NOT NULL (polymorphic ID of source entity) |
| `weight` | `DECIMAL(5,2)` | NOT NULL, DEFAULT `1.00` |
| `score_contribution` | `DECIMAL(5,2)` | NOT NULL (`0–100` normalized raw quality) |
| `summary` | `VARCHAR(255)` | NOT NULL (human-readable proof line) |
| `recorded_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(user_skill_id, source_type, source_id)` (prevents duplicate evidence for same item; re-evaluation updates row), `INDEX(user_id, source_type)`, `INDEX(recorded_at)`

#### 7. `role_skill_benchmarks`
Configurable benchmark matrix defining which skills matter (and how much) for each target role.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `target_role` | `ENUM('JAVA_BACKEND','FRONTEND','FULL_STACK','SDE','DATA_ANALYST')` | NOT NULL |
| `skill_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `skills(id)` ON DELETE CASCADE |
| `weight` | `DECIMAL(5,2)` | NOT NULL (`> 0`) |
| `min_evidence_score` | `DECIMAL(5,2)` | NOT NULL, DEFAULT `60.00` |
| `is_required` | `BOOLEAN` | NOT NULL, DEFAULT `TRUE` |

Indexes: `UNIQUE(target_role, skill_id)`, `INDEX(target_role)`

---

### Group C: Intelligent DSA Tracker & Adaptive Revision Engine

#### 8. `problems`
Shared catalog + user-created custom coding problems.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `external_key` | `VARCHAR(120)` | NULL, UNIQUE (e.g., `leetcode:two-sum`) |
| `title` | `VARCHAR(200)` | NOT NULL |
| `platform` | `ENUM('LEETCODE','GFG','CODEFORCES','HACKERRANK','INTERVIEWBIT','CUSTOM')` | NOT NULL, DEFAULT `'LEETCODE'` |
| `problem_url` | `VARCHAR(500)` | NULL |
| `difficulty` | `ENUM('EASY','MEDIUM','HARD')` | NOT NULL |
| `primary_topic` | `VARCHAR(80)` | NOT NULL |
| `estimated_minutes` | `SMALLINT UNSIGNED` | NOT NULL, DEFAULT `30` |
| `is_custom` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `created_by_user_id` | `BIGINT UNSIGNED` | NULL, FK → `users(id)` ON DELETE SET NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(external_key)`, `INDEX(difficulty, primary_topic)`, `INDEX(created_by_user_id)`

#### 9. `problem_skills` *(M:N Junction)*
Maps problems to canonical skills (e.g., `Two Sum` → `Arrays`, `Hash Table`).

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `problem_id` | `BIGINT UNSIGNED` | PK, FK → `problems(id)` ON DELETE CASCADE |
| `skill_id` | `BIGINT UNSIGNED` | PK, FK → `skills(id)` ON DELETE CASCADE |

Indexes: `PRIMARY(problem_id, skill_id)`, `INDEX(skill_id)`

#### 10. `solved_problems`
User's personal problem state, approach journal, mistakes, and live adaptive revision schedule.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `problem_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `problems(id)` ON DELETE CASCADE |
| `status` | `ENUM('TODO','ATTEMPTED','SOLVED','MASTERED')` | NOT NULL, DEFAULT `'SOLVED'` |
| `solve_outcome` | `ENUM('INDEPENDENT','HINT_USED','EDITORIAL_VIEWED','FAILED')` | NOT NULL |
| `time_taken_minutes` | `SMALLINT UNSIGNED` | NULL |
| `confidence_rating` | `TINYINT UNSIGNED` | NOT NULL, CHECK (`1 <= confidence_rating <= 5`) |
| `approach_journal` | `TEXT` | NULL |
| `mistakes_made` | `TEXT` | NULL |
| `key_takeaway` | `TEXT` | NULL |
| `solve_count` | `INT UNSIGNED` | NOT NULL, DEFAULT `1` |
| `first_solved_at` | `DATETIME(3)` | NULL |
| `last_solved_at` | `DATETIME(3)` | NULL |
| `next_revision_at` | `DATETIME(3)` | NULL |
| `current_interval_days` | `SMALLINT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `ease_factor` | `DECIMAL(4,2)` | NOT NULL, DEFAULT `2.50` |
| `revision_streak` | `INT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `lapse_count` | `INT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `is_weak_spot` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(user_id, problem_id)`, `INDEX(user_id, next_revision_at)`, `INDEX(user_id, status)`, `INDEX(user_id, is_weak_spot)`, `INDEX(user_id, last_solved_at)`

#### 11. `revision_history`
Immutable audit log of every scheduled revision attempt.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `solved_problem_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `solved_problems(id)` ON DELETE CASCADE |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `scheduled_for` | `DATETIME(3)` | NULL |
| `reviewed_at` | `DATETIME(3)` | NOT NULL |
| `recalled_independently` | `BOOLEAN` | NOT NULL |
| `solve_outcome` | `ENUM('INDEPENDENT','HINT_USED','EDITORIAL_VIEWED','FAILED')` | NOT NULL |
| `time_taken_minutes` | `SMALLINT UNSIGNED` | NULL |
| `confidence_rating` | `TINYINT UNSIGNED` | NOT NULL, CHECK (`1 <= confidence_rating <= 5`) |
| `previous_interval_days` | `SMALLINT UNSIGNED` | NOT NULL |
| `new_interval_days` | `SMALLINT UNSIGNED` | NOT NULL |
| `previous_ease_factor` | `DECIMAL(4,2)` | NOT NULL |
| `new_ease_factor` | `DECIMAL(4,2)` | NOT NULL |
| `notes` | `TEXT` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(solved_problem_id, reviewed_at)`, `INDEX(user_id, reviewed_at)`

---

### Group D: Personal Learning Intelligence

#### 12. `learning_goals`
Unified table for daily tasks, weekly goals, and Skill-Gap roadmap items. Supports self-referencing subtasks.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `skill_id` | `BIGINT UNSIGNED` | NULL, FK → `skills(id)` ON DELETE SET NULL |
| `parent_goal_id` | `BIGINT UNSIGNED` | NULL, FK → `learning_goals(id)` ON DELETE CASCADE |
| `title` | `VARCHAR(200)` | NOT NULL |
| `description` | `TEXT` | NULL |
| `goal_type` | `ENUM('DAILY_TASK','WEEKLY_GOAL','ROADMAP_ITEM')` | NOT NULL |
| `source_type` | `ENUM('MANUAL','SKILL_GAP','REVISION_ENGINE','PATTERN_DETECTOR','READINESS_ENGINE')` | NOT NULL, DEFAULT `'MANUAL'` |
| `priority` | `ENUM('LOW','MEDIUM','HIGH')` | NOT NULL, DEFAULT `'MEDIUM'` |
| `status` | `ENUM('PENDING','IN_PROGRESS','COMPLETED','SKIPPED')` | NOT NULL, DEFAULT `'PENDING'` |
| `target_date` | `DATE` | NULL |
| `target_value` | `INT UNSIGNED` | NULL (e.g., 10 problems) |
| `current_value` | `INT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `completed_at` | `DATETIME(3)` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(user_id, status, target_date)`, `INDEX(user_id, goal_type)`, `INDEX(user_id, skill_id)`

#### 13. `detected_patterns`
Stores actionable findings from the Preparation Pattern Detection Engine.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `pattern_type` | `ENUM('LOW_INDEPENDENT_SOLVING','REPEATED_MISTAKES','WEAK_TECHNICAL_SUBJECT','INCONSISTENT_PREP','UNPROVEN_SKILL','REVISION_BACKLOG')` | NOT NULL |
| `severity` | `ENUM('LOW','MEDIUM','HIGH')` | NOT NULL |
| `title` | `VARCHAR(180)` | NOT NULL |
| `description` | `TEXT` | NOT NULL |
| `evidence_json` | `JSON` | NOT NULL (supporting IDs/metrics) |
| `suggested_action` | `VARCHAR(400)` | NOT NULL |
| `status` | `ENUM('ACTIVE','ACKNOWLEDGED','RESOLVED','DISMISSED')` | NOT NULL, DEFAULT `'ACTIVE'` |
| `detected_at` | `DATETIME(3)` | NOT NULL |
| `resolved_at` | `DATETIME(3)` | NULL |

Indexes: `INDEX(user_id, status, severity)`, `INDEX(user_id, pattern_type)`

---

### Group E: Job Applications & Resume Intelligence

#### 14. `job_applications`
Job pipeline & Kanban board items.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `company_name` | `VARCHAR(150)` | NOT NULL |
| `role_title` | `VARCHAR(150)` | NOT NULL |
| `location` | `VARCHAR(120)` | NULL |
| `work_mode` | `ENUM('ONSITE','HYBRID','REMOTE')` | NOT NULL, DEFAULT `'ONSITE'` |
| `job_url` | `VARCHAR(500)` | NULL |
| `job_description` | `MEDIUMTEXT` | NULL |
| `salary_range` | `VARCHAR(100)` | NULL |
| `status` | `ENUM('WISHLIST','APPLIED','ASSESSMENT','INTERVIEWING','OFFER','REJECTED','WITHDRAWN')` | NOT NULL, DEFAULT `'WISHLIST'` |
| `kanban_position` | `INT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `applied_date` | `DATE` | NULL |
| `next_assessment_at` | `DATETIME(3)` | NULL |
| `next_interview_at` | `DATETIME(3)` | NULL |
| `source_platform` | `VARCHAR(80)` | NULL (e.g., LinkedIn, Campus, Referral) |
| `notes` | `TEXT` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(user_id, status, kanban_position)`, `INDEX(user_id, next_assessment_at)`, `INDEX(user_id, next_interview_at)`, `INDEX(user_id, applied_date)`

#### 15. `job_application_rounds`
Individual assessment and interview rounds per job application.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `job_application_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `job_applications(id)` ON DELETE CASCADE |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `round_number` | `TINYINT UNSIGNED` | NOT NULL |
| `round_name` | `VARCHAR(120)` | NOT NULL |
| `round_type` | `ENUM('ONLINE_ASSESSMENT','TECHNICAL','SYSTEM_DESIGN','MANAGERIAL','HR','OTHER')` | NOT NULL |
| `scheduled_at` | `DATETIME(3)` | NULL |
| `status` | `ENUM('SCHEDULED','PASSED','FAILED','CANCELLED','PENDING_RESULT')` | NOT NULL, DEFAULT `'SCHEDULED'` |
| `feedback` | `TEXT` | NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(job_application_id, round_number)`, `INDEX(user_id, scheduled_at)`

#### 16. `job_required_skills` *(M:N Junction)*
Normalized skills extracted from a job description (or manually tagged).

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `job_application_id` | `BIGINT UNSIGNED` | PK, FK → `job_applications(id)` ON DELETE CASCADE |
| `skill_id` | `BIGINT UNSIGNED` | PK, FK → `skills(id)` ON DELETE CASCADE |
| `importance` | `ENUM('REQUIRED','PREFERRED')` | NOT NULL, DEFAULT `'REQUIRED'` |
| `extracted_source` | `ENUM('AI','MANUAL')` | NOT NULL, DEFAULT `'AI'` |

Indexes: `PRIMARY(job_application_id, skill_id)`, `INDEX(skill_id)`

#### 17. `resumes`
Metadata & Apache PDFBox extracted text for uploaded PDF resumes.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `title` | `VARCHAR(150)` | NOT NULL |
| `original_filename` | `VARCHAR(255)` | NOT NULL |
| `storage_key` | `VARCHAR(255)` | NOT NULL, UNIQUE |
| `mime_type` | `VARCHAR(80)` | NOT NULL (`application/pdf`) |
| `file_size_bytes` | `INT UNSIGNED` | NOT NULL |
| `sha256_hash` | `CHAR(64)` | NOT NULL |
| `extracted_text` | `MEDIUMTEXT` | NOT NULL |
| `is_primary` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `uploaded_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(storage_key)`, `INDEX(user_id, is_primary)`, `INDEX(user_id, uploaded_at)`

#### 18. `resume_analysis`
Structured AI resume reviews & optional JD match reports.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `resume_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `resumes(id)` ON DELETE CASCADE |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `job_application_id` | `BIGINT UNSIGNED` | NULL, FK → `job_applications(id)` ON DELETE SET NULL |
| `job_description_snapshot` | `TEXT` | NULL |
| `ats_score` | `DECIMAL(5,2)` | NULL, CHECK (`0 <= ats_score <= 100`) |
| `jd_match_score` | `DECIMAL(5,2)` | NULL, CHECK (`0 <= jd_match_score <= 100`) |
| `extracted_skills_json` | `JSON` | NOT NULL |
| `extracted_projects_json` | `JSON` | NOT NULL |
| `missing_skills_json` | `JSON` | NULL |
| `suggestions_json` | `JSON` | NOT NULL |
| `strengths_json` | `JSON` | NOT NULL |
| `ai_model_used` | `VARCHAR(80)` | NOT NULL |
| `prompt_version` | `VARCHAR(40)` | NOT NULL |
| `analyzed_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(resume_id, analyzed_at)`, `INDEX(user_id, job_application_id)`

---

### Group F: AI Mock Interviews

#### 19. `interviews`
Mock interview sessions and aggregate evaluation reports.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `resume_id` | `BIGINT UNSIGNED` | NULL, FK → `resumes(id)` ON DELETE SET NULL |
| `job_application_id` | `BIGINT UNSIGNED` | NULL, FK → `job_applications(id)` ON DELETE SET NULL |
| `topic` | `ENUM('JAVA','DSA','DBMS','OS','COMPUTER_NETWORKS','RESUME_BASED','MIXED')` | NOT NULL |
| `difficulty` | `ENUM('BEGINNER','INTERMEDIATE','ADVANCED')` | NOT NULL |
| `status` | `ENUM('IN_PROGRESS','COMPLETED','ABANDONED')` | NOT NULL, DEFAULT `'IN_PROGRESS'` |
| `total_questions` | `TINYINT UNSIGNED` | NOT NULL |
| `answered_questions` | `TINYINT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `overall_score` | `DECIMAL(5,2)` | NULL, CHECK (`0 <= overall_score <= 100`) |
| `summary_feedback` | `TEXT` | NULL |
| `strengths_json` | `JSON` | NULL |
| `weaknesses_json` | `JSON` | NULL |
| `ai_model_used` | `VARCHAR(80)` | NOT NULL |
| `started_at` | `DATETIME(3)` | NOT NULL |
| `completed_at` | `DATETIME(3)` | NULL |

Indexes: `INDEX(user_id, status, started_at)`, `INDEX(user_id, topic)`

#### 20. `interview_questions`
Generated questions tied to an interview session and optional skill node.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `interview_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `interviews(id)` ON DELETE CASCADE |
| `question_order` | `TINYINT UNSIGNED` | NOT NULL |
| `skill_id` | `BIGINT UNSIGNED` | NULL, FK → `skills(id)` ON DELETE SET NULL |
| `question_text` | `TEXT` | NOT NULL |
| `expected_concepts_json` | `JSON` | NOT NULL |
| `difficulty` | `ENUM('BEGINNER','INTERMEDIATE','ADVANCED')` | NOT NULL |
| `created_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(interview_id, question_order)`, `INDEX(skill_id)`

#### 21. `interview_answers`
1:1 student response and structured AI evaluation for each question.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `question_id` | `BIGINT UNSIGNED` | NOT NULL, UNIQUE, FK → `interview_questions(id)` ON DELETE CASCADE |
| `interview_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `interviews(id)` ON DELETE CASCADE |
| `answer_text` | `MEDIUMTEXT` | NOT NULL |
| `score` | `DECIMAL(5,2)` | NOT NULL, CHECK (`0 <= score <= 100`) |
| `technical_accuracy` | `DECIMAL(5,2)` | NOT NULL |
| `clarity_score` | `DECIMAL(5,2)` | NOT NULL |
| `depth_score` | `DECIMAL(5,2)` | NOT NULL |
| `feedback` | `TEXT` | NOT NULL |
| `missed_concepts_json` | `JSON` | NOT NULL |
| `ideal_answer_outline` | `TEXT` | NOT NULL |
| `submitted_at` | `DATETIME(3)` | NOT NULL |

Indexes: `UNIQUE(question_id)`, `INDEX(interview_id)`

---

### Group G: Student Portfolio & Career Readiness

#### 22. `projects`
Student projects displayed in Portfolio and linked as real skill evidence.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `title` | `VARCHAR(150)` | NOT NULL |
| `tagline` | `VARCHAR(220)` | NULL |
| `description` | `TEXT` | NOT NULL |
| `role_played` | `VARCHAR(100)` | NULL |
| `repo_url` | `VARCHAR(500)` | NULL |
| `live_url` | `VARCHAR(500)` | NULL |
| `start_date` | `DATE` | NULL |
| `end_date` | `DATE` | NULL |
| `highlights_json` | `JSON` | NULL |
| `is_featured` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` |
| `display_order` | `SMALLINT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(user_id, is_featured, display_order)`

#### 23. `project_skills` *(M:N Junction)*
Connects portfolio projects to canonical skills.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `project_id` | `BIGINT UNSIGNED` | PK, FK → `projects(id)` ON DELETE CASCADE |
| `skill_id` | `BIGINT UNSIGNED` | PK, FK → `skills(id)` ON DELETE CASCADE |

Indexes: `PRIMARY(project_id, skill_id)`, `INDEX(skill_id)`

#### 24. `portfolio_credentials`
Stores Education entries, Certifications, and Achievements cleanly in one cohesive table without three identical boilerplate tables.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `credential_type` | `ENUM('EDUCATION','CERTIFICATION','ACHIEVEMENT')` | NOT NULL |
| `title` | `VARCHAR(180)` | NOT NULL |
| `issuer_or_institution` | `VARCHAR(180)` | NOT NULL |
| `field_or_score` | `VARCHAR(120)` | NULL (e.g., B.Tech CSE, 8.7 CGPA) |
| `credential_url` | `VARCHAR(500)` | NULL |
| `start_date` | `DATE` | NULL |
| `end_date` | `DATE` | NULL |
| `description` | `TEXT` | NULL |
| `display_order` | `SMALLINT UNSIGNED` | NOT NULL, DEFAULT `0` |
| `created_at` | `DATETIME(3)` | NOT NULL |
| `updated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(user_id, credential_type, display_order)`

#### 25. `readiness_snapshots`
Historical, explainable role-specific career readiness calculations.

| Column | Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | PK, AUTO_INCREMENT |
| `user_id` | `BIGINT UNSIGNED` | NOT NULL, FK → `users(id)` ON DELETE CASCADE |
| `target_role` | `ENUM('JAVA_BACKEND','FRONTEND','FULL_STACK','SDE','DATA_ANALYST')` | NOT NULL |
| `overall_score` | `DECIMAL(5,2)` | NOT NULL, CHECK (`0 <= overall_score <= 100`) |
| `dsa_score` | `DECIMAL(5,2)` | NOT NULL |
| `core_cs_score` | `DECIMAL(5,2)` | NOT NULL |
| `skill_coverage_score` | `DECIMAL(5,2)` | NOT NULL |
| `project_score` | `DECIMAL(5,2)` | NOT NULL |
| `interview_score` | `DECIMAL(5,2)` | NOT NULL |
| `resume_score` | `DECIMAL(5,2)` | NOT NULL |
| `breakdown_json` | `JSON` | NOT NULL (weights, raw inputs, evidence counts) |
| `gaps_json` | `JSON` | NOT NULL |
| `recommended_actions_json` | `JSON` | NOT NULL |
| `formula_version` | `VARCHAR(20)` | NOT NULL, DEFAULT `'v1.0'` |
| `calculated_at` | `DATETIME(3)` | NOT NULL |

Indexes: `INDEX(user_id, target_role, calculated_at)`

---

## 4. Relationship Summary

| Cardinality | Tables | Meaning |
| --- | --- | --- |
| **1 : 1** | `users` ↔ `user_profiles` | Each user has exactly one profile & portfolio header. |
| **1 : 1** | `interview_questions` ↔ `interview_answers` | Each interview question accepts one evaluated answer. |
| **1 : N** | `users` → `refresh_tokens`, `solved_problems`, `learning_goals`, `resumes`, `job_applications`, `interviews`, `projects`, `portfolio_credentials`, `readiness_snapshots`, `detected_patterns` | Multi-tenant ownership isolated by `user_id`. |
| **1 : N** | `skills` → `skills` (self-ref) | Hierarchical skill taxonomy (`Java` → `Spring Boot`). |
| **1 : N** | `learning_goals` → `learning_goals` (self-ref) | Weekly goals or roadmaps broken into daily subtasks. |
| **1 : N** | `solved_problems` → `revision_history` | Complete immutable log of revisions per solved problem. |
| **1 : N** | `user_skills` → `skill_evidence` | Each skill rating links back to concrete proof edges. |
| **1 : N** | `job_applications` → `job_application_rounds` | Multiple OA/interview rounds per application. |
| **1 : N** | `resumes` → `resume_analysis` | Re-analyze same resume generally or against multiple JDs. |
| **1 : N** | `interviews` → `interview_questions` | Ordered set of questions generated per session. |
| **M : N** | `problems` ↔ `skills` (via `problem_skills`) | One problem tests multiple skills/topics. |
| **M : N** | `projects` ↔ `skills` (via `project_skills`) | One project proves multiple technologies. |
| **M : N** | `job_applications` ↔ `skills` (via `job_required_skills`) | A job requires multiple canonical skills. |
| **M : N** | `users` ↔ `skills` (via `user_skills`) | Each user tracks evidence scores per skill. |
| **M : N** | `users` ↔ `problems` (via `solved_problems`) | Each user keeps their own journal & revision schedule for a problem. |

---

## 5. Planned Flyway Migration Sequence

| Migration | Scope | Phase |
| --- | --- | --- |
| `V1__init_auth_profiles_and_skills.sql` | `users`, `refresh_tokens`, `user_profiles`, `skills`, `user_skills`, `skill_evidence` | Phase 2 |
| `V2__init_learning_goals.sql` | `learning_goals` | Phase 3 |
| `V3__init_dsa_tracker.sql` | `problems`, `problem_skills`, `solved_problems` + core skill seeds | Phase 4 |
| `V4__init_revision_history.sql` | `revision_history` | Phase 5 |
| `V5__init_job_applications.sql` | `job_applications`, `job_application_rounds`, `job_required_skills` | Phase 6 |
| `V6__init_resumes.sql` | `resumes`, `resume_analysis` | Phase 7 |
| `V7__init_role_benchmarks.sql` | `role_skill_benchmarks` + seed data for 5 roles | Phase 8 |
| `V8__init_mock_interviews.sql` | `interviews`, `interview_questions`, `interview_answers` | Phase 9 |
| `V9__init_readiness_snapshots.sql` | `readiness_snapshots` | Phase 10 |
| `V10__init_patterns_and_portfolio.sql` | `detected_patterns`, `projects`, `project_skills`, `portfolio_credentials` | Phase 11 |
