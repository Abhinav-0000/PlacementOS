import {
  ArrowRight,
  CalendarPlus,
  CheckCircle2,
  FileEdit,
  GitCommitHorizontal,
  Trash2,
} from 'lucide-react';
import { Badge } from '@/components/ui';
import { JOB_STATUS_META } from '@/utils/jobConstants';
import { formatDateTime } from '@/utils/revisionConstants';

const EVENT_ICON_MAP = {
  CREATED: { icon: CheckCircle2, tone: 'text-accent-text bg-accent/15 border-accent/30' },
  STATUS_CHANGED: { icon: GitCommitHorizontal, tone: 'text-secondary-text bg-secondary/15 border-secondary/30' },
  ROUND_ADDED: { icon: CalendarPlus, tone: 'text-success bg-success/15 border-success/30' },
  ROUND_UPDATED: { icon: FileEdit, tone: 'text-warning bg-warning/15 border-warning/30' },
  ROUND_DELETED: { icon: Trash2, tone: 'text-danger bg-danger/15 border-danger/30' },
  DETAILS_UPDATED: { icon: FileEdit, tone: 'text-ink-secondary bg-subtle border-line' },
};

export function JobTimeline({ events = [], timeZone }) {
  if (events.length === 0) {
    return (
      <p className="rounded-control border border-dashed border-line-strong px-4 py-8 text-center text-xs text-ink-secondary">
        No timeline events recorded yet.
      </p>
    );
  }

  return (
    <ol className="relative space-y-4">
      {events.map((event, idx) => {
        const meta = EVENT_ICON_MAP[event.eventType] || EVENT_ICON_MAP.DETAILS_UPDATED;
        const Icon = meta.icon;
        const isLast = idx === events.length - 1;
        const prevMeta = event.previousStatus ? JOB_STATUS_META[event.previousStatus] : null;
        const nextMeta = event.newStatus ? JOB_STATUS_META[event.newStatus] : null;

        return (
          <li key={event.id} className="relative flex gap-3.5">
            <div className="relative flex flex-col items-center">
              <div
                className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-full border ${meta.tone}`}
              >
                <Icon className="h-3.5 w-3.5" />
              </div>
              {!isLast && <span className="mt-1 h-full w-px bg-line" aria-hidden="true" />}
            </div>

            <div className="min-w-0 flex-1 pb-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-sm font-medium text-ink">{event.title}</p>
                <span className="font-metric text-[11px] text-ink-secondary">
                  {formatDateTime(event.occurredAt, timeZone)}
                </span>
              </div>

              {(prevMeta || nextMeta) && (
                <div className="mt-1.5 flex flex-wrap items-center gap-1.5">
                  {prevMeta && <Badge tone={prevMeta.tone}>{prevMeta.label}</Badge>}
                  {prevMeta && nextMeta && (
                    <ArrowRight className="h-3 w-3 text-ink-secondary" aria-hidden="true" />
                  )}
                  {nextMeta && (
                    <Badge tone={nextMeta.tone} dot>
                      {nextMeta.label}
                    </Badge>
                  )}
                </div>
              )}

              {event.details && (
                <p className="mt-1.5 text-xs text-ink-secondary">{event.details}</p>
              )}
            </div>
          </li>
        );
      })}
    </ol>
  );
}
