export const MIN_WEEKLY_STUDY_HOURS = 1;
export const MAX_WEEKLY_STUDY_HOURS = 80;
export const MAX_ASSESSMENT_NOTES_LENGTH = 500;
export const MAX_ASSESSMENT_BATCH_SIZE = 100;

export const PROFICIENCY_LEVELS = [
  { value: 0, label: 'None', shortLabel: '0 · None', description: 'No familiarity yet' },
  { value: 1, label: 'Awareness', shortLabel: '1 · Aware', description: 'Understands core concepts and terminology' },
  { value: 2, label: 'Beginner', shortLabel: '2 · Basic', description: 'Can apply fundamentals with guidance or docs' },
  { value: 3, label: 'Intermediate', shortLabel: '3 · Interm.', description: 'Can apply independently in projects & interviews' },
  { value: 4, label: 'Advanced', shortLabel: '4 · Adv.', description: 'Strong depth, trade-offs & production fluency' },
];

export function getProficiencyMeta(level) {
  const num = Number(level);
  return PROFICIENCY_LEVELS.find((item) => item.value === num) || PROFICIENCY_LEVELS[0];
}

export const SKILL_CATEGORY_ORDER = [
  'CORE_CS',
  'LANGUAGE',
  'BACKEND',
  'FRONTEND',
  'DATABASE',
  'DEVOPS_TOOLS',
  'DATA_ANALYTICS',
];

export const SKILL_CATEGORY_META = {
  CORE_CS: { label: 'Core CS Fundamentals' },
  LANGUAGE: { label: 'Programming Languages' },
  BACKEND: { label: 'Backend Engineering' },
  FRONTEND: { label: 'Frontend Engineering' },
  DATABASE: { label: 'Databases & SQL' },
  DEVOPS_TOOLS: { label: 'DevOps & Developer Tools' },
  DATA_ANALYTICS: { label: 'Data & Analytics' },
};

export function getCategoryLabel(category) {
  return SKILL_CATEGORY_META[category]?.label || category || 'Other';
}

export const PRIORITY_TIER_META = {
  CORE: { label: 'Core', tone: 'danger' },
  IMPORTANT: { label: 'Important', tone: 'warning' },
  BONUS: { label: 'Bonus', tone: 'secondary' },
};

export const CONFIDENCE_META = {
  HIGH: { label: 'High Confidence', shortLabel: 'High', tone: 'success' },
  MEDIUM: { label: 'Medium Confidence', shortLabel: 'Medium', tone: 'secondary' },
  LOW: { label: 'Low Confidence', shortLabel: 'Low', tone: 'warning' },
  NONE: { label: 'No Evidence', shortLabel: 'None', tone: 'neutral' },
};

export const GAP_CLASSIFICATION_META = {
  STRONG: { label: 'Strong', tone: 'success' },
  NEEDS_IMPROVEMENT: { label: 'Needs Improvement', tone: 'warning' },
  MISSING: { label: 'Missing', tone: 'danger' },
  BONUS: { label: 'Bonus', tone: 'secondary' },
};

export const ROADMAP_PHASE_ORDER = ['FOUNDATION', 'CORE', 'SPECIALIZATION', 'POLISH'];

export const ROADMAP_PHASE_META = {
  FOUNDATION: {
    label: 'Foundation',
    description: 'Prerequisites, core computer science, and primary language skills.',
  },
  CORE: {
    label: 'Core Role Skills',
    description: 'Essential skills directly required for your target role.',
  },
  SPECIALIZATION: {
    label: 'Specialization',
    description: 'Important supporting skills that strengthen interview depth.',
  },
  POLISH: {
    label: 'Polish & Bonus',
    description: 'Optional differentiators to stand out after core skills are covered.',
  },
};

export const ROADMAP_STATUS_META = {
  NOT_STARTED: { label: 'Not Started', tone: 'neutral' },
  IN_PROGRESS: { label: 'In Progress', tone: 'secondary' },
  COMPLETED: { label: 'Completed', tone: 'success' },
  SKIPPED: { label: 'Skipped', tone: 'warning' },
};

/**
 * Returns permitted next actions matching backend validateStatusTransition rules:
 * - SKIPPED cannot transition directly to COMPLETED (must move to NOT_STARTED or IN_PROGRESS first).
 * - COMPLETED may be reopened to NOT_STARTED, IN_PROGRESS, or SKIPPED (clears completedAt).
 */
export function getRoadmapActions(status) {
  switch (status) {
    case 'NOT_STARTED':
      return [
        { target: 'IN_PROGRESS', label: 'Start', variant: 'secondary' },
        { target: 'COMPLETED', label: 'Complete', variant: 'primary' },
        { target: 'SKIPPED', label: 'Skip', variant: 'ghost' },
      ];
    case 'IN_PROGRESS':
      return [
        { target: 'COMPLETED', label: 'Complete', variant: 'primary' },
        { target: 'NOT_STARTED', label: 'Reset', variant: 'ghost' },
        { target: 'SKIPPED', label: 'Skip', variant: 'ghost' },
      ];
    case 'COMPLETED':
      return [
        { target: 'IN_PROGRESS', label: 'Reopen', variant: 'secondary' },
        { target: 'NOT_STARTED', label: 'Reset', variant: 'ghost' },
      ];
    case 'SKIPPED':
      return [
        { target: 'IN_PROGRESS', label: 'Resume', variant: 'secondary' },
        { target: 'NOT_STARTED', label: 'Un-skip', variant: 'ghost' },
      ];
    default:
      return [];
  }
}

export function formatHours(hours) {
  const num = Number(hours || 0);
  if (num <= 0) return '0h';
  return `${num}h`;
}
