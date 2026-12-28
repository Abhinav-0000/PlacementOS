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
  Palette,
} from 'lucide-react';

export const NAV_SECTIONS = [
  {
    id: 'overview',
    label: 'Overview',
    items: [
      { path: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    ],
  },
  {
    id: 'preparation',
    label: 'Preparation',
    items: [
      { path: '/dsa', label: 'DSA Tracker', icon: Code2 },
      { path: '/revisions', label: 'Revisions', icon: RotateCcw },
      { path: '/interviews', label: 'AI Mock Interview', icon: Mic },
      { path: '/learning', label: 'Learning Plan', icon: BookOpen },
    ],
  },
  {
    id: 'career',
    label: 'Career & Jobs',
    items: [
      { path: '/jobs', label: 'Job Applications', icon: Briefcase },
      { path: '/resumes', label: 'Resume Analyzer', icon: FileText },
      { path: '/skill-gap', label: 'Skill Gap', icon: Target },
    ],
  },
  {
    id: 'intelligence',
    label: 'Intelligence & Brand',
    items: [
      { path: '/readiness', label: 'Career Readiness', icon: Gauge },
      { path: '/skill-graph', label: 'Skill Graph', icon: Network },
      { path: '/portfolio', label: 'Portfolio', icon: Globe },
    ],
  },
];

export const FOOTER_NAV_ITEMS = [
  { path: '/design-system', label: 'Design System', icon: Palette },
  { path: '/settings', label: 'Settings', icon: Settings },
];

export const ROUTE_TITLES = {
  '/dashboard': { section: 'Overview', title: 'Career Dashboard' },
  '/dsa': { section: 'Preparation', title: 'Intelligent DSA Tracker' },
  '/revisions': { section: 'Preparation', title: 'Adaptive Revision Engine' },
  '/interviews': { section: 'Preparation', title: 'AI Mock Interview' },
  '/learning': { section: 'Preparation', title: 'Personal Learning Intelligence' },
  '/jobs': { section: 'Career & Jobs', title: 'Job Application Manager' },
  '/resumes': { section: 'Career & Jobs', title: 'AI Resume Analyzer' },
  '/skill-gap': { section: 'Career & Jobs', title: 'Skill Gap Intelligence' },
  '/readiness': { section: 'Intelligence & Brand', title: 'Career Readiness Engine' },
  '/skill-graph': { section: 'Intelligence & Brand', title: 'Evidence-Based Skill Graph' },
  '/portfolio': { section: 'Intelligence & Brand', title: 'Student Portfolio' },
  '/settings': { section: 'Workspace', title: 'Settings & Profile' },
  '/design-system': { section: 'Foundation', title: 'Midnight Slate Design System' },
};
