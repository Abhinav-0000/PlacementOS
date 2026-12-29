import { Navigate, Route, Routes } from 'react-router-dom';
import {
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
} from 'lucide-react';
import { AppLayout } from '@/layouts/AppLayout';
import { AuthLayout } from '@/layouts/AuthLayout';
import { PublicPortfolioLayout } from '@/layouts/PublicPortfolioLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { GuestRoute } from './GuestRoute';
import { DesignSystemPage } from '@/pages/design-system/DesignSystemPage';
import { LoginPage } from '@/pages/auth/LoginPage';
import { RegisterPage } from '@/pages/auth/RegisterPage';
import { DashboardPage } from '@/pages/dashboard/DashboardPage';
import { DsaTrackerPage } from '@/pages/dsa/DsaTrackerPage';
import { ModulePlaceholderPage } from '@/pages/ModulePlaceholderPage';
import { NotFoundPage } from '@/pages/errors/NotFoundPage';

export function AppRouter() {
  return (
    <Routes>
      {/* Guest / Auth routes */}
      <Route element={<GuestRoute />}>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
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
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/design-system" element={<DesignSystemPage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/dsa" element={<DsaTrackerPage />} />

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
