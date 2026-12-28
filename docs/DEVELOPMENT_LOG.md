# PlacementOS — Development Log

A chronological engineering log tracking decisions, milestones, assumptions, and verification results across all development phases.

---

## [Phase 0] Architecture Planning & Documentation — 2026-12-28

### Status
Completed (Documentation Only) — Awaiting owner approval before starting Phase 1.

### Repository Inspection Findings
- Inspected `/Users/abhinavrai/Documents/PlacementOS`.
- Directory was empty (`total 0`): no existing source files, `README.md`, `LICENSE`, or `.git` repository were present.
- Per project rules, no Git repository was created, no dependencies were installed, and no frontend or backend source code was generated.

### Deliverables Created
- `docs/REQUIREMENTS.md` — Vision, problem statement, personas, explicit architectural assumptions (A-01 to A-12), functional requirements across all 12 modules, NFRs, Midnight Slate color/typography tokens, out-of-scope boundaries, and MVP success criteria.
- `docs/ARCHITECTURE.md` — High-level modular monolith architecture, intelligence data flow diagram, layered Spring Boot package structure, React + Vite folder structure, sidebar navigation hierarchy, explainable engine specs (Modified SM-2, Skill Graph scoring, Career Readiness weights, Pattern Detection rules), AI safety guardrails, security architecture, and Docker deployment diagram.
- `docs/DATABASE_SCHEMA.md` — Normalized MySQL 8.0 schema (25 tables, including all 16 requested core entities plus 9 supporting/junction tables), Mermaid ER diagram, full column/constraint/index specifications, relationship summary, and ordered Flyway migration plan (`V1`–`V10`).
- `docs/API_DOCUMENTATION.md` — Standardized REST envelopes (`ApiResponse`, `PageResponse`, `ApiErrorResponse`), status code conventions, and complete endpoint specifications for all 12 modules + public portfolio route.
- `docs/DEVELOPMENT_ROADMAP.md` — Visual milestone dependency graph and detailed Phase 0–12 delivery plan covering features, dependencies, deliverables, testing requirements, completion criteria, and risk checkpoints.
- `docs/DEVELOPMENT_LOG.md` — This log.
- `README.md` — Updated project overview, vision, problem statement, key features, stack, planned architecture, Midnight Slate design identity, and current development status.

### Key Architectural Decisions Recorded
1. **Modular Monolith over Microservices:** Preserves transactional integrity across DSA → Revision → Skill Evidence → Readiness while keeping dev/ops lean.
2. **Database Schema Strategy:** 25 normalized InnoDB tables (`BIGINT UNSIGNED AUTO_INCREMENT` PKs, UTC `DATETIME(3)` timestamps, `portfolio_slug` for public URLs, `JSON` strictly for semi-structured AI payloads/breakdowns, no binary PDF blobs in MySQL).
3. **Authentication Strategy:** Short-lived JWT access token held in memory (15 min) + revocable SHA-256-hashed refresh token in `HttpOnly; SameSite=Lax` cookie (`refresh_tokens` table).
4. **Migration Ordering Fix:** Placed `user_skills` and `skill_evidence` into `V1__init_auth_profiles_and_skills.sql` so Phases 4, 7, 8, and 9 can cleanly reference/write skill evidence without forward Flyway migration dependencies.
5. **Deterministic, Explainable Scoring:** Career Readiness, Skill Graph confidence, Adaptive Revision intervals, and Pattern Detection rely on transparent math/rules; LLMs handle qualitative extraction, evaluation, and coaching only.
6. **AI Provider Abstraction:** `AiProvider` interface with `GeminiAiProvider` default adapter, strict JSON parsing/validation, prompt versioning, timeouts, and per-user rate limiting.

### Next Action
- Await owner review and approval of Phase 0 documentation (and confirm assumptions A-01 to A-12, plus optional `git init` preference) before beginning **Phase 1: Frontend Foundation & Design System**.

---

## [Phase 0 Approval & Clarifications] — 2026-12-28

Owner approved A-01 to A-12 and moving into **Phase 1: Frontend Foundation & Design System** with five explicit clarifications:
1. Keep `AiProvider` configurable (Gemini default, easily swappable later).
2. Enforce refresh-token rotation + revocation; access tokens strictly in memory, refresh tokens in `Secure; HttpOnly` cookies.
3. Local PDF storage for MVP with validation, strict ownership checks, post-commit delete cleanup, and scheduled orphan file sweep.
4. Maintain accessible (WCAG AA) contrast for semantic colors across both dark and light themes.
5. Keep readiness scores and skill confidence calculations deterministic and explainable.

**Git instruction:** Do NOT run `git init`, commit, or push.

---

## [Phase 1] Frontend Foundation & Design System — 2026-12-28

### Status
Completed — Ready for visual review and approval before Phase 2.

### Deliverables Created (`frontend/`)
- React 18 + Vite 6 + Tailwind CSS 3.4 + React Router 6 + Axios + Recharts + Lucide React + ESLint 9.
- **Midnight Slate Theme Tokens** (`src/index.css`, `tailwind.config.js`): CSS RGB variables for dark & light modes, `Geist` / `Inter` / `Geist Mono` (`tabular-nums`) typography, focus rings, custom scrollbars, `prefers-reduced-motion`, and initial-paint flash prevention in `index.html`.
- **WCAG AA Verified Contrast:** All readable text and primary button tokens verified at ≥ 4.5:1 across dark (`#22262C`/`#17191D`) and light (`#FFFFFF`/`#F5F5F0`) surfaces (light-mode primary solid button fill `#566B4F` with `#FFFFFF` ink = 5.83:1; semantic text: Success `#4E6B47`, Warning `#8A6529`, Error `#9E4747`).
- **Contexts & API Stub:** `ThemeContext`, `ToastContext`, `AuthContext` (strictly in-memory access token ref; zero `localStorage` token storage), `src/context/contexts.js`, `src/hooks/index.js`, and `src/api/axiosClient.js` (`withCredentials: true`, queued 401 refresh interceptor ready for Phase 2).
- **17 Reusable UI Primitives** (`src/components/ui/`): `Button`, `Input`, `Textarea`, `Select`, `Card`/`CardHeader`, `Badge`, `Modal`, `Drawer`, `Tabs`, `Table`, `Skeleton`, `EmptyState`, `ConfirmDialog`, `ProgressBar`, `StatCard`, `ThemeToggle`, `Tooltip`.
- **Shell & Routing:** `AppLayout` (collapsible `Sidebar`, `Topbar`, `MobileNavDrawer`), `AuthLayout`, `PublicPortfolioLayout`, `ProtectedRoute`/`GuestRoute` stubs, calm placeholder routes for all 12 modules, `NotFoundPage`, and `/design-system` interactive showcase (including Midnight Slate `SampleActivityChart` with Recharts).

### Verification
- `npm run lint`: Passed with 0 errors, 0 warnings.
- `npm run build`: Passed cleanly (`vite build` in 1.68s).
- Contrast math checked via Node WCAG luminance script.

### Notes / Technical Debt to Address Later
- `npm audit` reported 2 vulnerabilities (1 moderate, 1 high) in transitive dev/chart dependencies (`recharts@2.15.4` deprecation notice). Consider upgrading to `recharts@3` when adding live Dashboard charts in Phase 3.
- Vite warned that the main bundle exceeds 500 kB due to Recharts eager import — route-level `React.lazy()` code splitting can be introduced as modules grow in Phases 3+.

### Next Action
- Await owner review and approval to begin **Phase 2: Authentication & User Profiles** (Spring Boot backend + MySQL + Flyway `V1` + JWT/HttpOnly refresh token rotation).
