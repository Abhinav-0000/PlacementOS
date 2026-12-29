export const RECALL_OPTIONS = [
  {
    value: 'FORGOT',
    label: 'Forgot',
    initialHint: '1d reset',
    tone: 'danger',
    description: 'Could not recall approach',
  },
  {
    value: 'DIFFICULT',
    label: 'Difficult',
    initialHint: '2d base',
    tone: 'warning',
    description: 'Heavy effort or partial recall',
  },
  {
    value: 'GOOD',
    label: 'Good',
    initialHint: '4d base',
    tone: 'secondary',
    description: 'Solid recall with minor pause',
  },
  {
    value: 'EASY',
    label: 'Easy',
    initialHint: '7d base',
    tone: 'success',
    description: 'Clear, confident recall',
  },
];

export const RECALL_META = RECALL_OPTIONS.reduce((acc, item) => {
  acc[item.value] = item;
  return acc;
}, {});

export const CONFIDENCE_LEVELS = [1, 2, 3, 4, 5];

export const UPCOMING_DAY_OPTIONS = [
  { value: '7', label: 'Next 7 days' },
  { value: '14', label: 'Next 14 days' },
  { value: '30', label: 'Next 30 days' },
  { value: '90', label: 'Next 90 days' },
];

export function formatDateTime(isoValue, timeZone) {
  if (!isoValue) return '—';
  const parsed = new Date(isoValue);
  if (Number.isNaN(parsed.getTime())) return '—';
  try {
    return parsed.toLocaleString(undefined, {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: 'numeric',
      minute: '2-digit',
      ...(timeZone ? { timeZone } : {}),
    });
  } catch {
    return parsed.toLocaleString();
  }
}

export function formatScheduleDate(isoValue, timeZone) {
  if (!isoValue) return 'Not scheduled';
  const parsed = new Date(isoValue);
  if (Number.isNaN(parsed.getTime())) return 'Not scheduled';
  try {
    return parsed.toLocaleDateString(undefined, {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      ...(timeZone ? { timeZone } : {}),
    });
  } catch {
    return parsed.toLocaleDateString();
  }
}
