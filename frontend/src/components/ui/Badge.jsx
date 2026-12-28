import { cn } from '@/utils/cn';

const TONE_CLASSES = {
  neutral: 'bg-subtle text-ink-secondary border-line',
  accent: 'bg-accent/15 text-accent-text border-accent/30',
  secondary: 'bg-secondary/15 text-secondary-text border-secondary/30',
  success: 'bg-success/15 text-success border-success/30',
  warning: 'bg-warning/15 text-warning border-warning/30',
  danger: 'bg-danger/15 text-danger border-danger/30',
};

export function Badge({ tone = 'neutral', dot = false, className, children }) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-medium leading-4',
        TONE_CLASSES[tone],
        className
      )}
    >
      {dot && <span className="h-1.5 w-1.5 rounded-full bg-current" />}
      {children}
    </span>
  );
}
