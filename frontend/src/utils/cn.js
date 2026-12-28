/**
 * Minimal className combiner utility (avoids pulling in extra deps).
 */
export function cn(...classes) {
  return classes.filter(Boolean).join(' ');
}
