# PlacementOS — Development Roadmap

**Document Version:** 1.0 (Phase 0 — Architecture & Planning)
**Delivery Strategy:** Vertical, milestone-by-milestone modules inside a modular monolith.
**Rule:** Do not advance to Phase `N+1` until Phase `N` meets its completion criteria and passes verification.

---

## Milestone Dependency Graph

```mermaid
flowchart TD
    P0["Phase 0: Architecture & Docs"] --> P1["Phase 1: Frontend Foundation & Design System"]
    P0 --> P2["Phase 2: Auth & User Profiles"]
    P1 --> P2
    P2 --> P3["Phase 3: Career Dashboard (Shell & Live Aggregations)"]
    P2 --> P4["Phase 4: Intelligent DSA Tracker"]
    P4 --> P5["Phase 5: Adaptive Revision Engine"]
    P2 --> P6["Phase 6: Job Application Manager"]
    P2 --> P7["Phase 7: AI Resume Analyzer"]
    P6 --> P7
    P6 --> P8["Phase 8: Skill Gap Intelligence"]
    P7 --> P8
    P2 --> P9["Phase 9: AI Mock Interview"]
    P7 --> P9
    P4 --> P10["Phase 10: Career Readiness Engine"]
    P5 --> P10
    P7 --> P10
    P8 --> P10
    P9 --> P10
    P4 --> P11["Phase 11: Evidence-Based Skill Graph & Portfolio"]
    P8 --> P11
    P9 --> P11
    P10 --> P11
    P3 --> P12["Phase 12: Testing, Docker & Deployment"]
    P11 --> P12
```

*(Note: Career Dashboard shell begins in Phase 3 and progressively hydrates real widgets as Phases 4–11 ship.)*

---

## Phase-by-Phase Plan

### Phase 0: Architecture & Documentation *(Current Phase)*
- **Goal:** Establish complete product, architectural, database, API, and UI blueprints before writing application code.
- **Features:** Requirements, system architecture, ER diagram & schema, REST API contract, roadmap, dev log, updated root README.
- **Dependencies:** None.
- **Deliverables:**
  - `docs/REQUIREMENTS.md`
  - `docs/ARCHITECTURE.md`
  - `docs/DATABASE_SCHEMA.md`
  - `docs/API_DOCUMENTATION.md`
  - `docs/DEVELOPMENT_LOG.md`
  - `docs/DEVELOPMENT_ROADMAP.md`
  - `README.md`
- **Testing:** Cross-document consistency review (table names, API endpoints, module dependencies, theme tokens, assumptions).
- **Completion Criteria:** All 7 documents exist, are mutually consistent, and are explicitly approved by the project owner.

---

### Phase 1: Frontend Foundation & Design System
- **Goal:** Build the reusable `MIDNIGHT SLATE` UI foundation so every future module looks cohesive, fast, and minimal.
- **Features:**
  - Vite + React + Tailwind CSS setup with custom CSS variables for Dark & Light modes.
  - Typography setup (`Geist`, `Inter`, `Geist Mono` with tabular numerals).
  - Theme provider with `localStorage` persistence and system preference fallback.
  - App shell: collapsible left sidebar, top breadcrumb/command header, responsive mobile drawer, notification toast system.
  - Reusable primitives: Button, Input, Select, Textarea, Card, Badge, Modal/Dialog, Drawer, Tabs, Data Table, Skeleton, EmptyState, StatCard, ProgressBar, ConfirmDialog, ThemeToggle.
  - React Router skeleton routes (placeholder views for all 12 modules) + Axios client instance stub with interceptors planned.
- **Dependencies:** Phase 0 approval.
- **Deliverables:** Working frontend shell, `/design-system` showcase route (dev only), Tailwind theme tokens, responsive layouts verified on desktop/tablet/mobile.
- **Testing:** Visual contrast check (WCAG AA) for Dark & Light themes, responsive breakpoints check, keyboard navigation & focus ring check, ESLint/build check (`npm run build`).
- **Completion Criteria:** Zero visual regressions across both themes; shell smoothly switches dark/light mode; all reusable primitives documented and production-build clean.

---

### Phase 2: Authentication & User Profiles
- **Goal:** Establish backend foundation (Spring Boot, MySQL, Flyway, OpenAPI, global exception handler) and secure end-to-end authentication.
- **Features:**
  - Spring Boot 3.x + Java 21 + Maven project scaffold, Flyway `V1` migration (`users`, `refresh_tokens`, `user_profiles`, `skills`, `user_skills`, `skill_evidence`).
  - Spring Security stateless filter chain, BCrypt (cost 12), JWT access tokens + HttpOnly refresh token rotation & logout revocation.
  - Registration, Login, Refresh, Logout, Change Password, Profile CRUD (including theme preference, target role, daily/weekly goals, public slug).
  - Frontend AuthContext, Axios refresh-token interceptor, ProtectedRoute & GuestRoute wrappers, Login/Register/Profile Settings pages.
  - Standardized `ApiResponse<T>` / `ApiErrorResponse` + Swagger/OpenAPI UI.
- **Dependencies:** Phase 0, Phase 1.
- **Deliverables:** Running backend + frontend auth flow, Postman collection, Flyway migrations, Swagger UI at `/swagger-ui.html`.
- **Testing:** Unit tests for `JwtService` and `AuthService`; integration tests (`MockMvc` + Testcontainers/H2-MySQL mode) for register, duplicate email, invalid login, protected endpoint 401, refresh rotation, logout revocation, password change invalidating tokens.
- **Completion Criteria:** Full auth lifecycle works end-to-end with zero entities exposed, proper HTTP statuses, and server-side ownership enforcement.

---

### Phase 3: Career Dashboard & Goals Shell
- **Goal:** Deliver the home workspace experience with real `learning_goals` management and widget slots ready to hydrate real data.
- **Features:**
  - Flyway migration for `learning_goals`.
  - Daily tasks & weekly goals CRUD (manual tasks initially; `source_type` field ready for later engines).
  - Dashboard overview API (`GET /api/v1/dashboard/overview`) returning real goal metrics and clean empty-state/zero payloads for modules not yet built (never fake hardcoded production stats).
  - Dashboard UI: greeting header, role selector pill, KPI grid, weekly activity Recharts placeholder/live bar chart, daily goal checklist, upcoming revisions & active patterns panels (with helpful empty-state CTAs).
- **Dependencies:** Phase 2.
- **Deliverables:** Live Dashboard page, Goals/Tasks panel, initial Recharts visualization wrapper components styled to Midnight Slate.
- **Testing:** Service unit tests for dashboard aggregation and goal completion rate; API integration tests for user isolation; frontend component tests for goal toggle & empty states.
- **Completion Criteria:** Dashboard loads in < 300 ms, accurately reflects user goals, and gracefully renders modules awaiting Phases 4–11.

---

### Phase 4: Intelligent DSA Tracker
- **Goal:** Build the core coding problem journal and solving analytics engine.
- **Features:**
  - Flyway migration for `problems`, `problem_skills`, `solved_problems` + curated seed of core DSA skills & starter problems (optional toggleable sample catalog).
  - Full CRUD for custom/catalog problems & user solve records.
  - Approach journal (markdown-friendly text), mistakes tracker, key takeaway, solve outcome, time taken, confidence rating (1–5).
  - Advanced filtering, search, sorting, pagination.
  - DSA analytics endpoint (difficulty split, topic coverage, independent solve ratio, average time, weak-spot count).
  - Hydrate Dashboard DSA KPI & weekly activity chart.
- **Dependencies:** Phase 2 (and Phase 3 dashboard integration).
- **Deliverables:** DSA Tracker list page, Problem Detail/Journal drawer or page, Add/Edit Problem modal, DSA mini-analytics bar.
- **Testing:** Unit tests for topic/difficulty aggregation & solve count increments; integration tests for unique `(user_id, problem_id)` constraint, filter combinations, and cross-user access denial (403/404).
- **Completion Criteria:** Students can log, edit, filter, journal, and analyze coding problems smoothly; Dashboard DSA cards update live.

---

### Phase 5: Adaptive Revision Engine
- **Goal:** Turn solved problems into durable interview recall using adaptive spaced repetition.
- **Features:**
  - Flyway migration for `revision_history`.
  - Pure, testable `RevisionSchedulerService` implementing modified SM-2 formula factoring `solve_outcome`, `confidence_rating`, `recalled_independently`, and `time_taken_minutes` vs. `estimated_minutes`.
  - Automatic initial schedule upon solving a problem in Phase 4.
  - Daily revision queue grouped into **Overdue**, **Due Today**, and **Upcoming (7 days)**.
  - Review completion modal (recall toggle, outcome, time, confidence, notes) showing transparent "Previous Interval → New Interval (Why?)" explanation.
  - Automatic `is_weak_spot` flagging on repeated lapses.
  - Spring `@Scheduled` daily job for backlog summary & consistency housekeeping.
  - Hydrate Dashboard Upcoming Revisions widget.
- **Dependencies:** Phase 4.
- **Deliverables:** Revision Queue page, Revision History timeline per problem, interval calculation engine, scheduler job.
- **Testing:** Extensive unit tests covering all interval-adjustment edge cases (first independent solve, editorial viewed, failed recall resetting streak, max interval cap, min ease factor floor `1.30`, weak-spot threshold); integration test verifying transactional history insert + `solved_problems` update.
- **Completion Criteria:** Revision dates adapt deterministically and explainably; overdue/due queues update instantly upon review.

---

### Phase 6: Job Application Manager
- **Goal:** Replace spreadsheets with a visual job pipeline, round tracker, and funnel analytics.
- **Features:**
  - Flyway migration for `job_applications`, `job_application_rounds`, `job_required_skills`.
  - Kanban board with drag-and-drop status transitions and persisted `kanban_position`, plus sortable Table view toggle.
  - Job detail drawer/page with JD viewer, notes, salary, links, and multi-round assessment/interview schedule.
  - Upcoming assessments & interviews feed.
  - Funnel & conversion analytics (counts by stage, response rate, interview conversion, weekly velocity chart with Recharts).
  - Hydrate Dashboard job application stats.
- **Dependencies:** Phase 2.
- **Deliverables:** Job Board (Kanban + List), Job Detail page, Round management UI, Application Analytics view.
- **Testing:** Unit tests for funnel metric calculations and reorder positioning; integration tests for round CRUD, cascade delete behavior, and status transitions.
- **Completion Criteria:** Students can manage end-to-end job pipelines via Kanban and Table views with accurate live analytics and upcoming round alerts.

---

### Phase 7: AI Resume Analyzer
- **Goal:** Introduce the configurable AI integration layer and Apache PDFBox pipeline to analyze resumes and compare them against job descriptions.
- **Features:**
  - `AiProvider` interface + `GeminiAiProvider` implementation (timeouts, retries, structured JSON parsing & validation, env-configured API key/model).
  - `FileStorageService` interface + local disk implementation (MIME & magic-byte PDF verification, 5 MB limit, UUID storage keys).
  - Apache PDFBox extraction service with graceful handling for encrypted/image-only PDFs.
  - Flyway migration for `resumes`, `resume_analysis`.
  - Upload multiple resumes, set primary, delete resume (cleans file + DB rows).
  - AI general analysis (skills, projects, ATS readiness score, strengths, actionable improvement suggestions).
  - Resume vs. Job Description comparison (linked to a `job_application` or raw JD text) returning match score, matched/missing skills, tailoring advice.
- **Dependencies:** Phase 2, Phase 6 (optional JD linking).
- **Deliverables:** Resume Library page, PDF Upload dropzone, Analysis Report view, JD Match side-by-side comparison view, AI integration layer reused by Phases 8 & 9.
- **Testing:** Unit tests for PDF validation, JSON response parser & fallback handling, and mock `AiProvider`; integration tests using real small sample PDF fixtures, invalid non-PDF rejection, oversized file rejection, and cross-user download/delete blocking.
- **Completion Criteria:** Uploading a valid PDF yields reliable structured text + AI analysis stored with `ai_model_used` & `prompt_version`; JD comparison accurately highlights gaps.

---

### Phase 8: Skill Gap Intelligence
- **Goal:** Connect job requirements and role benchmarks to actual student evidence and produce concrete daily tasks.
- **Features:**
  - Flyway migration for `role_skill_benchmarks` (seeded for all 5 roles: Java Backend, Frontend, Full Stack, SDE, Data Analyst).
  - JD skill extraction endpoint normalizing raw terms/aliases against master `skills` taxonomy (persisted into `job_required_skills`).
  - Gap analyzer comparing `job_required_skills` OR `role_skill_benchmarks` against `user_skills` evidence scores.
  - Categorization: **Strong**, **Developing**, **Weak / Unproven**, **Missing**.
  - AI-assisted prioritized learning roadmap generator.
  - **Gap-to-Action Engine:** one-click conversion of missing/weak skills into tracked `learning_goals` (`source_type = SKILL_GAP`).
- **Dependencies:** Phase 6, Phase 7 (`AiProvider`), Phase 3 (`learning_goals`).
- **Deliverables:** Skill Gap Intelligence page (Role mode & Job Application mode), Gap Matrix UI, Roadmap checklist, "Add to Today's Plan" actions.
- **Testing:** Unit tests for alias normalization, gap categorization thresholds, and duplicate task prevention; integration tests for JD → gap → learning goal workflow.
- **Completion Criteria:** Students can pick any target role or saved job, immediately see evidence-backed gaps, generate a roadmap, and convert items into daily tasks.

---

### Phase 9: AI Mock Interview
- **Goal:** Enable realistic, evaluated technical and resume-based interviews that feed real performance data back into the platform.
- **Features:**
  - Flyway migration for `interviews`, `interview_questions`, `interview_answers`.
  - Session configurator (topic: Java, DSA, DBMS, OS, Computer Networks, Resume-Based, Mixed; difficulty; question count; optional resume/job link).
  - Distraction-free Interview Workspace UI (clean progress stepper, question card, monospace/markdown answer editor, optional timer, instant structured evaluation feedback after each answer).
  - Final Interview Report (overall score, technical accuracy/clarity/depth breakdown, strengths, weaknesses, missed concepts, ideal answer outlines, follow-up study links).
  - Interview history & score trend chart.
  - Hydrate Dashboard interview stats.
- **Dependencies:** Phase 2, Phase 7 (`AiProvider` + optional resume context).
- **Deliverables:** Mock Interview Setup, Live Session Workspace, Evaluation Report page, Interview History list.
- **Testing:** Unit tests with mocked `AiProvider` covering malformed JSON recovery, scoring averages, and session completion state machine (prevent answering abandoned/completed sessions); integration tests for full start → answer → complete lifecycle.
- **Completion Criteria:** Complete multi-question mock interviews evaluate accurately, persist reports, handle AI timeouts cleanly, and expose per-skill scores.

---

### Phase 10: Career Readiness Engine
- **Goal:** Synthesize evidence across every module into transparent, explainable role-specific readiness scores and historical trends.
- **Features:**
  - Flyway migration for `readiness_snapshots`.
  - Deterministic `CareerReadinessService` calculating 0–100 scores across 6 pillars for all 5 roles (`JAVA_BACKEND`, `FRONTEND`, `FULL_STACK`, `SDE`, `DATA_ANALYST`).
  - Transparent breakdown API exposing pillar weights, raw inputs, formula version, top gaps, and prioritized recommended actions.
  - On-demand recalculation + scheduled weekly snapshot job.
  - Readiness trend chart over time (Recharts) and role-comparison view.
  - Hydrate Dashboard primary readiness card & breakdown widget.
- **Dependencies:** Phases 4, 5, 7, 8, 9.
- **Deliverables:** Career Readiness page, Role Comparison matrix, Pillar Explainability drawer, Historical Trend chart.
- **Testing:** Thorough unit tests verifying exact mathematical calculations for all 5 roles, edge cases (brand-new user with zero data = 0.0, partial module data, capping at 100.0); integration test verifying snapshot persistence and trend ordering.
- **Completion Criteria:** Every single readiness number can be traced mathematically by the user to exact evidence records and weights.

---

### Phase 11: Evidence-Based Skill Graph, Pattern Detection & Student Portfolio
- **Goal:** Complete the three signature differentiators that make PlacementOS a true career intelligence OS, plus the public shareable Student Portfolio.
- **Features:**
  - Flyway migration for `detected_patterns`, `projects`, `project_skills`, `portfolio_credentials` (`user_skills` & `skill_evidence` already initialized in `V1` so Phases 4–9 feed evidence continuously).
  - **Evidence-Based Skill Graph:** Backfill & live-event/service hooks adding traceable `skill_evidence` edges from DSA solves, revisions, projects, mock interviews, resumes, and certifications. Recalculate `user_skills.evidence_score` with diminishing returns + recency decay. Interactive visual skill graph (hierarchical tree / force or structured SVG/node graph) showing parent→child skills, confidence badges, evidence-vs-self-declared delta, and evidence drawer.
  - **Preparation Pattern Detection:** Deterministic rule engine detecting all 6 patterns (`LOW_INDEPENDENT_SOLVING`, `REPEATED_MISTAKES`, `WEAK_TECHNICAL_SUBJECT`, `INCONSISTENT_PREP`, `UNPROVEN_SKILL`, `REVISION_BACKLOG`) with acknowledge/resolve/dismiss & "Convert to Task" actions.
  - **Student Portfolio:** Full CRUD for projects (linked to skills), education, certifications, achievements, ordering, featuring, and opt-in public read-only portfolio page at `/p/:slug`.
  - Final full hydration of Career Dashboard.
- **Dependencies:** Phases 4, 5, 7, 8, 9, 10.
- **Deliverables:** Interactive Skill Graph page, Pattern Insights & Learning Analytics page, Portfolio Manager page, Public Portfolio route (`/p/:slug`).
- **Testing:** Unit tests for diminishing-returns score calculation, recency decay, and each of the 6 pattern detection rules (positive & negative cases); integration tests ensuring `/api/v1/public/portfolios/{slug}` never leaks private user fields and returns 404 when private.
- **Completion Criteria:** All 12 modules are integrated end-to-end; every skill node drills down into real proof; public portfolio renders cleanly without authentication.

---

### Phase 12: Testing, Docker & Deployment
- **Goal:** Harden, containerize, document, and prepare PlacementOS for reliable production deployment.
- **Features:**
  - End-to-end verification of full student workflow across Dark & Light themes and mobile/tablet/desktop viewports.
  - Backend multi-stage `Dockerfile` (Maven build → slim Eclipse Temurin JRE 21 runtime, non-root user).
  - Frontend multi-stage `Dockerfile` (Node build → Nginx serving SPA with `/api` reverse proxy & security headers).
  - `docker-compose.yml` orchestrating `mysql`, `backend`, `frontend` with persistent volumes, health checks, and `.env.example`.
  - Security audit (CORS, JWT secrets, headers, rate limiting on auth/AI endpoints, upload validation, dependency vulnerability scan).
  - Performance tuning (verify slow query logs / EXPLAIN on dashboard & skill graph queries, pagination checks).
  - CI pipeline template (GitHub Actions: backend tests + frontend lint/build).
- **Dependencies:** Phases 1–11.
- **Deliverables:** Dockerfiles, `docker-compose.yml`, `.env.example`, Nginx config, final E2E test report, deployment guide, updated `DEVELOPMENT_LOG.md`.
- **Testing:** Fresh `docker compose up --build` from clean volume runs Flyway migrations cleanly, passes Actuator health check, completes full smoke test suite (auth → DSA → revision → job → resume → gap → mock interview → readiness → skill graph → public portfolio).
- **Completion Criteria:** Zero failing tests, zero high/critical security findings, reproducible single-command deployment, complete documentation.

---

## Risk & Mitigation Checkpoints

| Checkpoint | Risk | Mitigation Built Into Roadmap |
| --- | --- | --- |
| Phase 2 | Auth bugs / leaked entities | Enforce DTOs, Spring Security tests, and HttpOnly refresh cookies early |
| Phase 7 | Flaky/hallucinating LLM JSON | Centralize `AiProvider` with strict schema parsing, retries, and mocked unit tests |
| Phase 7 | Unbounded AI API cost | Per-user daily rate limit & payload length caps before calling Gemini |
| Phase 10 | Confusing "black box" scores | Formula version + pillar breakdown JSON exposed transparently in UI |
| Phase 11 | Skill graph visual clutter | Start with clean hierarchical tree/DAG cards + expandable drill-down drawer rather than chaotic physics hairballs |
