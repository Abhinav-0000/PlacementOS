# PlacementOS — REST API Documentation

**Document Version:** 1.0 (Phase 0 — Architecture & Planning)
**Base Path:** `/api/v1`
**Content Type:** `application/json` (except PDF uploads: `multipart/form-data`)
**Authentication:** Bearer JWT Access Token (`Authorization: Bearer <token>`) + `HttpOnly` Refresh Token Cookie (`placementos_rt`)
**OpenAPI / Swagger UI (Phase 2+):** `/swagger-ui.html` | `/v3/api-docs`

---

## 1. API Conventions & Standard Envelopes

### Success Envelope (`ApiResponse<T>`)
```json
{
  "success": true,
  "message": "OK",
  "data": {},
  "timestamp": "2026-12-28T07:39:13.000Z"
}
```

### Paginated Data (`PageResponse<T>`)
```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalElements": 124,
  "totalPages": 7,
  "hasNext": true
}
```

### Error Envelope (`ApiErrorResponse`)
```json
{
  "success": false,
  "errorCode": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "fieldErrors": [
    { "field": "email", "message": "must be a valid email address" }
  ],
  "path": "/api/v1/auth/register",
  "requestId": "req-7c3d9b1e",
  "timestamp": "2026-12-28T07:39:13.000Z"
}
```

### Standard HTTP Status Codes
- `200 OK` — Successful read, update, or action
- `201 Created` — Resource created
- `204 No Content` — Resource deleted (or empty logout ack)
- `400 Bad Request` — Validation failure, malformed JSON, invalid PDF
- `401 Unauthorized` — Missing, expired, or invalid JWT / refresh token
- `403 Forbidden` — Authenticated but lacking permission
- `404 Not Found` — Resource absent or belongs to another user
- `409 Conflict` — Duplicate unique resource (email, slug, problem entry)
- `413 Payload Too Large` — Resume PDF exceeds 5 MB
- `429 Too Many Requests` — Rate limit exceeded (auth / AI endpoints)
- `502 Bad Gateway` — Upstream AI provider returned error/invalid JSON
- `503 Service Unavailable` — AI provider timed out or temporarily unavailable

---

## 2. Module 1: Authentication & User Profile (`/auth`, `/profile`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `POST` | `/auth/register` | Public | `{ fullName, email, password, targetRole? }` | `{ accessToken, expiresIn, user: UserSummaryDto }` + sets `placementos_rt` cookie | `201`, `400`, `409`, `429` |
| `POST` | `/auth/login` | Public | `{ email, password }` | `{ accessToken, expiresIn, user: UserSummaryDto }` + sets `placementos_rt` cookie | `200`, `400`, `401`, `429` |
| `POST` | `/auth/refresh` | Cookie | `placementos_rt` cookie | `{ accessToken, expiresIn }` + rotates cookie | `200`, `401` |
| `POST` | `/auth/logout` | Auth / Cookie | — | Revokes refresh token, clears cookie | `204` |
| `GET` | `/auth/me` | JWT | — | `UserSummaryDto` (`id, email, fullName, role, targetRole, themePreference`) | `200`, `401` |
| `PUT` | `/profile` | JWT | `{ fullName, headline, bio, collegeName, degree, branch, graduationYear, cgpa, location, githubUrl, linkedinUrl, websiteUrl, portfolioSlug, isPortfolioPublic, targetRole, themePreference, dailyProblemGoal, weeklyHoursGoal }` | `UserProfileDto` | `200`, `400`, `401`, `409` |
| `GET` | `/profile` | JWT | — | `UserProfileDto` | `200`, `401` |
| `PUT` | `/profile/password` | JWT | `{ currentPassword, newPassword }` | Revokes all active refresh tokens | `200`, `400`, `401` |
| `GET` | `/profile/slug-availability` | JWT | `?slug=...` | `{ slug, available: boolean }` | `200`, `400`, `401` |

---

## 3. Module 2: Career Dashboard (`/dashboard`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/dashboard/overview` | JWT | `?targetRole=` (defaults to profile role) | `{ dsaStats, revisionSummary, skillSummary, jobStats, interviewStats, readinessSummary, dailyGoals, activePatterns }` | `200`, `401` |
| `GET` | `/dashboard/weekly-activity` | JWT | `?weeks=4` | `[{ date, problemsSolved, revisionsDone, interviewsCompleted, tasksCompleted }]` | `200`, `401` |
| `GET` | `/dashboard/upcoming` | JWT | `?days=7` | `{ dueRevisions, upcomingAssessments, upcomingInterviews }` | `200`, `401` |

---

## 4. Module 3: Intelligent DSA Tracker (`/problems`, `/dsa`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/problems/catalog` | JWT | `?search=&difficulty=&topic=&page=&size=` | `PageResponse<ProblemSummaryDto>` | `200`, `401` |
| `POST` | `/problems` | JWT | `{ title, platform, problemUrl, difficulty, primaryTopic, estimatedMinutes, skillIds[] }` | `ProblemSummaryDto` | `201`, `400`, `401` |
| `GET` | `/dsa/solved` | JWT | `?search=&difficulty=&topic=&skillId=&status=&outcome=&weakSpot=&minConfidence=&sort=&page=&size=` | `PageResponse<SolvedProblemDto>` | `200`, `401` |
| `GET` | `/dsa/solved/{id}` | JWT | Path `id` | `SolvedProblemDetailDto` (includes journal, mistakes, skill tags, revision history) | `200`, `401`, `404` |
| `POST` | `/dsa/solved` | JWT | `{ problemId?, newProblem?, status, solveOutcome, timeTakenMinutes, confidenceRating, approachJournal, mistakesMade, keyTakeaway }` | `SolvedProblemDetailDto` (also schedules initial revision & updates `skill_evidence`) | `201`, `400`, `401`, `409` |
| `PUT` | `/dsa/solved/{id}` | JWT | `{ status, solveOutcome, timeTakenMinutes, confidenceRating, approachJournal, mistakesMade, keyTakeaway, skillIds[] }` | `SolvedProblemDetailDto` | `200`, `400`, `401`, `404` |
| `DELETE` | `/dsa/solved/{id}` | JWT | Path `id` | — | `204`, `401`, `404` |
| `GET` | `/dsa/analytics` | JWT | `?rangeDays=30` | `{ totalSolved, independentRatio, byDifficulty, byTopic, byOutcome, avgTimeMinutes, weakSpotCount }` | `200`, `401` |

---

## 5. Module 4: Adaptive Revision Engine (`/revisions`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/revisions/queue` | JWT | `?bucket=ALL\|OVERDUE\|TODAY\|UPCOMING&days=7` | `{ counts: { overdue, today, upcoming, weakSpots }, overdue: [], today: [], upcoming: [] }` | `200`, `401` |
| `POST` | `/revisions/{solvedProblemId}/complete` | JWT | `{ recalledIndependently, solveOutcome, timeTakenMinutes, confidenceRating, notes }` | `{ solvedProblem: SolvedProblemDto, historyEntry: RevisionHistoryDto, explanation: string }` | `200`, `400`, `401`, `404` |
| `GET` | `/revisions/{solvedProblemId}/history` | JWT | Path `solvedProblemId` | `RevisionHistoryDto[]` | `200`, `401`, `404` |
| `POST` | `/revisions/{solvedProblemId}/reschedule` | JWT | `{ nextRevisionAt, reason? }` | `SolvedProblemDto` | `200`, `400`, `401`, `404` |
| `GET` | `/revisions/weak-spots` | JWT | `?page=&size=` | `PageResponse<SolvedProblemDto>` | `200`, `401` |

---

## 6. Module 5: Job Application Manager (`/jobs`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/jobs` | JWT | `?status=&search=&workMode=&sort=&page=&size=` | `PageResponse<JobApplicationSummaryDto>` | `200`, `401` |
| `GET` | `/jobs/board` | JWT | `?search=` | `{ WISHLIST: [], APPLIED: [], ASSESSMENT: [], INTERVIEWING: [], OFFER: [], REJECTED: [], WITHDRAWN: [] }` | `200`, `401` |
| `GET` | `/jobs/{id}` | JWT | Path `id` | `JobApplicationDetailDto` (includes rounds & required skills) | `200`, `401`, `404` |
| `POST` | `/jobs` | JWT | `{ companyName, roleTitle, location, workMode, jobUrl, jobDescription, salaryRange, status, appliedDate, sourcePlatform, notes }` | `JobApplicationDetailDto` | `201`, `400`, `401` |
| `PUT` | `/jobs/{id}` | JWT | Same as create | `JobApplicationDetailDto` | `200`, `400`, `401`, `404` |
| `PATCH` | `/jobs/{id}/move` | JWT | `{ targetStatus, kanbanPosition }` | `JobApplicationSummaryDto` | `200`, `400`, `401`, `404` |
| `DELETE` | `/jobs/{id}` | JWT | Path `id` | — | `204`, `401`, `404` |
| `POST` | `/jobs/{id}/rounds` | JWT | `{ roundNumber, roundName, roundType, scheduledAt, status, feedback }` | `JobRoundDto` | `201`, `400`, `401`, `404`, `409` |
| `PUT` | `/jobs/{id}/rounds/{roundId}` | JWT | Same as create | `JobRoundDto` | `200`, `400`, `401`, `404` |
| `DELETE` | `/jobs/{id}/rounds/{roundId}` | JWT | Path IDs | — | `204`, `401`, `404` |
| `GET` | `/jobs/analytics` | JWT | `?rangeDays=90` | `{ total, byStatus, responseRate, interviewRate, offerRate, weeklyVelocity: [] }` | `200`, `401` |

---

## 7. Module 6: AI Resume Analyzer (`/resumes`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/resumes` | JWT | — | `ResumeSummaryDto[]` | `200`, `401` |
| `POST` | `/resumes/upload` | JWT | `multipart/form-data`: `file` (PDF ≤ 5 MB), `title`, `setPrimary?` | `ResumeSummaryDto` (includes extraction status) | `201`, `400`, `401`, `413` |
| `GET` | `/resumes/{id}` | JWT | Path `id` | `ResumeDetailDto` (metadata, extracted text preview, latest analyses) | `200`, `401`, `404` |
| `PATCH` | `/resumes/{id}/primary` | JWT | — | `ResumeSummaryDto` | `200`, `401`, `404` |
| `GET` | `/resumes/{id}/download` | JWT | Path `id` | Binary `application/pdf` (`Content-Disposition: attachment`) | `200`, `401`, `404` |
| `DELETE` | `/resumes/{id}` | JWT | Path `id` | — (removes DB rows + stored file) | `204`, `401`, `404` |
| `POST` | `/resumes/{id}/analyze` | JWT | `{ syncSkillsToGraph?: boolean }` | `ResumeAnalysisDto` | `200`, `401`, `404`, `429`, `502`, `503` |
| `POST` | `/resumes/{id}/compare-jd` | JWT | `{ jobApplicationId?, jobDescriptionText? }` (one required) | `ResumeAnalysisDto` (includes `jdMatchScore`, `missingSkills`, tailoring tips) | `200`, `400`, `401`, `404`, `429`, `502`, `503` |
| `GET` | `/resumes/{id}/analyses` | JWT | Path `id` | `ResumeAnalysisDto[]` | `200`, `401`, `404` |

---

## 8. Module 7: Skill Gap Intelligence (`/skill-gap`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `POST` | `/skill-gap/extract-jd-skills` | JWT | `{ jobApplicationId?, jobDescriptionText? }` | `{ extractedSkills: [{ skillId, name, importance, isNewMatch }], unmatchedTerms: [] }` | `200`, `400`, `401`, `429`, `502` |
| `GET` | `/skill-gap/role/{targetRole}` | JWT | Path `targetRole` (`JAVA_BACKEND` etc.) | `SkillGapReportDto` (`strong[]`, `developing[]`, `weak[]`, `missing[]`, `coveragePct`) | `200`, `400`, `401` |
| `GET` | `/skill-gap/job/{jobApplicationId}` | JWT | Path `jobApplicationId` | `SkillGapReportDto` | `200`, `401`, `404` |
| `POST` | `/skill-gap/roadmap` | JWT | `{ targetRole?, jobApplicationId?, missingSkillIds[], timeframeWeeks }` | `{ items: [{ skillId, title, description, weekNumber, priority, estimatedHours }] }` | `200`, `400`, `401`, `429`, `502` |
| `POST` | `/skill-gap/actions/convert` | JWT | `{ items: [{ skillId, title, description, goalType, priority, targetDate }] }` | `LearningGoalDto[]` (created via Gap-to-Action Engine) | `201`, `400`, `401` |

---

## 9. Module 8: AI Mock Interview (`/interviews`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/interviews` | JWT | `?topic=&status=&page=&size=` | `PageResponse<InterviewSummaryDto>` | `200`, `401` |
| `POST` | `/interviews/start` | JWT | `{ topic, difficulty, totalQuestions, resumeId?, jobApplicationId? }` | `InterviewSessionDto` (includes generated ordered questions) | `201`, `400`, `401`, `429`, `502`, `503` |
| `GET` | `/interviews/{id}` | JWT | Path `id` | `InterviewDetailDto` (questions + submitted answers & evaluations) | `200`, `401`, `404` |
| `POST` | `/interviews/{id}/questions/{questionId}/answer` | JWT | `{ answerText }` | `InterviewAnswerEvaluationDto` (`score, technicalAccuracy, clarityScore, depthScore, feedback, missedConcepts, idealAnswerOutline`) | `200`, `400`, `401`, `404`, `409`, `429`, `502` |
| `POST` | `/interviews/{id}/complete` | JWT | — | `InterviewReportDto` (triggers `skill_evidence` & pattern check) | `200`, `401`, `404`, `409`, `502` |
| `POST` | `/interviews/{id}/abandon` | JWT | — | `InterviewSummaryDto` | `200`, `401`, `404`, `409` |
| `GET` | `/interviews/{id}/report` | JWT | Path `id` | `InterviewReportDto` | `200`, `401`, `404` |
| `GET` | `/interviews/analytics` | JWT | — | `{ totalCompleted, avgScore, byTopic: [], scoreTrend: [] }` | `200`, `401` |

---

## 10. Module 9: Career Readiness Engine (`/readiness`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/readiness/roles` | JWT | — | `RoleReadinessSummaryDto[]` (all 5 roles side-by-side) | `200`, `401` |
| `GET` | `/readiness/{targetRole}` | JWT | Path `targetRole` | `ReadinessDetailDto` (overall score, 6 pillars, weights, `breakdown`, `gaps`, `recommendedActions`, `formulaVersion`) | `200`, `400`, `401` |
| `POST` | `/readiness/{targetRole}/recalculate` | JWT | Path `targetRole` | `ReadinessDetailDto` (persists new `readiness_snapshots` row) | `201`, `400`, `401` |
| `GET` | `/readiness/{targetRole}/history` | JWT | `?limit=12` | `ReadinessTrendPointDto[]` | `200`, `400`, `401` |

---

## 11. Module 10: Evidence-Based Skill Graph (`/skills`, `/skill-graph`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/skills/taxonomy` | JWT | `?category=&search=` | `SkillNodeDto[]` | `200`, `401` |
| `GET` | `/skill-graph` | JWT | `?category=&includeUnlinked=false` | `{ nodes: SkillGraphNodeDto[], edges: [{ sourceSkillId, targetSkillId, relation }] }` | `200`, `401` |
| `GET` | `/skill-graph/skills/{skillId}` | JWT | Path `skillId` | `UserSkillDetailDto` (parent/children, `evidenceScore`, `confidenceLevel`, `selfDeclaredLevel`, full `evidence[]` list) | `200`, `401`, `404` |
| `PUT` | `/skill-graph/skills/{skillId}/self-level` | JWT | `{ selfDeclaredLevel: 'BEGINNER'\|'INTERMEDIATE'\|'ADVANCED'\|null }` | `UserSkillDetailDto` | `200`, `400`, `401`, `404` |
| `POST` | `/skill-graph/recalculate` | JWT | — | `{ recalculatedSkills, updatedEdges }` | `200`, `401` |

---

## 12. Module 11: Personal Learning Intelligence (`/learning`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/learning/goals` | JWT | `?goalType=&status=&targetDate=&from=&to=` | `LearningGoalDto[]` | `200`, `401` |
| `POST` | `/learning/goals` | JWT | `{ title, description, goalType, priority, skillId?, parentGoalId?, targetDate?, targetValue? }` | `LearningGoalDto` | `201`, `400`, `401` |
| `PUT` | `/learning/goals/{id}` | JWT | Same fields + `currentValue`, `status` | `LearningGoalDto` | `200`, `400`, `401`, `404` |
| `PATCH` | `/learning/goals/{id}/status` | JWT | `{ status, currentValue? }` | `LearningGoalDto` | `200`, `400`, `401`, `404` |
| `DELETE` | `/learning/goals/{id}` | JWT | Path `id` | — | `204`, `401`, `404` |
| `GET` | `/learning/patterns` | JWT | `?status=ACTIVE` | `DetectedPatternDto[]` | `200`, `401` |
| `POST` | `/learning/patterns/scan` | JWT | — | `DetectedPatternDto[]` (re-runs deterministic pattern rules) | `200`, `401` |
| `PATCH` | `/learning/patterns/{id}/status` | JWT | `{ status: 'ACKNOWLEDGED'\|'RESOLVED'\|'DISMISSED' }` | `DetectedPatternDto` | `200`, `400`, `401`, `404` |
| `POST` | `/learning/patterns/{id}/to-task` | JWT | `{ targetDate? }` | `LearningGoalDto` | `201`, `401`, `404` |
| `GET` | `/learning/analytics` | JWT | `?rangeDays=90` | `{ heatmap: [], streakDays, longestStreak, completionRate, weakTopics: [] }` | `200`, `401` |

---

## 13. Module 12: Student Portfolio (`/portfolio`, `/public/portfolios`)

| Method | Endpoint | Auth | Request Body / Params | Response `data` | Status Codes |
| --- | --- | --- | --- | --- | --- |
| `GET` | `/portfolio/me` | JWT | — | `PortfolioEditorDto` (profile header, projects, credentials, top evidenced skills) | `200`, `401` |
| `POST` | `/portfolio/projects` | JWT | `{ title, tagline, description, rolePlayed, repoUrl, liveUrl, startDate, endDate, highlights[], isFeatured, displayOrder, skillIds[] }` | `ProjectDto` (also creates `PROJECT` skill evidence) | `201`, `400`, `401` |
| `PUT` | `/portfolio/projects/{id}` | JWT | Same as create | `ProjectDto` | `200`, `400`, `401`, `404` |
| `DELETE` | `/portfolio/projects/{id}` | JWT | Path `id` | — (removes linked `PROJECT` evidence) | `204`, `401`, `404` |
| `POST` | `/portfolio/credentials` | JWT | `{ credentialType, title, issuerOrInstitution, fieldOrScore, credentialUrl, startDate, endDate, description, displayOrder }` | `PortfolioCredentialDto` | `201`, `400`, `401` |
| `PUT` | `/portfolio/credentials/{id}` | JWT | Same as create | `PortfolioCredentialDto` | `200`, `400`, `401`, `404` |
| `DELETE` | `/portfolio/credentials/{id}` | JWT | Path `id` | — | `204`, `401`, `404` |
| `GET` | `/public/portfolios/{slug}` | **Public** | Path `slug` | `PublicPortfolioDto` (strictly public fields only; no email, CGPA, jobs, or weak spots) | `200`, `404` |
