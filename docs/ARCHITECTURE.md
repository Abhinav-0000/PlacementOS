# PlacementOS — System Architecture

**Document Version:** 1.0 (Phase 0 — Architecture & Planning)
**Architecture Style:** Clean Layered Modular Monolith
**Theme Identity:** Midnight Slate (Dark & Light)

---

## 1. High-Level System Architecture

PlacementOS uses a **modular monolith** architecture: a single cohesive Spring Boot backend serving REST JSON APIs, paired with a React + Vite SPA frontend, backed by a single MySQL 8 database, a local/pluggable file storage volume for PDFs, and a configurable external LLM provider (Gemini by default).

Why modular monolith instead of microservices?
- Zero network overhead between tightly coupled intelligence engines (e.g., logging a DSA problem atomically updates `solved_problems`, schedules `next_revision_at`, and appends `skill_evidence`).
- True ACID transactions across modules.
- Dramatically simpler development, debugging, testing, and Docker deployment for a solo developer or small team.
- Clean internal package boundaries let any high-load component (e.g., AI workers) be extracted later *only if* real traffic justifies it.

```mermaid
flowchart TB
    User["Student / Recruiter Browser"] -->|"HTTPS / SPA"| Frontend["React + Vite + Tailwind SPA"]
    Frontend -->|"REST JSON + Bearer JWT + HttpOnly Cookie"| Security["Spring Security Filter Chain"]
    Security --> Controllers["Controller Layer (REST APIs + DTO Validation)"]
    Controllers --> Services["Service Layer (Domain & Intelligence Engines)"]
    Scheduler["Scheduler Layer (Daily Revisions, Weekly Readiness, Pattern Scans)"] --> Services

    subgraph Integrations["External & Infrastructure Adapters"]
        AI["AiProvider Interface (GeminiAiProvider)"]
        PDF["PdfExtractionService (Apache PDFBox)"]
        Storage["FileStorageService (Local Volume / Future S3)"]
    end

    Services --> AI
    Services --> PDF
    Services --> Storage
    Services --> Repos["Repository Layer (Spring Data JPA / Hibernate)"]
    Repos --> DB[("MySQL 8.0+ Database")]
    AI --> Gemini["Gemini API / Configurable LLM"]
    Storage --> Disk[("Encrypted/Isolated File Volume")]
```

---

## 2. Core Intelligence Data Flow

This diagram shows how PlacementOS turns raw student activity into explainable career intelligence — the core differentiator over basic CRUD trackers.

```mermaid
flowchart LR
    DSA["DSA Tracker"] -->|"Outcome & Time"| REV["Adaptive Revision Engine"]
    DSA -->|"Evidence Edge"| SKG["Evidence-Based Skill Graph"]
    REV -->|"Recall Lapses"| PAT["Pattern Detection Engine"]
    JOB["Job Application Manager"] -->|"Job Description"| GAP["Skill Gap Intelligence"]
    RES["AI Resume Analyzer"] -->|"Extracted Skills & Projects"| SKG
    RES -->|"JD Match"| GAP
    INT["AI Mock Interview"] -->|"Topic Scores"| SKG
    INT -->|"Weak Subjects"| PAT
    PRT["Student Portfolio Projects"] -->|"Applied Skills"| SKG
    SKG --> RDY["Career Readiness Engine"]
    DSA --> RDY
    RES --> RDY
    INT --> RDY
    GAP -->|"Gap-to-Action"| LRN["Daily Learning Tasks & Goals"]
    PAT -->|"Actionable Fixes"| LRN
    REV -->|"Due Reviews"| LRN
```

---

## 3. Backend Architecture (Spring Boot + Java 21)

### 3.1 Layered Modular Monolith Folder Structure

```text
backend/
├── pom.xml
├── Dockerfile
└── src/
    ├── main/
    │   ├── java/com/placementos/
    │   │   ├── PlacementOsApplication.java
    │   │   │
    │   │   ├── config/                         # App, CORS, OpenAPI, Async, Storage, AI beans
    │   │   │   ├── CorsConfig.java
    │   │   │   ├── OpenApiConfig.java
    │   │   │   ├── AiProperties.java
    │   │   │   ├── StorageProperties.java
    │   │   │   ├── JpaAuditingConfig.java
    │   │   │   └── SchedulingConfig.java
    │   │   │
    │   │   ├── security/                       # Stateless JWT & access control
    │   │   │   ├── SecurityConfig.java
    │   │   │   ├── JwtService.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   ├── CustomUserDetailsService.java
    │   │   │   ├── UserPrincipal.java
    │   │   │   └── AuthCookieUtil.java
    │   │   │
    │   │   ├── exception/                      # Global error handling & custom exceptions
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   ├── ApiException.java
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   ├── ForbiddenOperationException.java
    │   │   │   ├── DuplicateResourceException.java
    │   │   │   ├── InvalidFileException.java
    │   │   │   └── AiServiceException.java
    │   │   │
    │   │   ├── common/                         # Shared wrappers, pagination, utils
    │   │   │   ├── ApiResponse.java
    │   │   │   ├── ApiErrorResponse.java
    │   │   │   ├── PageResponse.java
    │   │   │   └── RequestIdFilter.java
    │   │   │
    │   │   ├── integration/                    # External adapters (swappable)
    │   │   │   ├── ai/
    │   │   │   │   ├── AiProvider.java
    │   │   │   │   ├── GeminiAiProvider.java
    │   │   │   │   ├── AiPromptTemplates.java
    │   │   │   │   ├── AiResponseParser.java
    │   │   │   │   └── dto/
    │   │   │   ├── pdf/
    │   │   │   │   └── PdfExtractionService.java
    │   │   │   └── storage/
    │   │   │       ├── FileStorageService.java
    │   │   │       └── LocalFileStorageService.java
    │   │   │
    │   │   ├── scheduler/                      # Background maintenance & snapshots
    │   │   │   ├── RevisionBacklogScheduler.java
    │   │   │   ├── WeeklyReadinessScheduler.java
    │   │   │   └── PatternDetectionScheduler.java
    │   │   │
    │   │   ├── controller/                     # HTTP layer only (no business logic)
    │   │   │   ├── AuthController.java
    │   │   │   ├── UserProfileController.java
    │   │   │   ├── DashboardController.java
    │   │   │   ├── ProblemController.java
    │   │   │   ├── RevisionController.java
    │   │   │   ├── JobApplicationController.java
    │   │   │   ├── ResumeController.java
    │   │   │   ├── SkillGapController.java
    │   │   │   ├── InterviewController.java
    │   │   │   ├── ReadinessController.java
    │   │   │   ├── SkillGraphController.java
    │   │   │   ├── LearningController.java
    │   │   │   └── PortfolioController.java
    │   │   │
    │   │   ├── service/                        # Business logic & intelligence engines
    │   │   │   ├── auth/
    │   │   │   │   ├── AuthService.java
    │   │   │   │   └── UserProfileService.java
    │   │   │   ├── dashboard/
    │   │   │   │   └── DashboardService.java
    │   │   │   ├── dsa/
    │   │   │   │   ├── ProblemCatalogService.java
    │   │   │   │   └── SolvedProblemService.java
    │   │   │   ├── revision/
    │   │   │   │   ├── RevisionSchedulerService.java   # Pure SM-2 variant math
    │   │   │   │   └── RevisionService.java
    │   │   │   ├── job/
    │   │   │   │   ├── JobApplicationService.java
    │   │   │   │   └── JobAnalyticsService.java
    │   │   │   ├── resume/
    │   │   │   │   └── ResumeAnalysisService.java
    │   │   │   ├── gap/
    │   │   │   │   ├── SkillGapService.java
    │   │   │   │   └── GapToActionService.java
    │   │   │   ├── interview/
    │   │   │   │   └── MockInterviewService.java
    │   │   │   ├── readiness/
    │   │   │   │   └── CareerReadinessService.java
    │   │   │   ├── skill/
    │   │   │   │   ├── SkillGraphService.java
    │   │   │   │   └── SkillEvidenceService.java
    │   │   │   ├── learning/
    │   │   │   │   ├── LearningGoalService.java
    │   │   │   │   └── PatternDetectionService.java
    │   │   │   └── portfolio/
    │   │   │       └── PortfolioService.java
    │   │   │
    │   │   ├── repository/                     # Spring Data JPA repositories
    │   │   │   └── ... (one interface per aggregate entity)
    │   │   │
    │   │   ├── entity/                         # JPA entities & domain enums
    │   │   │   ├── enums/
    │   │   │   └── ... (organized by domain)
    │   │   │
    │   │   ├── dto/                            # Request/Response records (never expose entities)
    │   │   │   ├── auth/
    │   │   │   ├── dashboard/
    │   │   │   ├── dsa/
    │   │   │   ├── revision/
    │   │   │   ├── job/
    │   │   │   ├── resume/
    │   │   │   ├── gap/
    │   │   │   ├── interview/
    │   │   │   ├── readiness/
    │   │   │   ├── skill/
    │   │   │   ├── learning/
    │   │   │   └── portfolio/
    │   │   │
    │   │   └── mapper/                         # Explicit entity ↔ DTO mappers
    │   │       └── ... (MapStruct or clean static mapper classes)
    │   │
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       └── db/migration/                   # Flyway versioned SQL migrations
    │           ├── V1__init_auth_profiles_and_skills.sql
    │           ├── V2__init_learning_goals.sql
    │           └── ...
    │
    └── test/
        └── java/com/placementos/
            ├── unit/                           # Pure business logic (SM-2, readiness, patterns)
            └── integration/                    # MockMvc + MySQL container / security tests
```

### 3.2 Request Lifecycle

1. `RequestIdFilter` attaches/propagates `X-Request-Id` into SLF4J MDC for traceable logs.
2. `CorsConfig` validates allowed frontend origins.
3. `JwtAuthenticationFilter` parses `Authorization: Bearer <token>`, validates signature & expiry, and loads `UserPrincipal` into `SecurityContext`.
4. **Controller** validates the request DTO via Jakarta Validation (`@Valid`) and delegates to a **Service** passing `principal.getUserId()`.
5. **Service** enforces ownership checks, coordinates domain logic/transactions (`@Transactional`), calls integration adapters when needed, and maps entities to **Response DTOs**.
6. On exception, `GlobalExceptionHandler` returns a consistent `ApiErrorResponse` with appropriate HTTP status code and field-level validation details (never leaking stack traces in prod).

### 3.3 Core Engine Designs (Explainable & Deterministic)

#### A. Adaptive Revision Engine (Modified SM-2)
When a student solves or reviews a problem, `RevisionSchedulerService` calculates the next interval using:
- **Outcome quality (`q`)**:
  - `INDEPENDENT` = base `4` (upgrades to `5` if `confidence >= 4` and `time_taken <= estimated_minutes`)
  - `HINT_USED` = `3`
  - `EDITORIAL_VIEWED` = `2`
  - `FAILED` = `1`
- **Ease factor (`EF`)** update (bounded `[1.30, 2.80]`, default `2.50`):
  - If `q >= 4`: `EF = min(2.80, EF + 0.10)`
  - If `q == 3`: `EF` unchanged
  - If `q <= 2`: `EF = max(1.30, EF - 0.20)`
- **Interval progression (days)**:
  - `q <= 2` (`FAILED` or `EDITORIAL_VIEWED`): reset `revision_streak = 0`, increment `lapse_count`, set `interval = 1` day.
  - `q == 3` (`HINT_USED`): maintain modest growth (`1` → `2` → `round(prev * 1.2)`).
  - `q >= 4` (`INDEPENDENT`): `1` → `3` → `7` → `round(prev * EF)` (capped at `120` days).
- **Confidence modifier:** If `confidence_rating <= 2` even when independent, multiply resulting interval by `0.7` (minimum `1` day).
- **Weak-spot flag:** `is_weak_spot = (lapse_count >= 2) || (last_two_outcomes != INDEPENDENT)`.
- Every calculation stores a plain-language reason in the API response (e.g., *"Reset to 1 day because editorial was viewed (streak reset, ease factor 2.50 → 2.30)."*).

#### B. Evidence-Based Skill Graph Scoring
Each `user_skills.evidence_score` (`0–100`) aggregates all linked `skill_evidence` edges with **diminishing returns** and **source weights** so one category alone cannot falsely max out a skill:

| Source Type | Max Category Contribution | Typical Raw Quality Input |
| --- | --- | --- |
| `MOCK_INTERVIEW` | `30` pts | AI technical evaluation score (0–100) |
| `DSA_PROBLEM` | `25` pts | Difficulty weight × outcome multiplier (`INDEPENDENT=1.0`, `HINT=0.6`, `EDITORIAL=0.3`, `FAILED=0.1`) |
| `PROJECT` | `25` pts | Featured / verified project linked to skill (diminishing after 2 projects) |
| `ASSESSMENT` | `10` pts | Logged OA / assessment performance |
| `RESUME` | `5` pts | Verified skill mention in uploaded resume |
| `CERTIFICATION` | `5` pts | Portfolio credential tied to skill |

- **Recency decay:** Evidence older than `180` days receives a gradual factor (down to `0.70` floor at 365+ days) to reward active mastery.
- **Confidence levels:**
  - `NONE`: 0 evidence edges
  - `LOW`: 1 edge OR score < 30
  - `MEDIUM`: ≥ 2 edges AND score 30–59
  - `HIGH`: ≥ 3 edges across ≥ 2 distinct source types AND score 60–79
  - `VERIFIED`: ≥ 4 edges across ≥ 3 distinct source types AND score ≥ 80

#### C. Career Readiness Engine (Role-Specific Weights)
Each readiness score (`0–100`) is the weighted sum of 6 normalized pillars (`0–100` each), persisted with full `breakdown_json` and `formula_version = "v1.0"`:

| Target Role | DSA | Core CS | Role Skill Coverage | Projects | Mock Interviews | Resume |
| --- | --- | --- | --- | --- | --- | --- |
| `JAVA_BACKEND` | 25% | 20% | 20% | 15% | 15% | 5% |
| `FRONTEND` | 15% | 10% | 25% | 25% | 15% | 10% |
| `FULL_STACK` | 20% | 15% | 20% | 20% | 15% | 10% |
| `SDE` | 35% | 20% | 15% | 10% | 15% | 5% |
| `DATA_ANALYST` | 10% | 10% | 30% | 25% | 15% | 10% |

*Every pillar sums to 100%. Exact weights are configurable inside `CareerReadinessService` and displayed transparently in the Readiness Explainability drawer.*

#### D. Preparation Pattern Detection Rules
Run on-demand, on key events (e.g., interview completion), and nightly via `PatternDetectionScheduler`:
1. `LOW_INDEPENDENT_SOLVING`: ≥ 10 solved problems AND independent solve ratio < 40%.
2. `REPEATED_MISTAKES`: ≥ 3 problems with `lapse_count >= 2` within the same topic or repeating mistake tags.
3. `WEAK_TECHNICAL_SUBJECT`: ≥ 1 completed mock interview in a topic with average score < 60%.
4. `INCONSISTENT_PREP`: fewer than 3 active days in each of the last 2 weeks despite active goals.
5. `UNPROVEN_SKILL`: `self_declared_level` is `INTERMEDIATE`/`ADVANCED` while `evidence_count == 0` or `evidence_score < 20`.
6. `REVISION_BACKLOG`: ≥ 5 problems overdue for revision (`next_revision_at < NOW()`).

#### E. AI Integration Safety & Resilience
- **Strict Provider Abstraction:** Services depend only on `AiProvider`. Swapping Gemini for OpenAI/Anthropic/Ollama requires only a new adapter class + config value.
- **Prompt Versioning:** Every prompt carries a constant (e.g., `resume-analysis-v1.0`, `interview-eval-v1.0`) stored alongside AI outputs for reproducibility.
- **Structured JSON Validation:** Raw LLM output is stripped of accidental markdown fences, parsed with Jackson into typed records, validated (scores clamped `0–100`, required arrays non-null), and retried once on parse failure.
- **Cost & Abuse Guardrails:** Input text truncated to safe token budgets, per-user daily AI request cap enforced, API keys read strictly from environment variables (`GEMINI_API_KEY`).

---

## 4. Frontend Architecture (React + Vite + Tailwind CSS)

### 4.1 Folder Structure

```text
frontend/
├── index.html
├── package.json
├── vite.config.js
├── tailwind.config.js
├── Dockerfile
├── nginx.conf
└── src/
    ├── main.jsx
    ├── App.jsx
    ├── index.css                               # Tailwind directives + Midnight Slate CSS vars
    │
    ├── routes/
    │   ├── AppRouter.jsx                       # Route definitions & lazy imports
    │   ├── ProtectedRoute.jsx                  # Redirects unauthenticated users to /login
    │   └── GuestRoute.jsx                      # Redirects logged-in users to /dashboard
    │
    ├── context/
    │   ├── AuthContext.jsx                     # User session, access token, login/logout/refresh
    │   ├── ThemeContext.jsx                    # Dark/Light Midnight Slate toggle + persistence
    │   └── ToastContext.jsx                    # Subtle notification toasts
    │
    ├── hooks/
    │   ├── useAuth.js
    │   ├── useTheme.js
    │   ├── useDebounce.js
    │   ├── usePagination.js
    │   └── useAsyncAction.js                   # Standardized loading/error state helper
    │
    ├── api/
    │   ├── axiosClient.js                      # Base URL, Bearer header, silent refresh queue
    │   ├── authApi.js
    │   ├── profileApi.js
    │   ├── dashboardApi.js
    │   ├── dsaApi.js
    │   ├── revisionApi.js
    │   ├── jobsApi.js
    │   ├── resumeApi.js
    │   ├── skillGapApi.js
    │   ├── interviewApi.js
    │   ├── readinessApi.js
    │   ├── skillGraphApi.js
    │   ├── learningApi.js
    │   └── portfolioApi.js
    │
    ├── layouts/
    │   ├── AppLayout.jsx                       # Sidebar + Header + scrollable main canvas
    │   ├── AuthLayout.jsx                      # Minimal centered card for Login / Register
    │   └── PublicPortfolioLayout.jsx           # Clean distraction-free layout for /p/:slug
    │
    ├── components/
    │   ├── ui/                                 # Design system primitives (Midnight Slate)
    │   │   ├── Button.jsx
    │   │   ├── Input.jsx
    │   │   ├── Textarea.jsx
    │   │   ├── Select.jsx
    │   │   ├── Card.jsx
    │   │   ├── Badge.jsx
    │   │   ├── Modal.jsx
    │   │   ├── Drawer.jsx
    │   │   ├── Tabs.jsx
    │   │   ├── Table.jsx
    │   │   ├── Skeleton.jsx
    │   │   ├── EmptyState.jsx
    │   │   ├── ConfirmDialog.jsx
    │   │   ├── ProgressBar.jsx
    │   │   ├── StatCard.jsx
    │   │   ├── ThemeToggle.jsx
    │   │   └── Tooltip.jsx
    │   ├── navigation/
    │   │   ├── Sidebar.jsx
    │   │   ├── Topbar.jsx
    │   │   └── MobileNavDrawer.jsx
    │   ├── charts/                             # Recharts wrappers styled for Dark & Light
    │   │   ├── ActivityBarChart.jsx
    │   │   ├── ReadinessTrendChart.jsx
    │   │   ├── ApplicationFunnelChart.jsx
    │   │   └── TopicBreakdownChart.jsx
    │   └── domain/                             # Module-specific composite widgets
    │       ├── dsa/
    │       ├── revision/
    │       ├── jobs/
    │       ├── resume/
    │       ├── gap/
    │       ├── interview/
    │       ├── readiness/
    │       ├── skillGraph/
    │       ├── learning/
    │       └── portfolio/
    │
    ├── pages/
    │   ├── auth/
    │   │   ├── LoginPage.jsx
    │   │   └── RegisterPage.jsx
    │   ├── dashboard/
    │   │   └── DashboardPage.jsx
    │   ├── dsa/
    │   │   ├── DsaTrackerPage.jsx
    │   │   └── ProblemDetailPage.jsx
    │   ├── revisions/
    │   │   └── RevisionsPage.jsx
    │   ├── jobs/
    │   │   ├── JobBoardPage.jsx                # Kanban + Table toggle
    │   │   ├── JobDetailPage.jsx
    │   │   └── JobAnalyticsPage.jsx
    │   ├── resume/
    │   │   ├── ResumeAnalyzerPage.jsx
    │   │   └── ResumeComparePage.jsx
    │   ├── skill-gap/
    │   │   └── SkillGapPage.jsx
    │   ├── interviews/
    │   │   ├── InterviewSetupPage.jsx
    │   │   ├── InterviewSessionPage.jsx
    │   │   └── InterviewReportPage.jsx
    │   ├── readiness/
    │   │   └── ReadinessPage.jsx
    │   ├── skill-graph/
    │   │   └── SkillGraphPage.jsx
    │   ├── learning/
    │   │   └── LearningIntelligencePage.jsx
    │   ├── portfolio/
    │   │   ├── PortfolioManagerPage.jsx
    │   │   └── PublicPortfolioPage.jsx         # /p/:slug
    │   ├── settings/
    │   │   └── SettingsPage.jsx                # Profile, password, goals, theme, public URL
    │   └── errors/
    │       └── NotFoundPage.jsx
    │
    ├── utils/
    │   ├── formatters.js                       # Dates (UTC → local), scores, durations
    │   ├── constants.js                        # Enum labels, color maps, role titles
    │   └── validators.js
    └── assets/
```

### 4.2 Sidebar Navigation & Route Hierarchy

Grouped calmly into 4 logical sections inspired by Linear/Raycast (no cluttered 15-item flat list):

```text
PlacementOS (Brand mark + collapse toggle)
├── Overview
│   └── Dashboard                    /dashboard
│
├── Preparation
│   ├── DSA Tracker                  /dsa
│   │   └── Problem Detail           /dsa/:solvedProblemId
│   ├── Revisions                    /revisions        (badge: due count)
│   ├── AI Mock Interview            /interviews
│   │   ├── Live Session             /interviews/:id/session
│   │   └── Performance Report       /interviews/:id/report
│   └── Learning Plan                /learning         (tasks, goals, patterns)
│
├── Career & Jobs
│   ├── Job Applications             /jobs             (Kanban / Table)
│   │   ├── Application Detail       /jobs/:id
│   │   └── Analytics                /jobs/analytics
│   ├── Resume Analyzer              /resumes
│   │   └── JD Comparison            /resumes/:id/compare
│   └── Skill Gap                    /skill-gap
│
├── Intelligence & Brand
│   ├── Career Readiness             /readiness
│   ├── Skill Graph                  /skill-graph
│   └── Portfolio                    /portfolio        (preview → /p/:slug)
│
└── Footer Rail
    ├── Theme Toggle (Dark / Light)
    ├── Settings                     /settings
    └── User Menu (Profile / Logout)
```

**Public / Guest Routes:**
- `/login` — Sign in
- `/register` — Create account
- `/p/:slug` — Public read-only Student Portfolio (no auth required)

### 4.3 Authentication State & Token Refresh Flow
- **Access Token (15 min)** kept strictly **in memory** inside `AuthContext` (never persisted to `localStorage` or `sessionStorage`).
- **Refresh Token (7 days)** stored in a **`Secure; HttpOnly; SameSite=Lax`** cookie set by backend (`SameSite=Lax` + `Secure` configurable via `placementos.auth.cookie-secure=true` default, overridable to `false` only for plain HTTP `localhost` dev). Every refresh rotates the token and revokes the previous hashed token in `refresh_tokens`; logout and password changes revoke active tokens.
- On app reload, `AuthContext` calls `POST /api/v1/auth/refresh` silently before resolving routes.
- On any `401 Unauthorized` response, `axiosClient` queues concurrent failed requests, refreshes once, retries queued requests, or cleanly logs out to `/login` if refresh fails.

### 4.3.1 Local PDF Storage & Cleanup Strategy (MVP)
- Store PDFs behind `FileStorageService` on a dedicated volume outside the web root with UUID-based storage keys.
- Validate extension, MIME type, `%PDF-` magic bytes, and size (≤ 5 MB) before persistence; verify authenticated `user_id` ownership on every read, download, analysis, and delete.
- **Cleanup strategy:**
  1. Immediate best-effort deletion of the physical file when a resume is deleted (`DELETE /api/v1/resumes/{id}`), inside a post-commit hook so DB rollback never orphans a deleted file.
  2. Scheduled orphan sweep (`@Scheduled` weekly job) removing any files on disk missing from `resumes.storage_key` (and logging orphaned DB records).
  3. Account deletion removes all associated files before/after cascade deletion of `resumes`.

### 4.4 Theme Management (Midnight Slate)
CSS custom properties in `src/index.css` toggle via `data-theme="dark"` / `data-theme="light"` (or Tailwind `class` mode `.dark`). Theme preference initializes from:
1. Authenticated user's saved `user_profiles.theme_preference`
2. `localStorage` fallback for guest screens
3. OS `prefers-color-scheme` default

Tailwind maps semantic classes (`bg-canvas`, `bg-sidebar`, `bg-card`, `border-subtle`, `text-primary`, `text-muted`, `accent-sage`, `accent-blue`) directly to these CSS variables so components never hardcode dark/light hex codes.

---

## 5. Security Architecture

| Threat | Defense |
| --- | --- |
| Password compromise | BCrypt (strength 12), minimum password policy, no plaintext logs |
| JWT theft / replay | Short 15-min access token in memory; rotated, hashed (`SHA-256`) refresh tokens in DB revoked on logout/password change |
| IDOR (cross-user access) | Every service query filters by authenticated `user_id`; returns `404` or `403` when resource does not belong to caller |
| SQL Injection | Parameterized queries via Spring Data JPA / JPQL only |
| Malicious PDF uploads | 5 MB cap, extension + MIME + `%PDF-` magic byte check, UUID server filenames, stored outside web root, served with `Content-Disposition: attachment` |
| XSS | React auto-escaping, strict no `dangerouslySetInnerHTML` for AI/user markdown (use safe renderer), CSP header in Nginx |
| CSRF | Stateless Bearer token for API calls; `SameSite=Lax` on refresh cookie + strict CORS origin list |
| AI Prompt Injection | Delimit untrusted resume/JD text clearly inside system prompts; never execute instructions from parsed text; validate JSON schema strictly |
| Secret Leakage | `.env` gitignored; all secrets injected via env vars (`DB_PASSWORD`, `JWT_SECRET`, `GEMINI_API_KEY`) |

---

## 6. Deployment Architecture (Phase 12 Target)

```mermaid
flowchart LR
    Browser["Client Browser"] -->|"Port 80 / 443"| Nginx["frontend container (Nginx + React Static Build)"]
    Nginx -->|"/api/* proxy"| Backend["backend container (Spring Boot / Temurin JRE 21)"]
    Backend -->|"JDBC :3306"| MySQL["mysql container (MySQL 8.0 + named volume)"]
    Backend --> Vol["resumes_data volume"]
    Backend -->|"HTTPS"| LLM["Gemini API"]
```

- Single `docker compose up --build` boots MySQL, runs Flyway migrations automatically on backend startup, waits for `/actuator/health`, and serves the SPA via Nginx.
- All stateful data (`mysql_data`, `resumes_data`) lives in named Docker volumes.
