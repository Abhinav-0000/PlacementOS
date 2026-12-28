# PlacementOS — Product & System Requirements

**Tagline:** *Prepare Smarter. Prove Your Skills. Get Hired.*
**Document Version:** 1.0 (Phase 0 — Architecture & Planning)
**Architecture Style:** Modular Monolith (React + Spring Boot + MySQL)
**Status:** Draft — Awaiting Approval

---

## 1. Executive Summary & Vision

College students and fresh graduates preparing for technical placements face a fragmented workflow: they solve DSA problems on one platform, track applications in spreadsheets, paste resumes into generic checkers, and prepare for interviews with little visibility into whether their effort actually matches their target role.

**PlacementOS** unifies placement preparation into a single, calm, developer-grade workspace powered by **evidence-based career intelligence**. Instead of relying on self-declared skill ratings or raw problem counts, PlacementOS connects *actual proof* (independent DSA recalls, revision consistency, project work, resume evidence, and mock interview evaluations) to role-specific readiness and concrete daily learning tasks.

---

## 2. Problem Statement

| Pain Point | Impact on Students | PlacementOS Response |
| --- | --- | --- |
| Fragmented tools (LeetCode sheets, Trello boards, Word docs, random AI chats) | Context switching, lost notes, zero unified progress view | One modular workspace covering DSA, revisions, jobs, resumes, interviews, and portfolio |
| Vanity metrics (e.g. "300 problems solved") | High problem count with low independent recall in real interviews | Track solve outcome (`INDEPENDENT`, `HINT_USED`, `EDITORIAL_VIEWED`, `FAILED`), time, confidence, and lapses |
| Static or forgotten revision schedules | Concepts fade weeks before online assessments | Adaptive Revision Engine adjusts intervals from actual recall performance |
| Self-declared skills ("Java: 9/10") | Misleading readiness and wasted prep time | Evidence-Based Skill Graph backed by traceable artifacts |
| Generic "am I ready?" advice | Unclear what to study *today* for a specific role | Role-Specific Career Readiness + Gap-to-Action daily task engine |
| Reactive mistake repetition | Same bugs and weak CS topics recur across interviews | Preparation Pattern Detection surfaces systemic weaknesses |

---

## 3. Target Users & Personas

### Primary Persona — Final-Year / Pre-Final-Year CS Student (MVP Focus)
- Preparing for on-campus and off-campus placements over 3–12 months.
- Targets one primary role (e.g., Java Backend Developer, SDE, Full Stack) and occasionally secondary roles.
- Values speed, clarity, minimal distraction, dark mode, keyboard-friendly flows, and honest feedback.

### Secondary Persona — Fresh Graduate / Early-Career Job Seeker
- Actively applying to 20–100+ roles with multiple concurrent OAs and interviews.
- Needs tight coordination between job descriptions, resume tailoring, skill gap closure, and mock interviews.

### Future Persona (Post-MVP, Out of Scope for Phase 1–12)
- College Training & Placement Cells (T&P), mentors, and recruiters (reserved via `ROLE_ADMIN` in auth design, not built in MVP).

---

## 4. Architectural Assumptions & Decisions

The following assumptions are made explicitly for Phase 0 planning and should be confirmed before Phase 1 begins:

| ID | Assumption | Rationale |
| --- | --- | --- |
| A-01 | **Modular Monolith** deployed as a single Spring Boot API + static React SPA | Reduces operational complexity, simplifies local dev and transactions, and preserves clear module boundaries for future extraction if needed. |
| A-02 | **Single active role for MVP (`ROLE_STUDENT`)**; `ROLE_ADMIN` reserved in enum | Keeps security and UX focused while avoiding breaking migrations later. |
| A-03 | **AI Provider abstraction (`AiProvider`)** defaulting to Google Gemini API | Allows swapping LLM providers (e.g., OpenAI, Anthropic, local Ollama) via configuration without modifying business services. |
| A-04 | **Server-side PDF parsing via Apache PDFBox** | Reliable extraction for text-based PDFs. Scanned image-only PDFs will gracefully return a validation message (OCR out of scope for MVP). |
| A-05 | **File storage behind `FileStorageService`** (local disk volume in dev/Docker) | Keeps MySQL lean (stores metadata + extracted text, not binary PDF blobs) and enables drop-in S3/R2 migration later. |
| A-06 | **Flyway** for versioned database migrations | Ensures deterministic schema reproduction across local dev, CI, and Docker environments. |
| A-07 | **Manual problem entry & external links** (no LeetCode scraping) | Avoids brittle third-party scraping, rate limits, and Terms of Service violations. |
| A-08 | **Text-based AI mock interviews in MVP** | Ensures high evaluation accuracy, low latency, and zero audio infrastructure cost. Voice/speech-to-text can be layered post-MVP. |
| A-09 | **Deterministic, explainable scoring formulas** for Readiness & Skill Graph | Every score must be auditable and show its exact inputs; LLMs provide qualitative extraction/feedback, never opaque black-box readiness scores. |
| A-10 | **Public portfolio read-only & opt-in** via unique `portfolio_slug` | Protects student privacy while offering a clean shareable URL (`/p/:slug`). |
| A-11 | **Timezone handling:** UTC in database (`DATETIME` / `TIMESTAMP`), converted to user locale on frontend | Eliminates DST and server-timezone bugs for daily streaks and revision due dates. |
| A-12 | **Git repository preservation** | Repository is already initialized and connected to GitHub (owner instruction). Never run `git init`, overwrite repo config, commit, or push automatically. |

---

## 5. Product Modules & Functional Requirements

### Module 1: Authentication & User Management (`AUTH`)
- **FR-1.1:** Users can register with full name, email, password, and optional target role.
- **FR-1.2:** Users can log in with email/password and receive a short-lived JWT access token and a revocable refresh token.
- **FR-1.3:** Users can log out, invalidating the active refresh token server-side.
- **FR-1.4:** Users can refresh an expired access token silently without re-authenticating.
- **FR-1.5:** Users can view and update their profile (academic info, target role, social links, daily/weekly goals, theme preference, public portfolio slug/visibility).
- **FR-1.6:** Users can change their password after verifying the current password (invalidates prior refresh tokens).
- **FR-1.7:** All private routes on frontend and endpoints on backend enforce authentication and user-scoped data isolation.

### Module 2: Career Dashboard (`DASH`)
- **FR-2.1:** Display KPI summary cards: DSA solved & independent recall rate, technical skills evidenced, active job applications, mock interview average score, and primary role readiness %.
- **FR-2.2:** Visualize weekly activity (problems solved, revisions completed, interviews taken, tasks completed) using Recharts.
- **FR-2.3:** Track daily goals and weekly learning goals with quick toggle/progress update.
- **FR-2.4:** Show upcoming and overdue revisions queue with one-click jump to revision review.
- **FR-2.5:** Show active detected patterns (warnings/opportunities) and Gap-to-Action recommendations.
- **FR-2.6:** Support role selector to preview readiness snapshot for the user's primary target role.

### Module 3: Intelligent DSA Tracker (`DSA`)
- **FR-3.1:** Users can add problems manually (referencing the shared catalog or creating custom problems) with title, platform, URL, difficulty (`EASY`/`MEDIUM`/`HARD`), primary topic, and linked skills.
- **FR-3.2:** Users can log solving attempts with status (`TODO`/`ATTEMPTED`/`SOLVED`/`MASTERED`), outcome (`INDEPENDENT`/`HINT_USED`/`EDITORIAL_VIEWED`/`FAILED`), solving time (minutes), and confidence rating (1–5).
- **FR-3.3:** Users can maintain a personal approach journal, mistakes made, and key takeaway per problem.
- **FR-3.4:** Users can filter, search, sort, and paginate problems by difficulty, topic, skill, status, confidence, outcome, and weak-spot flag.
- **FR-3.5:** Updating a solved problem automatically updates associated skill evidence edges in the Skill Graph and schedules/updates its revision state.

### Module 4: Adaptive Revision Engine (`REV`)
- **FR-4.1:** Automatically compute `next_revision_at` when a problem is first solved or subsequently reviewed.
- **FR-4.2:** Adapt interval days and ease factor using a modified SM-2 style algorithm weighted by `solve_outcome`, `confidence_rating`, `recalled_independently`, and `time_taken_minutes` vs. expected time.
- **FR-4.3:** Present a focused daily revision queue grouped into **Overdue**, **Due Today**, and **Upcoming (7 days)**.
- **FR-4.4:** Record every revision in an immutable `revision_history` audit trail.
- **FR-4.5:** Flag repeatedly forgotten problems (`lapse_count >= 2` or consecutive non-independent recalls) as `is_weak_spot = true` and surface them in Pattern Detection.
- **FR-4.6:** Daily scheduled job refreshes overdue counters and optionally generates `REVISION_BACKLOG` patterns/tasks.

### Module 5: Job Application Manager (`JOB`)
- **FR-5.1:** Users can create, edit, archive, and delete job applications with company, role title, location, work mode, URL, job description text, salary range, applied date, and notes.
- **FR-5.2:** Manage application status across `WISHLIST`, `APPLIED`, `ASSESSMENT`, `INTERVIEWING`, `OFFER`, `REJECTED`, `WITHDRAWN`.
- **FR-5.3:** Provide both a **Kanban board** (drag-and-drop status transitions with persisted ordering) and a filterable **Table/List view**.
- **FR-5.4:** Track multiple ordered assessment/interview rounds per application (`job_application_rounds`) with date, type, status, and feedback.
- **FR-5.5:** Highlight upcoming assessments and interviews on the dashboard and job detail view.
- **FR-5.6:** Provide funnel & conversion analytics (applications by stage, response rate, interview conversion, weekly submission velocity).
- **FR-5.7:** Trigger JD skill extraction directly from an application's job description into `job_required_skills` for Skill Gap & Resume Comparison.

### Module 6: AI Resume Analyzer (`RES`)
- **FR-6.1:** Users can upload PDF resumes (max 5 MB, validated magic bytes & MIME type, SHA-256 deduplication metadata).
- **FR-6.2:** Server extracts text using Apache PDFBox; returns clear error for encrypted or image-only PDFs.
- **FR-6.3:** Maintain multiple resume versions and designate one primary resume.
- **FR-6.4:** Run AI analysis extracting structured skills, projects, strengths, ATS readiness score, and actionable improvement suggestions (bullet rewrites, quantification prompts, missing sections).
- **FR-6.5:** Compare any uploaded resume against a specific job application's JD (or pasted JD text) to produce a match score, matched skills, missing skills, and tailoring advice.
- **FR-6.6:** Persist analysis snapshots with model identifier and prompt version for auditability; optionally sync verified resume skills into `skill_evidence`.

### Module 7: Skill Gap Intelligence (`GAP`)
- **FR-7.1:** Extract canonical skills from any job description (linked to a `job_application` or ad-hoc pasted text) and normalize aliases to the master `skills` taxonomy.
- **FR-7.2:** Compare required/preferred skills against the user's actual `user_skills` evidence score (not just self-declared tags).
- **FR-7.3:** Categorize each skill as **Strong**, **Developing**, **Weak / Unproven**, or **Missing** for either a specific job OR a target role benchmark.
- **FR-7.4:** Generate prioritized learning roadmaps for missing/weak skills.
- **FR-7.5:** **Gap-to-Action Engine:** Convert selected gaps into concrete daily/weekly `learning_goals` with one click and track completion progress.

### Module 8: AI Mock Interview (`INT`)
- **FR-8.1:** Start a configurable interview session across topics: `JAVA`, `DSA`, `DBMS`, `OS`, `COMPUTER_NETWORKS`, `RESUME_BASED`, `MIXED`.
- **FR-8.2:** Configure difficulty (`BEGINNER`/`INTERMEDIATE`/`ADVANCED`), question count (e.g., 3–10), and optional linked resume or job application.
- **FR-8.3:** Generate contextual questions sequentially or upfront, tagged with target `skill_id` and expected concepts.
- **FR-8.4:** Submit text answers per question and receive structured AI evaluation: overall score, technical accuracy, clarity, depth, qualitative feedback, missed concepts, and an ideal answer outline.
- **FR-8.5:** Generate an end-of-session performance report summarizing strengths, weaknesses, per-topic scores, and recommended follow-up tasks.
- **FR-8.6:** Completed interviews automatically contribute evidence edges to `skill_evidence` for the evaluated skills.

### Module 9: Career Readiness Engine (`RDY`)
- **FR-9.1:** Calculate transparent, explainable readiness scores (0–100) for all 5 target roles:
  1. Java Backend Developer (`JAVA_BACKEND`)
  2. Frontend Developer (`FRONTEND`)
  3. Full Stack Developer (`FULL_STACK`)
  4. Software Development Engineer (`SDE`)
  5. Data Analyst (`DATA_ANALYST`)
- **FR-9.2:** Compute weighted sub-scores across 6 pillars: **DSA Proficiency**, **Core CS**, **Role Skill Coverage**, **Projects**, **Mock Interviews**, and **Resume Quality**.
- **FR-9.3:** Persist historical `readiness_snapshots` so students can visualize readiness trend over time.
- **FR-9.4:** Expose the exact formula breakdown, pillar weights, supporting evidence counts, top gaps, and prioritized recommended actions for every role.

### Module 10: Evidence-Based Skill Graph (`SKL`)
- **FR-10.1:** Maintain a hierarchical skill taxonomy (e.g., `Java` → `OOP`, `Collections`, `Multithreading`, `JDBC`, `Spring Boot`).
- **FR-10.2:** Aggregate concrete evidence edges (`skill_evidence`) from DSA problems, projects, mock interviews, resumes, and certifications.
- **FR-10.3:** Compute each skill's `evidence_score` (0–100) and `confidence_level` (`NONE`, `LOW`, `MEDIUM`, `HIGH`, `VERIFIED`) using diminishing-returns weighted formulas and recency decay.
- **FR-10.4:** Visually contrast **evidenced strength** vs. **self-declared level** to highlight unproven skills.
- **FR-10.5:** Provide interactive drill-down into a skill node showing parent/child relationships and every linked piece of evidence.

### Module 11: Personal Learning Intelligence (`LRN`)
- **FR-11.1:** Manage daily learning tasks, weekly goals, and roadmap items (manual or generated by Gap-to-Action / Revision / Pattern engines).
- **FR-11.2:** Run deterministic **Preparation Pattern Detection** covering:
  - `LOW_INDEPENDENT_SOLVING`: high solve count but < 40% solved independently.
  - `REPEATED_MISTAKES`: recurring problem lapses or repeated mistake keywords/topics.
  - `WEAK_TECHNICAL_SUBJECT`: mock interview avg < 60% in a core CS subject.
  - `INCONSISTENT_PREP`: sharp drop-off or gaps in weekly activity streak.
  - `UNPROVEN_SKILL`: self-declared high skill with zero/low evidence edges.
  - `REVISION_BACKLOG`: overdue revisions exceeding threshold (e.g., >= 5).
- **FR-11.3:** Allow users to acknowledge, resolve, or dismiss detected patterns and convert them into daily tasks.
- **FR-11.4:** Provide learning analytics: consistency heatmap, study velocity, outcome distribution, and topic mastery over time.

### Module 12: Student Portfolio (`PRT`)
- **FR-12.1:** Manage personal portfolio header, bio, education, projects (linked to skills), certifications, achievements, GitHub URL, and LinkedIn URL.
- **FR-12.2:** Support project featuring and custom display ordering.
- **FR-12.3:** Automatically surface top **evidenced** skills alongside projects so recruiters see proof, not just buzzwords.
- **FR-12.4:** Expose a clean, responsive, public read-only portfolio route (`/p/:slug`) when `is_portfolio_public = true` (zero private data such as email/CGPA unless explicitly opted in, no job applications or weak spots exposed).

---

## 6. Non-Functional Requirements (NFRs)

| Category | Requirement |
| --- | --- |
| **Performance** | Standard CRUD & dashboard queries < 300 ms (p95) under normal load. AI calls run with explicit timeouts (30 s), graceful error handling, and loading skeletons. |
| **Security** | BCrypt password hashing (cost 12); short-lived JWT access tokens (15 min); HttpOnly refresh cookies with rotation & DB revocation; strict `user_id` ownership checks on every resource; CORS allowlist; security headers; parameterized JPA queries (no SQL injection); validated PDF uploads (MIME + magic bytes + size limit + safe server-generated storage keys); secrets exclusively via environment variables. |
| **Reliability & Resilience** | Centralized `@RestControllerAdvice` error responses with consistent JSON structure; retry with backoff for transient LLM 429/5xx errors; transactional integrity across evidence updates and revision scheduling. |
| **Maintainability** | Strict DTO separation (entities never leaked); layered package architecture; OpenAPI/Swagger annotations; Flyway versioned migrations; automated unit/integration test strategy per phase. |
| **Accessibility & UX** | WCAG AA contrast in both **Midnight Slate Dark** and **Light** themes; keyboard-accessible navigation, modals, and forms; responsive layouts (desktop sidebar, tablet/mobile drawer); `prefers-reduced-motion` support; Geist / Inter / Geist Mono typography. |
| **Privacy** | Public portfolio exposes only explicitly public fields. Uploaded resumes and AI evaluations are strictly private per user. Users can delete resumes and associated analyses cleanly. |
| **Observability** | Structured logging with request correlation ID (`X-Request-Id`), Spring Boot Actuator `/actuator/health` for Docker health checks, and AI call latency/token logging (never logging secrets or full sensitive resume content). |

---

## 7. Design Identity & Theme Requirements

**Product Theme:** `MIDNIGHT SLATE` — inspired by the calm craft of Linear, Notion, Raycast, and Vercel.

| Token | Dark Mode | Light Mode | Usage |
| --- | --- | --- | --- |
| Background | `#17191D` | `#F5F5F0` | Primary app canvas |
| Sidebar | `#1D2025` | `#EEEFE9` | Persistent navigation rail |
| Card / Surface | `#22262C` | `#FFFFFF` | Cards, panels, modals, table surfaces |
| Border | `#30353D` | `#E5E5DF` | 1px subtle structural borders |
| Primary Accent | `#A3B18A` | `#718568` | Muted Sage — primary CTAs, active indicators, readiness accents |
| Secondary Accent | `#8297AD` | `#71869A` | Dusty Blue — secondary charts, links, informational states |
| Main Text | `#E8E7E3` | `#252923` | Headings and body copy |
| Secondary Text | `#969A9F` | `#777D76` | Labels, metadata, placeholders |
| Success | `#91A98A` | `#4E6B47`* | Solved / strong / offer / upward trend |
| Warning | `#C5A477` | `#8A6529`* | Due soon / hint used / medium gap |
| Error | `#C58E8E` | `#9E4747`* | Overdue / failed / rejected / weak spot |

*\*Light-mode semantic shades tuned to meet WCAG AA contrast (≥ 4.5:1 for text on `#FFFFFF` and `#F5F5F0` surfaces).*

**Typography:**
- Headings: `Geist`
- Body & UI: `Inter`
- Metrics, timers, scores, IDs, tabular numbers: `Geist Mono` (`tabular-nums`)

**Design Guardrails:** No neon colors, no flashy gradients, no heavy drop shadows. Depth comes from surface layering and crisp 1px borders. Transitions stay subtle (150–200 ms ease-out) and purposeful.

---

## 8. Out of Scope (MVP Phases 0–12)

To prevent scope creep and ship a high-quality product, the following are explicitly deferred beyond Phase 12:
- Microservices decomposition or Kafka/message brokers
- Real-time collaborative editing or multi-user chat
- Automated scraping of LeetCode, LinkedIn, or job boards
- Live audio/video AI interviews (STT/TTS)
- College T&P admin dashboards & recruiter portals
- OAuth2 social login (Google/GitHub) — straightforward future addition post-Phase 2
- Payment/billing subscriptions (Stripe)
- Native mobile apps (responsive web app covers mobile usage)

---

## 9. Success Criteria

1. A student can complete the full loop: **Register → Log DSA → Review Revision → Upload Resume → Add Job → Analyze Gap → Convert to Daily Tasks → Take Mock Interview → View Updated Skill Graph & Readiness → Share Portfolio.**
2. Every calculated number (revision date, skill evidence score, readiness score, detected pattern) is transparently explained in the UI.
3. Zero critical security flaws (cross-user data leaks, exposed entities, unvalidated uploads, hardcoded secrets).
4. Entire stack boots reproducibly via `docker compose up` with database migrations and health checks passing.
