import { cn } from '@/utils/cn';

const DELTA_TONES = {
  positive: 'text-success',
  warning: 'text-warning',
  negative: 'text-danger',
  neutral: 'text-ink-secondary',
};

export function StatCard({ label, value, subtitle, delta, deltaTone = 'neutral', icon: Icon, className }) {
  return (
    <div
      className={cn(
        'rounded-card border border-line bg-card p-4 transition-colors duration-150 hover:border-line-strong',
        className
      )}
    >
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs font-medium text-ink-secondary">{label}</span>
        {Icon && (
          <div className="flex h-7 w-7 items-center justify-center rounded-control border border-line bg-elevated text-ink-secondary">
            <Icon className="h-3.5 w-3.5" />
          </div>
        )}
      </div>
      <div className="mt-2.5 flex items-baseline gap-2">
        <span className="font-metric text-2xl font-semibold tracking-tight text-ink">{value}</span>
        {delta && (
          <span className={cn('font-metric text-xs font-medium', DELTA_TONES[deltaTone])}>
            {delta}
          </span>
        )}
      </div>
      {subtitle && <p className="mt-1 text-[11px] text-ink-secondary">{subtitle}</p>}
    </div>
  );
}
