import { cn } from '@/utils/cn';

const FILL_TONES = {
  accent: 'bg-accent',
  secondary: 'bg-secondary',
  success: 'bg-success',
  warning: 'bg-warning',
  danger: 'bg-danger',
};

export function ProgressBar({ value = 0, max = 100, label, showValue = true, tone = 'accent', className }) {
  const pct = Math.max(0, Math.min(100, max > 0 ? (value / max) * 100 : 0));

  return (
    <div className={cn('w-full space-y-1.5', className)}>
      {(label || showValue) && (
        <div className="flex items-center justify-between gap-2 text-xs">
          {label && <span className="text-ink-secondary">{label}</span>}
          {showValue && <span className="font-metric font-medium text-ink">{Math.round(pct)}%</span>}
        </div>
      )}
      <div
        role="progressbar"
        aria-valuenow={Math.round(pct)}
        aria-valuemin={0}
        aria-valuemax={100}
        className="h-1.5 w-full overflow-hidden rounded-full bg-subtle"
      >
        <div
          className={cn('h-full rounded-full transition-all duration-300 ease-smooth', FILL_TONES[tone])}
          style={{ width: `${pct}%` }}
        />
      </div>
    </div>
  );
}
