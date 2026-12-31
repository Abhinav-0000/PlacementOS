import {
  AlertTriangle,
  BookmarkPlus,
  History,
  Minus,
  TrendingDown,
  TrendingUp,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  Skeleton,
  StatCard,
} from '@/components/ui';
import { ReadinessHistoryChart } from '@/components/charts/ReadinessHistoryChart';
import { formatDateTime } from '@/utils/revisionConstants';

function getCoreScoreFromPillars(snapshot) {
  const core = (snapshot?.pillars || []).find((p) => p.key === 'coreCoverage');
  return core ? core.score : null;
}

export function ReadinessHistoryPanel({
  snapshots = [],
  roleName = '',
  loading = false,
  error = '',
  savingSnapshot = false,
  onRetry,
  onRequestSaveSnapshot,
}) {
  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-24 w-full" />
        <Skeleton className="h-64 w-full" />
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
              <p className="text-sm font-medium text-ink">Failed to load snapshot history</p>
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

  // Backend returns newest-first (calculatedAt DESC, id DESC)
  const latest = snapshots[0] || null;
  const previous = snapshots[1] || null;
  const delta =
    latest && previous
      ? Number((latest.overallScore - previous.overallScore).toFixed(1))
      : null;

  const deltaMeta =
    delta === null
      ? { label: '—', tone: 'neutral', icon: Minus, subtitle: 'Save another snapshot to compare' }
      : delta > 0
        ? { label: `+${delta.toFixed(1)}`, tone: 'positive', icon: TrendingUp, subtitle: 'Since previous snapshot' }
        : delta < 0
          ? { label: delta.toFixed(1), tone: 'negative', icon: TrendingDown, subtitle: 'Since previous snapshot' }
          : { label: '0.0', tone: 'neutral', icon: Minus, subtitle: 'Unchanged since previous snapshot' };

  return (
    <div className="space-y-5">
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h3 className="font-heading text-sm font-semibold text-ink">
              Readiness History{roleName ? ` — ${roleName}` : ''}
            </h3>
            <p className="mt-0.5 text-xs text-ink-secondary">
              Snapshots are created only when you explicitly click Save Snapshot — never
              automatically on page load.
            </p>
          </div>
          <Button
            size="sm"
            leftIcon={BookmarkPlus}
            loading={savingSnapshot}
            onClick={onRequestSaveSnapshot}
          >
            Save Snapshot
          </Button>
        </div>
      </Card>

      {snapshots.length === 0 ? (
        <EmptyState
          icon={History}
          title="No snapshots saved yet"
          description="Save a snapshot to establish a baseline and track how your readiness changes over time as you solve DSA problems, revise, and close skill gaps."
          action={
            <Button
              leftIcon={BookmarkPlus}
              loading={savingSnapshot}
              onClick={onRequestSaveSnapshot}
            >
              Save Baseline Snapshot
            </Button>
          }
        />
      ) : (
        <>
          <div className="grid gap-3 sm:grid-cols-3">
            <StatCard
              label="Saved Snapshots"
              value={snapshots.length}
              icon={History}
              subtitle="Newest first"
            />
            <StatCard
              label="Latest Score"
              value={latest.overallScore.toFixed(1)}
              subtitle={formatDateTime(latest.calculatedAt)}
            />
            <StatCard
              label="Change vs Previous"
              value={deltaMeta.label}
              deltaTone={deltaMeta.tone}
              icon={deltaMeta.icon}
              subtitle={deltaMeta.subtitle}
            />
          </div>

          {snapshots.length >= 2 && (
            <Card>
              <CardHeader
                title="Readiness Trend"
                description="Chronological progression of saved backend overallScore values."
              />
              <ReadinessHistoryChart snapshots={snapshots} />
            </Card>
          )}

          <Card>
            <CardHeader
              title="Snapshot Log (Newest First)"
              description="Ordered directly by backend calculatedAt DESC, id DESC."
            />
            <div className="space-y-3">
              {snapshots.map((snap, idx) => {
                const nextOlder = snapshots[idx + 1] || null;
                const rowDelta = nextOlder
                  ? Number((snap.overallScore - nextOlder.overallScore).toFixed(1))
                  : null;
                const coreScore = getCoreScoreFromPillars(snap);

                return (
                  <div
                    key={snap.id}
                    className="rounded-card border border-line bg-elevated/60 p-4"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-metric text-lg font-semibold text-ink">
                            {snap.overallScore.toFixed(1)}
                            <span className="text-xs font-normal text-ink-secondary"> / 100</span>
                          </span>
                          <Badge tone="neutral">{snap.roleName}</Badge>
                          <Badge tone="secondary">{snap.formulaVersion}</Badge>
                          {idx === 0 && (
                            <Badge tone="accent" dot>
                              Latest
                            </Badge>
                          )}
                          {rowDelta !== null && (
                            <Badge
                              tone={rowDelta > 0 ? 'success' : rowDelta < 0 ? 'danger' : 'neutral'}
                            >
                              {rowDelta > 0 ? `+${rowDelta.toFixed(1)}` : rowDelta.toFixed(1)} pts
                            </Badge>
                          )}
                        </div>
                        <p className="mt-1 font-metric text-[11px] text-ink-secondary">
                          {formatDateTime(snap.calculatedAt)}
                        </p>
                      </div>

                      <div className="flex flex-wrap gap-2 text-[11px] text-ink-secondary">
                        <span className="rounded border border-line bg-card px-2 py-0.5 font-metric">
                          Tech {snap.technicalSkillScore.toFixed(1)}
                        </span>
                        {coreScore !== null && (
                          <span className="rounded border border-line bg-card px-2 py-0.5 font-metric">
                            Core {coreScore.toFixed(1)}
                          </span>
                        )}
                        <span className="rounded border border-line bg-card px-2 py-0.5 font-metric">
                          DSA {snap.dsaScore.toFixed(1)}
                        </span>
                        <span className="rounded border border-line bg-card px-2 py-0.5 font-metric">
                          Rev {snap.revisionScore.toFixed(1)}
                        </span>
                        <span className="rounded border border-line bg-card px-2 py-0.5 font-metric">
                          Resume {snap.resumeScore.toFixed(1)}
                        </span>
                      </div>
                    </div>

                    {(snap.importantMissingSkills || []).length > 0 && (
                      <div className="mt-2.5 flex flex-wrap items-center gap-1.5 border-t border-line/70 pt-2 text-[11px]">
                        <span className="text-ink-secondary">Missing at snapshot:</span>
                        {snap.importantMissingSkills.map((skill) => (
                          <Badge key={skill} tone="neutral">
                            {skill}
                          </Badge>
                        ))}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </Card>
        </>
      )}
    </div>
  );
}
