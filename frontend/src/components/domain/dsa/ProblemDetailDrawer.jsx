import { ExternalLink, Pencil, Trash2, Calendar, Tag } from 'lucide-react';
import { Badge, Button, Drawer } from '@/components/ui';
import {
  DIFFICULTY_META,
  STATUS_META,
  formatShortDate,
  isSafeHttpUrl,
} from '@/utils/dsaConstants';

export function ProblemDetailDrawer({ problem, open, onClose, onEdit, onDelete }) {
  if (!problem) return null;

  const diffMeta = DIFFICULTY_META[problem.difficulty] || { label: problem.difficulty, tone: 'neutral' };
  const statusMeta = STATUS_META[problem.status] || { label: problem.status, tone: 'neutral' };
  const hasSafeLink = isSafeHttpUrl(problem.problemUrl);

  return (
    <Drawer
      open={open}
      onClose={onClose}
      title={problem.title}
      description={`Tracked in ${problem.topic}`}
      size="md"
      footer={
        <div className="flex w-full items-center justify-between gap-2">
          <Button
            variant="danger"
            size="sm"
            leftIcon={Trash2}
            onClick={() => onDelete(problem)}
          >
            Delete
          </Button>
          <div className="flex items-center gap-2">
            <Button variant="ghost" size="sm" onClick={onClose}>
              Close
            </Button>
            <Button
              variant="secondary"
              size="sm"
              leftIcon={Pencil}
              onClick={() => onEdit(problem)}
            >
              Edit
            </Button>
          </div>
        </div>
      }
    >
      <div className="space-y-5">
        <div className="flex flex-wrap items-center gap-2">
          <Badge tone={diffMeta.tone} dot>
            {diffMeta.label}
          </Badge>
          <Badge tone={statusMeta.tone} dot>
            {statusMeta.label}
          </Badge>
        </div>

        <div className="grid gap-3 rounded-card border border-line bg-elevated/50 p-4 sm:grid-cols-2">
          <div className="space-y-1">
            <span className="flex items-center gap-1.5 text-[11px] font-medium text-ink-secondary">
              <Tag className="h-3.5 w-3.5" />
              Topic
            </span>
            <p className="text-sm font-medium text-ink">{problem.topic}</p>
          </div>

          <div className="space-y-1">
            <span className="flex items-center gap-1.5 text-[11px] font-medium text-ink-secondary">
              <Calendar className="h-3.5 w-3.5" />
              Date solved
            </span>
            <p className="font-metric text-sm text-ink">{formatShortDate(problem.dateSolved)}</p>
          </div>
        </div>

        {hasSafeLink && (
          <a
            href={problem.problemUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-2 rounded-control border border-line bg-elevated px-3 py-2 text-xs font-medium text-secondary-text transition-colors hover:border-line-strong hover:text-ink"
          >
            <ExternalLink className="h-3.5 w-3.5" />
            Open problem statement
          </a>
        )}

        <div className="space-y-2">
          <h3 className="font-heading text-xs font-semibold uppercase tracking-wider text-ink-secondary">
            Approach & Notes
          </h3>
          {problem.notes ? (
            <div className="whitespace-pre-wrap rounded-card border border-line bg-elevated/40 p-4 text-sm leading-relaxed text-ink">
              {problem.notes}
            </div>
          ) : (
            <p className="rounded-card border border-dashed border-line-strong p-4 text-xs text-ink-secondary">
              No notes recorded yet. Click Edit to capture your intuition, complexity, or mistakes to revisit.
            </p>
          )}
        </div>

        <div className="border-t border-line pt-4 text-[11px] text-ink-secondary">
          <p className="font-metric">Added {formatShortDate(problem.createdAt)}</p>
          <p className="font-metric mt-0.5">Last updated {formatShortDate(problem.updatedAt)}</p>
        </div>
      </div>
    </Drawer>
  );
}
