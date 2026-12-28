import { Navigate, Route, Routes } from 'react-router-dom';
import {
  LayoutDashboard,
  Code2,
  RotateCcw,
  Mic,
  BookOpen,
  Briefcase,
  FileText,
  Target,
  Gauge,
  Network,
  Globe,
  Settings,
  LogIn,
  UserPlus,
} from 'lucide-react';
import { AppLayout } from '@/layouts/AppLayout';
import { AuthLayout } from '@/layouts/AuthLayout';
import { PublicPortfolioLayout } from '@/layouts/PublicPortfolioLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { GuestRoute } from './GuestRoute';
import { DesignSystemPage } from '@/pages/design-system/DesignSystemPage';
import { ModulePlaceholderPage } from '@/pages/ModulePlaceholderPage';
import { NotFoundPage } from '@/pages/errors/NotFoundPage';
import { Card } from '@/components/ui';

function AuthPlaceholder({ icon, title, description }) {
  const Icon = icon;
  return (
    <Card className="space-y-2 text-center">
      <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full border border-line bg-elevated text-accent-text">
        <Icon className="h-5 w-5" />
      </div>
      <h1 className="font-heading text-lg font-semibold text-ink">{title}</h1>
      <p className="text-xs text-ink-secondary">{description}</p>
    </Card>
  );
}

export function AppRouter() {
  return (
    <Routes>
      {/* Guest / Auth routes (wired in Phase 2) */}
      <Route element={<GuestRoute />}>
        <Route element={<AuthLayout />}>
          <Route
            path="/login"
            element={
              <AuthPlaceholder
                icon={LogIn}
                title="Sign in"
                description="Authentication UI & JWT + HttpOnly refresh cookies arrive in Phase 2."
              />
            }
          />
          <Route
            path="/register"
            element={
              <AuthPlaceholder
                icon={UserPlus}
                title="Create account"
                description="Student registration and profile onboarding arrive in Phase 2."
              />
            }
          />
        </Route>
      </Route>

      {/* Public read-only portfolio route (wired in Phase 11) */}
      <Route element={<PublicPortfolioLayout />}>
        <Route
          path="/p/:slug"
          element={
            <ModulePlaceholderPage
              icon={Globe}
              title="Public Student Portfolio"
              phase="Phase 11"
              summary="Opt-in read-only portfolio showcasing verified skills, projects, credentials, and achievements without exposing private data."
            />
          }
        />
      </Route>

      {/* Main authenticated app shell */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/" element={<Navigate to="/design-system" replace />} />
          <Route path="/design-system" element={<DesignSystemPage />} />

          <Route
            path="/dashboard"
            element={
              <ModulePlaceholderPage
                icon={LayoutDashboard}
                title="Career Dashboard"
                phase="Phase 3"
                summary="Unified overview of DSA stats, technical skill evidence, active applications, mock interviews, weekly activity, daily goals, and readiness."
                plannedFeatures={[
                  'Role-specific readiness card & KPI row',
                  'Weekly activity chart (Recharts)',
                  'Daily goals & quick task checklist',
                  'Upcoming revisions & active pattern alerts',
                ]}
              />
            }
          />

          <Route
            path="/dsa"
            element={
              <ModulePlaceholderPage
                icon={Code2}
                title="Intelligent DSA Tracker"
                phase="Phase 4"
                summary="Log coding problems with solve outcome, solving time, confidence rating, approach journal, and mistake tracking."
                plannedFeatures={[
                  'Catalog + custom problem management',
                  'Independent vs hint vs editorial tracking',
                  'Approach journal & mistakes history',
                  'Difficulty, topic & weak-spot analytics',
                ]}
              />
            }
          />

          <Route
            path="/revisions"
            element={
              <ModulePlaceholderPage
                icon={RotateCcw}
                title="Adaptive Revision Engine"
                phase="Phase 5"
                summary="Modified SM-2 spaced repetition adapting intervals from recall performance, confidence, solving time, and lapse history."
                plannedFeatures={[
                  'Overdue, Today & Upcoming revision queues',
                  'Explainable interval recalculation',
                  'Immutable revision audit timeline',
                  'Automatic weak-spot detection',
                ]}
              />
            }
          />

          <Route
            path="/jobs"
            element={
              <ModulePlaceholderPage
                icon={Briefcase}
                title="Job Application Manager"
                phase="Phase 6"
                summary="Manage applications via Kanban board and table view with interview rounds, assessment dates, and funnel analytics."
                plannedFeatures={[
                  'Drag-and-drop Kanban pipeline',
                  'Multi-round OA & interview scheduler',
                  'Response & conversion analytics',
                  'JD skill extraction hook',
                ]}
              />
            }
          />

          <Route
            path="/resumes"
            element={
              <ModulePlaceholderPage
                icon={FileText}
                title="AI Resume Analyzer"
                phase="Phase 7"
                summary="Upload PDF resumes parsed with Apache PDFBox and analyze skills, projects, improvements, and JD alignment via configurable AI."
                plannedFeatures={[
                  'Validated PDF upload (≤ 5 MB) + versioning',
                  'Structured skill & project extraction',
                  'Actionable bullet & ATS feedback',
                  'Resume vs Job Description match report',
                ]}
              />
            }
          />

          <Route
            path="/skill-gap"
            element={
              <ModulePlaceholderPage
                icon={Target}
                title="Skill Gap Intelligence"
                phase="Phase 8"
                summary="Compare job descriptions and role benchmarks against actual skill evidence to build roadmaps and Gap-to-Action daily tasks."
                plannedFeatures={[
                  'JD skill extraction & taxonomy mapping',
                  'Strong / Developing / Weak / Missing matrix',
                  'Prioritized learning roadmaps',
                  'One-click conversion to daily tasks',
                ]}
              />
            }
          />

          <Route
            path="/interviews"
            element={
              <ModulePlaceholderPage
                icon={Mic}
                title="AI Mock Interview"
                phase="Phase 9"
                summary="Practice Java, DSA, DBMS, OS, Computer Networks, and resume-based interviews with structured evaluations."
                plannedFeatures={[
                  'Topic, difficulty & length configurator',
                  'Distraction-free interview workspace',
                  'Accuracy, clarity & depth scoring',
                  'Session report feeding skill evidence',
                ]}
              />
            }
          />

          <Route
            path="/readiness"
            element={
              <ModulePlaceholderPage
                icon={Gauge}
                title="Career Readiness Engine"
                phase="Phase 10"
                summary="Deterministic, explainable readiness scoring across Java Backend, Frontend, Full Stack, SDE, and Data Analyst roles."
                plannedFeatures={[
                  '6-pillar weighted readiness formula',
                  'Transparent calculation breakdown',
                  'Role-to-role comparison matrix',
                  'Historical readiness snapshots',
                ]}
              />
            }
          />

          <Route
            path="/skill-graph"
            element={
              <ModulePlaceholderPage
                icon={Network}
                title="Evidence-Based Skill Graph"
                phase="Phase 11"
                summary="Connect technical skills with verifiable proof across coding problems, projects, assessments, resumes, and interviews."
                plannedFeatures={[
                  'Hierarchical skill taxonomy tree',
                  'Evidence vs self-declared comparison',
                  'Confidence levels & recency decay',
                  'Evidence drill-down drawer',
                ]}
              />
            }
          />

          <Route
            path="/learning"
            element={
              <ModulePlaceholderPage
                icon={BookOpen}
                title="Personal Learning Intelligence"
                phase="Phase 3 & 11"
                summary="Manage daily tasks, weekly goals, and preparation pattern detection insights."
                plannedFeatures={[
                  'Daily & weekly goal tracking',
                  '6 deterministic pattern detectors',
                  'Convert patterns into actionable tasks',
                  'Consistency & streak analytics',
                ]}
              />
            }
          />

          <Route
            path="/portfolio"
            element={
              <ModulePlaceholderPage
                icon={Globe}
                title="Student Portfolio"
                phase="Phase 11"
                summary="Showcase verified skills, projects, education, certifications, achievements, and GitHub/LinkedIn links."
                plannedFeatures={[
                  'Featured projects linked to skills',
                  'Education, certifications & achievements',
                  'Opt-in public URL (/p/:slug)',
                  'Recruiter-friendly layout',
                ]}
              />
            }
          />

          <Route
            path="/settings"
            element={
              <ModulePlaceholderPage
                icon={Settings}
                title="Settings & Profile"
                phase="Phase 2"
                summary="Manage profile details, password security, target role, daily goals, theme preference, and public portfolio slug."
              />
            }
          />

          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
