export const DIFFICULTY_OPTIONS = [
  { value: 'EASY', label: 'Easy' },
  { value: 'MEDIUM', label: 'Medium' },
  { value: 'HARD', label: 'Hard' },
];

export const STATUS_OPTIONS = [
  { value: 'NOT_STARTED', label: 'Not Started' },
  { value: 'ATTEMPTED', label: 'Attempted' },
  { value: 'SOLVED', label: 'Solved' },
];

export const DIFFICULTY_META = {
  EASY: { label: 'Easy', tone: 'success' },
  MEDIUM: { label: 'Medium', tone: 'warning' },
  HARD: { label: 'Hard', tone: 'danger' },
};

export const STATUS_META = {
  NOT_STARTED: { label: 'Not Started', tone: 'neutral' },
  ATTEMPTED: { label: 'Attempted', tone: 'secondary' },
  SOLVED: { label: 'Solved', tone: 'success' },
};

export const SUGGESTED_TOPICS = [
  'Arrays',
  'Strings',
  'Hash Table',
  'Two Pointers',
  'Sliding Window',
  'Binary Search',
  'Linked List',
  'Stack',
  'Queue',
  'Trees',
  'Heap',
  'Graphs',
  'Dynamic Programming',
  'Greedy',
  'Backtracking',
  'Bit Manipulation',
  'Math',
  'Trie',
  'Design',
];

export function isSafeHttpUrl(url) {
  if (!url) return false;
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'http:' || parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

export function formatShortDate(dateValue) {
  if (!dateValue) return '—';
  const parsed = new Date(dateValue.length === 10 ? `${dateValue}T00:00:00` : dateValue);
  if (Number.isNaN(parsed.getTime())) return '—';
  return parsed.toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export function formatLongDate(date = new Date()) {
  return date.toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  });
}
