export const JOB_STATUS_OPTIONS = [
  { value: 'SAVED', label: 'Saved' },
  { value: 'APPLIED', label: 'Applied' },
  { value: 'OA', label: 'OA' },
  { value: 'INTERVIEW', label: 'Interview' },
  { value: 'OFFER', label: 'Offer' },
  { value: 'REJECTED', label: 'Rejected' },
];

export const JOB_STATUS_META = {
  SAVED: { label: 'Saved', tone: 'neutral' },
  APPLIED: { label: 'Applied', tone: 'secondary' },
  OA: { label: 'OA', tone: 'warning' },
  INTERVIEW: { label: 'Interview', tone: 'accent' },
  OFFER: { label: 'Offer', tone: 'success' },
  REJECTED: { label: 'Rejected', tone: 'danger' },
};

// Matches backend allowlisted sort keys in JobApplicationService
export const JOB_SORT_OPTIONS = [
  { value: 'updatedAt', label: 'Recently updated' },
  { value: 'deadline', label: 'Deadline' },
  { value: 'appliedAt', label: 'Applied date' },
  { value: 'companyName', label: 'Company name' },
  { value: 'createdAt', label: 'Date added' },
];

export const JOB_SORT_DIR_OPTIONS = [
  { value: 'desc', label: 'Descending' },
  { value: 'asc', label: 'Ascending' },
];

// Matches backend Bean Validation constraints
export const JOB_FIELD_LIMITS = {
  COMPANY_MAX: 150,
  ROLE_MIN: 2,
  ROLE_MAX: 150,
  DESCRIPTION_MAX: 10000,
  URL_MAX: 500,
  LOCATION_MAX: 120,
  NOTES_MAX: 5000,
  ROUND_NAME_MIN: 2,
  ROUND_NAME_MAX: 120,
};

export const ROUND_TYPE_OPTIONS = [
  { value: 'OA', label: 'Online Assessment' },
  { value: 'TECHNICAL', label: 'Technical' },
  { value: 'SYSTEM_DESIGN', label: 'System Design' },
  { value: 'MANAGERIAL', label: 'Managerial' },
  { value: 'HR', label: 'HR' },
  { value: 'OTHER', label: 'Other' },
];

export const ROUND_TYPE_LABELS = ROUND_TYPE_OPTIONS.reduce((acc, item) => {
  acc[item.value] = item.label;
  return acc;
}, {});

export const ROUND_OUTCOME_OPTIONS = [
  { value: 'SCHEDULED', label: 'Scheduled' },
  { value: 'PENDING', label: 'Pending Result' },
  { value: 'PASSED', label: 'Passed' },
  { value: 'FAILED', label: 'Failed' },
  { value: 'CANCELLED', label: 'Cancelled' },
];

export const ROUND_OUTCOME_META = {
  SCHEDULED: { label: 'Scheduled', tone: 'secondary' },
  PENDING: { label: 'Pending', tone: 'warning' },
  PASSED: { label: 'Passed', tone: 'success' },
  FAILED: { label: 'Failed', tone: 'danger' },
  CANCELLED: { label: 'Cancelled', tone: 'neutral' },
};

export const ANALYTICS_RANGE_OPTIONS = [
  { value: '30', label: 'Last 30 days' },
  { value: '90', label: 'Last 90 days' },
  { value: '180', label: 'Last 180 days' },
  { value: '365', label: 'Last 365 days' },
];

export function isoToDateTimeLocal(isoString) {
  if (!isoString) return '';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return '';
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function dateTimeLocalToIso(localValue) {
  if (!localValue) return null;
  const parsed = new Date(localValue);
  if (Number.isNaN(parsed.getTime())) return null;
  return parsed.toISOString();
}
