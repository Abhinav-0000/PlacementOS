import { useMemo, useState } from 'react';
import {
  AlertTriangle,
  CalendarClock,
  CheckCircle2,
  Clock,
  GitBranch,
  Lock,
  Map as MapIcon,
  RefreshCw,
  Sparkles,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  ConfirmDialog,
  EmptyState,
  ProgressBar,
  Skeleton,
  StatCard,
} from '@/components/ui';
import {
  CONFIDENCE_META,
  PRIORITY_TIER_META,
  ROADMAP_PHASE_META,
  ROADMAP_PHASE_ORDER,
  ROADMAP_STATUS_META,
  formatHours,
  getCategoryLabel,
  getRoadmapActions,
} from '@/utils/careerConstants';
import { formatDateTime } from '@/utils/revisionConstants';
import { cn } from '@/utils/cn';

const STATUS_FILTERS = [
  { id: 'ALL', label: 'All Steps' },
  { id: 'NOT_STARTED', label: 'Not Started' },
  { id: 'IN_PROGRESS', label: 'In Progress' },
  { id: 'COMPLETED', label: 'Completed' },
  { id: 'SKIPPED', label: 'Skipped' },
  { id: 'BLOCKED', label: 'Blocked' },
];

export function RoadmapPanel({
  roadmap = null,
  roleName = '',
  loading = false,
  error = '',
  generating = false,
  updatingItemId = null,
  onRetry,
  onGenerate,
  onUpdateStatus,
}) {
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [confirmRegenerateOpen, setConfirmRegenerateOpen] = useState(false);
  const [pendingAction, setPendingAction] = useState(null);
  const [activeTarget, setActiveTarget] = useState(null);

  const items = useMemo(() => roadmap?.items || [], [roadmap?.items]);
  const hasExistingRoadmap = items.length > 0;

  const filteredItems = useMemo(() => {
    if (statusFilter === 'ALL') return items;
    if (statusFilter === 'BLOCKED') return items.filter((i) => i.blocked);
    return items.filter((i) => i.status === statusFilter);
  }, [items, statusFilter]);

  const groupedByPhase = useMemo(() => {
    const map = new Map();
    filteredItems.forEach((item) => {
      const key = item.phaseLabel || 'CORE';
      if (!map.has(key)) map.set(key, []);
      map.get(key).push(item);
    });
    return Array.from(map.entries()).sort(([a], [b]) => {
      const ia = ROADMAP_PHASE_ORDER.indexOf(a);
      const ib = ROADMAP_PHASE_ORDER.indexOf(b);
      return (ia === -1 ? 999 : ia) - (ib === -1 ? 999 : ib);
    });
  }, [filteredItems]);

  const handleActionClick = (item, action) => {
    if (item.status === 'COMPLETED' && action.target !== 'COMPLETED') {
      setPendingAction({
        item,
        target: action.target,
        title: `Reopen "${item.skillName}"?`,
        description: `Moving this item back to ${ROADMAP_STATUS_META[action.target]?.label || action.target} will clear its completion timestamp and may re-block downstream skills that depend on it.`,
        confirmLabel: action.label,
        destructive: false,
      });
      return;
    }
    if (action.target === 'SKIPPED') {
      setPendingAction({
        item,
        target: 'SKIPPED',
        title: `Skip "${item.skillName}"?`,
        description:
          'Skipping preserves your intentional choice, but downstream skills that list this as a prerequisite will remain flagged until you resume or complete it.',
        confirmLabel: 'Skip Item',
        destructive: false,
      });
      return;
    }
    setActiveTarget(action.target);
    onUpdateStatus(item.id, action.target);
  };

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, idx) => (
            <Skeleton key={idx} className="h-24 w-full" />
          ))}
        </div>
        <Skeleton className="h-72 w-full" />
      </div>
    );
  }

  if (error) {
    return (
      <Card className="border-danger/35 bg-danger/5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <div>
              <p className="text-sm font-medium text-ink">Failed to load roadmap</p>
              <p className="mt-0.5 text-xs text-ink-secondary">{error}</p>
            </div>
          </div>
          {onRetry && (
            <Button variant="secondary" size="sm" onClick={onRetry}>
              Retry
            </Button>
          )}
        </div>
      </Card>
    );
  }

  const completionTotal = items.filter((i) => i.status !== 'SKIPPED').length;
  const completedCount = roadmap?.completedCount ?? 0;

  return (
    <div className="space-y-5">
      {/* Header Action Card */}
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h3 className="font-heading text-sm font-semibold text-ink">
              Personalized Learning Roadmap{roleName ? ` — ${roleName}` : ''}
            </h3>
            <p className="mt-0.5 text-xs text-ink-secondary">
              Prerequisite-ordered sequence prioritizing core foundations before specialization
              and bonus skills. Blocking updates live as you complete or reopen items.
            </p>
          </div>
          <Button
            leftIcon={hasExistingRoadmap ? RefreshCw : Sparkles}
            loading={generating}
            onClick={() => {
              if (hasExistingRoadmap) {
                setConfirmRegenerateOpen(true);
              } else {
                onGenerate();
              }
            }}
          >
            {hasExistingRoadmap ? 'Regenerate Roadmap' : 'Generate Roadmap'}
          </Button>
        </div>

        {hasExistingRoadmap && (
          <div className="mt-4">
            <ProgressBar
              value={completedCount}
              max={Math.max(1, completionTotal)}
              label={`${completedCount} of ${completionTotal} active roadmap steps completed`}
              tone="success"
            />
          </div>
        )}
      </Card>

      {!hasExistingRoadmap ? (
        <EmptyState
          icon={MapIcon}
          title="No roadmap generated yet"
          description="Generate a personalized, prerequisite-ordered roadmap for this role based on your current assessments and verified evidence."
          action={
            <Button leftIcon={Sparkles} loading={generating} onClick={onGenerate}>
              Generate Roadmap
            </Button>
          }
        />
      ) : (
        <>
          {/* Summary Stats */}
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              label="Total Steps"
              value={roadmap.totalItems}
              icon={MapIcon}
              subtitle={`${roadmap.completedCount} completed · ${roadmap.inProgressCount} in progress`}
            />
            <StatCard
              label="Remaining Steps"
              value={roadmap.remainingCount}
              icon={CheckCircle2}
              subtitle="Excluding completed & skipped"
            />
            <StatCard
              label="Est. Hours Remaining"
              value={formatHours(roadmap.totalEstimatedHoursRemaining)}
              icon={Clock}
              subtitle={`At ${roadmap.weeklyStudyHours} hrs/week pace`}
            />
            <StatCard
              label="Est. Timeline"
              value={
                roadmap.estimatedWeeksRemaining > 0
                  ? `${roadmap.estimatedWeeksRemaining} wk`
                  : 'Done'
              }
              icon={CalendarClock}
              subtitle={
                roadmap.skippedMasteredSkills?.length > 0
                  ? `${roadmap.skippedMasteredSkills.length} mastered skill(s) skipped`
                  : 'Projected completion window'
              }
            />
          </div>

          {roadmap.skippedMasteredSkills?.length > 0 && (
            <div className="rounded-card border border-success/30 bg-success/10 px-4 py-3 text-xs text-ink">
              <strong className="text-success">Already mastered (omitted from roadmap):</strong>{' '}
              {roadmap.skippedMasteredSkills.join(', ')}
            </div>
          )}

          {/* Status Filters */}
          <div className="flex flex-wrap gap-2">
            {STATUS_FILTERS.map((f) => {
              const active = statusFilter === f.id;
              return (
                <button
                  key={f.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setStatusFilter(f.id)}
                  className={cn(
                    'rounded-full border px-3 py-1 text-xs font-medium transition-colors duration-150',
                    active
                      ? 'border-accent/50 bg-accent/15 text-accent-text'
                      : 'border-line bg-elevated text-ink-secondary hover:border-line-strong hover:text-ink'
                  )}
                >
                  {f.label}
                </button>
              );
            })}
          </div>

          {/* Phase Sections */}
          {groupedByPhase.length === 0 ? (
            <EmptyState
              icon={MapIcon}
              title="No steps match this filter"
              description="Try another status filter to view your roadmap steps."
            />
          ) : (
            groupedByPhase.map(([phase, phaseItems]) => {
              const phaseMeta = ROADMAP_PHASE_META[phase] || {
                label: phase,
                description: '',
              };
              return (
                <Card key={phase}>
                  <CardHeader
                    title={phaseMeta.label}
                    description={phaseMeta.description}
                    action={
                      <Badge tone="neutral">
                        {phaseItems.length} {phaseItems.length === 1 ? 'step' : 'steps'}
                      </Badge>
                    }
                  />

                  <div className="space-y-3">
                    {phaseItems.map((item) => {
                      const statusMeta =
                        ROADMAP_STATUS_META[item.status] || ROADMAP_STATUS_META.NOT_STARTED;
                      const tierMeta =
                        PRIORITY_TIER_META[item.priorityTier] || PRIORITY_TIER_META.CORE;
                      const confMeta = CONFIDENCE_META[item.confidence] || CONFIDENCE_META.NONE;
                      const actions = getRoadmapActions(item.status);
                      const isBusy = updatingItemId === item.id;

                      return (
                        <div
                          key={item.id}
                          className={cn(
                            'rounded-card border p-4 transition-colors duration-150',
                            item.status === 'COMPLETED'
                              ? 'border-success/30 bg-success/5'
                              : item.blocked
                                ? 'border-warning/35 bg-warning/5'
                                : 'border-line bg-elevated/60 hover:border-line-strong'
                          )}
                        >
                          <div className="flex flex-wrap items-start justify-between gap-3">
                            <div className="min-w-0 flex-1">
                              <div className="flex flex-wrap items-center gap-2">
                                <span className="font-metric inline-flex h-6 min-w-[28px] items-center justify-center rounded border border-line bg-card px-1.5 text-[11px] font-semibold text-ink-secondary">
                                  #{item.stepOrder}
                                </span>
                                <h4 className="font-heading text-sm font-semibold text-ink">
                                  {item.skillName}
                                </h4>
                                <Badge tone={statusMeta.tone} dot>
                                  {statusMeta.label}
                                </Badge>
                                <Badge tone={tierMeta.tone}>{tierMeta.label}</Badge>
                                {item.blocked && (
                                  <Badge tone="warning">
                                    <Lock className="h-3 w-3" />
                                    Blocked
                                  </Badge>
                                )}
                              </div>

                              <div className="mt-1.5 flex flex-wrap items-center gap-x-3 gap-y-1 text-[11px] text-ink-secondary">
                                <span>{getCategoryLabel(item.category)}</span>
                                <span className="font-metric">
                                  Level {item.currentEstimatedLevel}/4 → {item.targetLevel}/4
                                </span>
                                <span className="font-metric">
                                  Est. {formatHours(item.estimatedHours)}
                                </span>
                                <span>Confidence: {confMeta.shortLabel}</span>
                                {item.completedAt && (
                                  <span className="text-success">
                                    Completed {formatDateTime(item.completedAt)}
                                  </span>
                                )}
                              </div>
                            </div>

                            <div className="flex flex-wrap items-center gap-1.5">
                              {actions.map((action) => (
                                <Button
                                  key={action.target}
                                  type="button"
                                  size="sm"
                                  variant={action.variant}
                                  disabled={isBusy}
                                  loading={isBusy && activeTarget === action.target}
                                  onClick={() => handleActionClick(item, action)}
                                >
                                  {action.label}
                                </Button>
                              ))}
                            </div>
                          </div>

                          {/* Prerequisites & Live Blocked Info */}
                          {((item.prerequisites || []).length > 0 ||
                            (item.blockedBy || []).length > 0) && (
                            <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
                              {(item.prerequisites || []).length > 0 && (
                                <span className="inline-flex items-center gap-1 text-ink-secondary">
                                  <GitBranch className="h-3 w-3" />
                                  Prerequisites: {item.prerequisites.join(', ')}
                                </span>
                              )}
                              {item.blocked && (item.blockedBy || []).length > 0 && (
                                <span className="inline-flex items-center gap-1 rounded border border-warning/35 bg-warning/10 px-2 py-0.5 text-warning">
                                  Waiting on: {item.blockedBy.join(', ')}
                                </span>
                              )}
                            </div>
                          )}

                          {item.reason && (
                            <p className="mt-2.5 border-t border-line/70 pt-2 text-xs leading-relaxed text-ink-secondary">
                              {item.reason}
                            </p>
                          )}

                          {item.status === 'SKIPPED' && (
                            <p className="mt-2 text-[11px] text-warning">
                              Skipped items cannot be marked Completed directly — click Resume or
                              Un-skip first.
                            </p>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </Card>
              );
            })
          )}
        </>
      )}

      {/* Regenerate Confirmation */}
      <ConfirmDialog
        open={confirmRegenerateOpen}
        onClose={() => setConfirmRegenerateOpen(false)}
        onConfirm={async () => {
          setConfirmRegenerateOpen(false);
          await onGenerate();
        }}
        loading={generating}
        title="Regenerate learning roadmap?"
        description="Your existing COMPLETED, IN_PROGRESS, and SKIPPED progress will be preserved. Step order, gap scores, and estimated hours will refresh using your latest assessments and evidence."
        confirmLabel="Regenerate"
      />

      {/* Reopen / Skip Confirmation */}
      <ConfirmDialog
        open={Boolean(pendingAction)}
        onClose={() => setPendingAction(null)}
        onConfirm={async () => {
          if (!pendingAction) return;
          const { item, target } = pendingAction;
          setPendingAction(null);
          setActiveTarget(target);
          await onUpdateStatus(item.id, target);
        }}
        title={pendingAction?.title || 'Confirm action'}
        description={pendingAction?.description || ''}
        confirmLabel={pendingAction?.confirmLabel || 'Confirm'}
        destructive={Boolean(pendingAction?.destructive)}
      />
    </div>
  );
}
