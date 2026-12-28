# PlacementOS

**Prepare Smarter. Prove Your Skills. Get Hired.**

An AI-powered career intelligence and placement preparation platform built as a calm, minimal, developer-grade SaaS workspace for college students and fresh graduates.

> **Status:** `Phase 1 Complete — Frontend Foundation & Design System`
> Backend implementation has not started yet. Awaiting review and approval before beginning **Phase 2: Authentication & User Profiles**.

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
| **Phase 1** | Frontend Foundation & Design System | Complete (Awaiting Approval) |
| Phase 2 | Authentication & User Profiles | Planned |
| Phase 3 | Career Dashboard | Planned |
| Phase 4 | Intelligent DSA Tracker | Planned |
| Phase 5 | Adaptive Revision Engine | Planned |
| Phase 6 | Job Application Manager | Planned |
| Phase 7 | AI Resume Analyzer | Planned |
| Phase 8 | Skill Gap Intelligence | Planned |
| Phase 9 | AI Mock Interview | Planned |
| Phase 10 | Career Readiness Engine | Planned |
| Phase 11 | Evidence-Based Skill Graph, Patterns & Portfolio | Planned |
| Phase 12 | Testing, Docker & Deployment | Planned |
