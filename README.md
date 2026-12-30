# PlacementOS

**Prepare Smarter. Prove Your Skills. Get Hired.**

An AI-powered career intelligence and placement preparation platform built as a calm, minimal, developer-grade SaaS workspace for college students and fresh graduates.

> **Status:** `Phase 5 Complete — Job Application Tracker`
> Awaiting review and approval before starting **Phase 6**.

---

## Vision

Placement preparation should not feel like juggling a LeetCode spreadsheet, a generic resume checker, a chaotic Trello board, and guesswork. **PlacementOS** unifies preparation, job tracking, resume analysis, mock interviews, and portfolio building into a single system powered by **verifiable, evidence-based career intelligence**.

## Problem Statement

Most students prepare blindly:
- **Vanity metrics:** Solving hundreds of problems without tracking independent recall or mistake patterns.
- **Forgotten concepts:** No adaptive spaced-repetition loop tuned to real solving confidence and lapses.
- **Self-declared skills:** Rating oneself "8/10 in Java" without traceable project, coding, or interview proof.
- **Disconnected workflows:** Job descriptions, resumes, mock interviews, and daily study plans live in separate tools.
- **Unclear readiness:** Students rarely know how close they actually are to a specific role—or what to work on *today*.

PlacementOS closes that loop by turning real preparation evidence into transparent readiness scores, detected weakness patterns, and concrete daily tasks.

---

## Key Features & Differentiators

1. **Evidence-Based Skill Graph** — Links canonical skills (e.g., `Java` → `OOP`, `Collections`, `JDBC`, `Spring Boot`) to real proof: DSA performance, projects, mock interviews, resume evidence, and certifications.
2. **Adaptive Revision Engine** — Modified SM-2 spaced repetition adjusted by solve outcome, independent recall, confidence, time taken, and lapse history.
3. **Role-Specific Career Readiness Engine** — Transparent, explainable scores (0–100) for *Java Backend Developer*, *Frontend Developer*, *Full Stack Developer*, *Software Development Engineer*, and *Data Analyst*.
4. **Gap-to-Action Engine** — Compares job descriptions and role benchmarks against actual skill evidence and converts weaknesses directly into daily learning tasks.
5. **Preparation Pattern Detection** — Automatically surfaces hidden bottlenecks like low independent solving, repeated mistakes, weak CS subjects, inconsistent prep, unproven skills, and revision backlogs.
6. **12 Integrated Modules** — Authentication & Profiles, Career Dashboard, Intelligent DSA Tracker, Adaptive Revision Engine, Job Application Manager (Kanban + Analytics), AI Resume Analyzer (PDFBox + JD Match), Skill Gap Intelligence, AI Mock Interview, Career Readiness Engine, Evidence-Based Skill Graph, Personal Learning Intelligence, and Public Student Portfolio.

---

## Design Identity — Midnight Slate

Inspired by the quiet craft of Linear, Notion, Raycast, and Vercel—no neon colors, no heavy shadows, no loud gradients.

| Token | Dark Theme | Light Theme |
| --- | --- | --- |
| Background | `#17191D` | `#F5F5F0` |
| Sidebar | `#1D2025` | `#EEEFE9` |
| Cards | `#22262C` | `#FFFFFF` |
| Borders | `#30353D` | `#E5E5DF` |
| Primary Accent (Muted Sage) | `#A3B18A` | `#718568` |
| Secondary Accent (Dusty Blue) | `#8297AD` | `#71869A` |
| Main Text | `#E8E7E3` | `#252923` |
| Secondary Text | `#969A9F` | `#777D76` |

- **Typography:** `Geist` (headings), `Inter` (body), `Geist Mono` (metrics & tabular statistics).

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Frontend** | React.js, Vite, Tailwind CSS, React Router, Axios, Recharts, Lucide React |
| **Backend** | Java 21+, Spring Boot, Spring Security, JWT Authentication, Spring Data JPA, Hibernate, Maven |
| **Database** | MySQL 8.0+ (with Flyway versioned migrations) |
| **AI Integration** | Configurable `AiProvider` interface (Google Gemini API default) |
| **Documents & Tooling** | Apache PDFBox, Swagger/OpenAPI, Postman, Git/GitHub, Docker & Docker Compose |

---

## Planned Architecture

PlacementOS follows a **clean layered modular monolith** architecture—avoiding unnecessary microservices while keeping crisp module boundaries.

```text
React + Vite SPA (Midnight Slate)
        │  REST JSON (JWT Access Token + HttpOnly Refresh Cookie)
        ▼
Spring Boot API (Controller → Service / Intelligence Engines → Repository)
        ├── MySQL 8.0 (25 normalized tables, Flyway migrations)
        ├── FileStorageService (Local disk volume / future S3) + Apache PDFBox
        ├── AiProvider (Gemini API / swappable LLM adapter)
        └── Spring Scheduler (Revision backlog, Pattern scan, Weekly readiness)
```

---

## Implemented API Endpoints (Phases 2–5)

Base path: `/api/v1`

| Method | Endpoint | Auth | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/v1/health` | Public | Service health check (`UP`) |
| `POST` | `/api/v1/auth/register` | Public | Register account (BCrypt hash, returns JWT + safe user) |
| `POST` | `/api/v1/auth/login` | Public | Authenticate user (returns JWT + safe user) |
| `GET` | `/api/v1/auth/me` | JWT | Return currently authenticated user |
| `GET` | `/api/v1/problems` | JWT | List user's DSA problems (`difficulty`, `topic`, `status`, `search`) |
| `GET` | `/api/v1/problems/stats` | JWT | Aggregate counts, difficulty distribution, topic progress, recent activity |
| `GET` | `/api/v1/problems/{id}` | JWT | Get a single owned problem (`404` if missing or owned by another user) |
| `POST` | `/api/v1/problems` | JWT | Create a DSA problem owned by the authenticated user |
| `PUT` | `/api/v1/problems/{id}` | JWT | Update an owned problem |
| `DELETE` | `/api/v1/problems/{id}` | JWT | Delete an owned problem (`204 No Content`, cascades revisions) |
| `GET` | `/api/v1/revisions/due` | JWT | Overdue, due-today, and solved problems awaiting first revision (`Asia/Kolkata` default) |
| `GET` | `/api/v1/revisions/upcoming` | JWT | Upcoming scheduled revisions (`?days=1..180`, default `30`) |
| `GET` | `/api/v1/revisions/stats` | JWT | Live due/overdue/upcoming/completed counts, independent rate, avg confidence |
| `GET` | `/api/v1/revisions/history` | JWT | Chronological revision history (`?problemId=` optional) |
| `POST` | `/api/v1/revisions/{problemId}/review` | JWT | Record revision attempt & compute next adaptive interval with explanation |
| `GET` | `/api/v1/jobs` | JWT | List job applications (`search`, `status`, `location`, allowlisted `sortBy`/`sortDir`) |
| `GET` | `/api/v1/jobs/analytics` | JWT | Historical status-based funnel metrics, deadlines, scheduled rounds & monthly trend |
| `GET` | `/api/v1/jobs/{id}` | JWT | Full application detail including ordered interview rounds & immutable timeline |
| `POST` | `/api/v1/jobs` | JWT | Create job application + initial `CREATED` event (preserves non-`SAVED` status) |
| `PUT` | `/api/v1/jobs/{id}` | JWT | Update job application + timeline event (`STATUS_CHANGED` or `DETAILS_UPDATED`) |
| `PATCH` | `/api/v1/jobs/{id}/status` | JWT | Quick status transition + `STATUS_CHANGED` event with optional note |
| `DELETE` | `/api/v1/jobs/{id}` | JWT | Delete application + cascade child rounds & timeline events (`204 No Content`) |
| `POST` | `/api/v1/jobs/{id}/rounds` | JWT | Add interview/selection round (`409` on duplicate round number) |
| `PUT` | `/api/v1/jobs/{id}/rounds/{roundId}` | JWT | Update interview/selection round + `ROUND_UPDATED` timeline event |
| `DELETE` | `/api/v1/jobs/{id}/rounds/{roundId}` | JWT | Remove interview/selection round + `ROUND_DELETED` timeline event |

## Job Application Tracker (Phase 5)

- **Core Features:** Full CRUD (company, role, description, validated `http://`/`https://` URL, location, deadline, status, applied date, notes), quick status transitions (`SAVED`, `APPLIED`, `OA`, `INTERVIEW`, `OFFER`, `REJECTED`), debounced search, status/location filters, and allowlisted sorting.
- **Interview Round Management:** Ordered rounds per application with type (`OA`, `TECHNICAL`, `SYSTEM_DESIGN`, `MANAGERIAL`, `HR`, `OTHER`), scheduled date/time (UTC stored, displayed in user/configured timezone), outcome (`SCHEDULED`, `PENDING`, `PASSED`, `FAILED`, `CANCELLED`), and notes. Protected by DB unique constraint `uk_job_rounds_app_number` on `(job_application_id, round_number)`.
- **Application Timeline:** Immutable chronological log (`job_application_events`) capturing creation, structured `previous_status → new_status` transitions, detail updates, and round additions/updates/removals.
- **Historical Status-Based Analytics:** Computed over **unique applications** (never inflated by event count) using both current status and immutable event history so moves like `INTERVIEW → REJECTED` retain funnel credit:
  - `everSubmittedCount` = unique apps that ever reached `APPLIED`, `OA`, `INTERVIEW`, `OFFER`, or `REJECTED` (excludes `SAVED`-only).
  - `responseRate` = `(unique apps ever reaching OA, INTERVIEW, or OFFER) / everSubmittedCount × 100`
  - `interviewRate` = `(unique apps ever reaching INTERVIEW) / everSubmittedCount × 100`
  - `offerRate` = `(unique apps ever reaching OFFER) / everSubmittedCount × 100`
  - All rates return `0.0` when `everSubmittedCount == 0` (rounded to 1 decimal place).
- **Timezone & Architecture Decisions:** Modular monolith architecture preserved. All timestamps stored in UTC (`Instant`), while `applied_at`, deadline windows (14 days), upcoming round cutoffs, and monthly trends reuse the configurable `DEFAULT_TIMEZONE` (`Asia/Kolkata` default).

## Database Tables (Currently Implemented)

- `users`: `id`, `full_name`, `email` (unique), `password_hash`, `created_at`, `updated_at`
- `dsa_problems`: `id`, `user_id` (FK → `users.id`), `title`, `problem_url`, `difficulty` (`EASY` / `MEDIUM` / `HARD`), `topic`, `status` (`NOT_STARTED` / `ATTEMPTED` / `SOLVED`), `notes`, `date_solved`, `next_review_at`, `last_reviewed_at`, `current_interval_days`, `revision_count`, `revision_streak`, `created_at`, `updated_at`
  - Indexes: `idx_dsa_problems_user_id`, `idx_dsa_problems_user_status`, `idx_dsa_problems_user_difficulty`, `idx_dsa_problems_user_topic`, `idx_dsa_problems_user_date_solved`, `idx_dsa_problems_user_next_review`
- `dsa_revisions`: `id`, `user_id` (FK → `users.id`), `problem_id` (FK → `dsa_problems.id` `ON DELETE CASCADE`), `recall_result` (`FORGOT` / `DIFFICULT` / `GOOD` / `EASY`), `confidence` (`1–5`), `time_taken_minutes`, `solved_independently`, `notes`, `previous_interval_days`, `new_interval_days`, `explanation`, `reviewed_at`, `next_review_at`, `created_at`
  - Indexes: `idx_dsa_revisions_user_reviewed_at`, `idx_dsa_revisions_user_problem`, `idx_dsa_revisions_problem_reviewed_at`
- `job_applications`: `id`, `user_id` (FK → `users.id`), `company_name`, `job_role`, `job_description`, `job_url`, `location`, `application_deadline`, `status` (`SAVED` / `APPLIED` / `OA` / `INTERVIEW` / `OFFER` / `REJECTED`), `applied_at`, `notes`, `created_at`, `updated_at`
  - Indexes: `idx_job_apps_user_id`, `idx_job_apps_user_status`, `idx_job_apps_user_deadline`, `idx_job_apps_user_updated`
- `job_interview_rounds`: `id`, `user_id` (FK → `users.id`), `job_application_id` (FK → `job_applications.id` `ON DELETE CASCADE`), `round_number`, `round_name`, `round_type`, `scheduled_at`, `outcome`, `notes`, `created_at`, `updated_at`
  - Constraints/Indexes: `UNIQUE uk_job_rounds_app_number (job_application_id, round_number)`, `idx_job_rounds_user_scheduled`, `idx_job_rounds_app_id`
- `job_application_events`: `id`, `user_id` (FK → `users.id`), `job_application_id` (FK → `job_applications.id` `ON DELETE CASCADE`), `event_type`, `previous_status`, `new_status`, `title`, `details`, `occurred_at`
  - Indexes: `idx_job_events_app_occurred`, `idx_job_events_user_occurred`, `idx_job_events_user_new_status`

## Environment Variables & Local Setup

### Backend (`backend/.env.example`)

| Variable | Description |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Active profile (`dev` uses `ddl-auto: update`; base uses `validate`) |
| `SERVER_PORT` | HTTP port (default `8080`) |
| `DB_URL` | MySQL JDBC URL (e.g. `jdbc:mysql://localhost:3306/placementos?...`) |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `JWT_SECRET` | Random secret ≥ 32 bytes / 256 bits (`openssl rand -base64 48`) |
| `JWT_EXPIRATION_MS` | Token lifetime in ms (default `900000` = 15 min) |
| `CORS_ALLOWED_ORIGINS` | Comma-separated origins (default `http://localhost:5173`) |
| `DEFAULT_TIMEZONE` | Default timezone for revision buckets, deadlines, applied dates & rounds (default `Asia/Kolkata`) |

### Frontend (`frontend/.env.example`)

| Variable | Description |
| --- | --- |
| `VITE_API_BASE_URL` | API base URL (default `/api/v1`, proxied to `http://localhost:8080` in Vite dev server) |

### Running Locally

1. **Create database:**
   ```sql
   CREATE DATABASE placementos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. **Start backend:**
   ```bash
   cd backend
   export DB_URL="jdbc:mysql://localhost:3306/placementos?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"
   export DB_USERNAME="your_mysql_username"
   export DB_PASSWORD="your_mysql_password"
   export JWT_SECRET="$(openssl rand -base64 48)"
   mvn spring-boot:run
   ```
3. **Start frontend:**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open `http://localhost:5173`.

> **Auth token storage note (Phase 3):** Because refresh-token cookies are not yet implemented in the backend, the frontend currently stores the short-lived JWT access token in `localStorage` (`placementos_access_token`) so sessions persist across page refreshes, validates it on mount via `GET /api/v1/auth/me`, never logs it, and clears it immediately on logout or `401`. Trade-off: `localStorage` is accessible to JavaScript if an XSS vulnerability exists. Upgrading to in-memory access tokens + `Secure; HttpOnly` refresh-token rotation cookies is planned for the auth hardening step.

---

## Documentation Index

| Document | Purpose |
| --- | --- |
| [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) | Vision, personas, assumptions, functional & non-functional requirements |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | System diagram, backend/frontend folder structures, engine formulas, security & deployment |
| [docs/DATABASE_SCHEMA.md](docs/DATABASE_SCHEMA.md) | ER diagram, 25-table MySQL schema, constraints, indexes, Flyway migration plan |
| [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md) | Complete REST API contract across all 12 modules + public portfolio |
| [docs/DEVELOPMENT_ROADMAP.md](docs/DEVELOPMENT_ROADMAP.md) | Phase 0–12 milestone plan, dependency graph, tests & completion criteria |
| [docs/DEVELOPMENT_LOG.md](docs/DEVELOPMENT_LOG.md) | Chronological engineering decisions and progress log |

---

## Development Status

| Phase | Milestone | Status |
| --- | --- | --- |
| **Phase 0** | Architecture & Documentation | Complete |
| **Phase 1** | Frontend Foundation & Design System | Complete |
| **Phase 2** | Backend Foundation & Authentication | Complete |
| **Phase 3** | Auth Integration, Career Dashboard & DSA Tracker | Complete |
| **Phase 4** | Adaptive Revision System | Complete |
| **Phase 5** | Job Application Tracker | Complete (Awaiting Approval) |
| Phase 6 | Next Phase (Planned) | Planned |
| Phase 7 | AI Resume Analyzer | Planned |
| Phase 8 | Skill Gap Intelligence | Planned |
| Phase 9 | AI Mock Interview | Planned |
| Phase 10 | Career Readiness Engine | Planned |
| Phase 11 | Evidence-Based Skill Graph, Patterns & Portfolio | Planned |
| Phase 12 | Testing, Docker & Deployment | Planned |
