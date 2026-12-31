import { useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  FileText,
  Layers,
  Sparkles,
  Target,
  TrendingUp,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  ProgressBar,
  Skeleton,
  StatCard,
} from '@/components/ui';
import {
  CONFIDENCE_META,
  GAP_CLASSIFICATION_META,
  PRIORITY_TIER_META,
  formatHours,
  getCategoryLabel,
  getProficiencyMeta,
} from '@/utils/careerConstants';
import { cn } from '@/utils/cn';

const FILTERS = [
  { id: 'ALL', label: 'All Skills' },
  { id: 'MISSING', label: 'Missing' },
  { id: 'NEEDS_IMPROVEMENT', label: 'Needs Improvement' },
  { id: 'STRONG', label: 'Strong' },
  { id: 'BONUS', label: 'Bonus' },
];

export function SkillGapPanel({
  skillGap = null,
  loading = false,
  error = '',
  onRetry,
  onGoToAssessments,
  onGoToRoadmap,
}) {
  const [filter, setFilter] = useState('ALL');

  const counts = useMemo(
    () => ({
      ALL: skillGap?.totalRequirements ?? 0,
      MISSING: skillGap?.missingCount ?? 0,
      NEEDS_IMPROVEMENT: skillGap?.needsImprovementCount ?? 0,
      STRONG: skillGap?.strongCount ?? 0,
      BONUS: skillGap?.bonusCount ?? 0,
    }),
    [skillGap]
  );

  const visibleItems = useMemo(() => {
    const all = skillGap?.allItems || [];
    if (filter === 'ALL') return all;
    return all.filter((item) => item.classification === filter);
  }, [skillGap?.allItems, filter]);

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
          {Array.from({ length: 6 }).map((_, idx) => (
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
              <p className="text-sm font-medium text-ink">Failed to load skill gap analysis</p>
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

  if (!skillGap) {
    return (
      <EmptyState
        icon={Target}
        title="No skill gap analysis yet"
        description="Select a career role to compare its required skills against your assessments and verified evidence."
      />
    );
  }

  return (
    <div className="space-y-5">
      {/* KPI Row */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
        <StatCard
          label="Total Required"
          value={skillGap.totalRequirements}
          icon={Layers}
          subtitle={skillGap.roleName}
        />
        <StatCard
          label="Strong"
          value={skillGap.strongCount}
          icon={CheckCircle2}
          deltaTone="positive"
          subtitle="Meets target level"
        />
        <StatCard
          label="Needs Work"
          value={skillGap.needsImprovementCount}
          icon={TrendingUp}
          deltaTone="warning"
          subtitle="Below target level"
        />
        <StatCard
          label="Missing"
          value={skillGap.missingCount}
          icon={AlertTriangle}
          deltaTone="negative"
          subtitle="Currently 0/4"
        />
        <StatCard
          label="Bonus"
          value={skillGap.bonusCount}
          icon={Sparkles}
          subtitle="Optional differentiators"
        />
        <StatCard
          label="Est. Hours Left"
          value={formatHours(skillGap.totalEstimatedHoursRemaining)}
          icon={Clock}
          subtitle="Across open gaps"
        />
      </div>

      {/* Classification Filter Bar */}
      <Card>
        <CardHeader
          title={`Skill Gap Matrix — ${skillGap.roleName}`}
          description="Ordered by priority score using backend role weights, tier multipliers, and remaining proficiency gap."
          action={
            <div className="flex flex-wrap items-center gap-2">
              {onGoToAssessments && (
                <Button variant="ghost" size="sm" onClick={onGoToAssessments}>
                  Update Assessments
                </Button>
              )}
              {onGoToRoadmap && (
                <Button variant="secondary" size="sm" onClick={onGoToRoadmap}>
                  Open Roadmap
                </Button>
              )}
            </div>
          }
        />

        <div className="mb-4 flex flex-wrap gap-2">
          {FILTERS.map((item) => {
            const active = filter === item.id;
            return (
              <button
                key={item.id}
                type="button"
                aria-pressed={active}
                onClick={() => setFilter(item.id)}
                className={cn(
                  'inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-medium transition-colors duration-150',
                  active
                    ? 'border-accent/50 bg-accent/15 text-accent-text'
                    : 'border-line bg-elevated text-ink-secondary hover:border-line-strong hover:text-ink'
                )}
              >
                <span>{item.label}</span>
                <span className="font-metric text-[11px]">{counts[item.id] ?? 0}</span>
              </button>
            );
          })}
        </div>

        {visibleItems.length === 0 ? (
          <EmptyState
            icon={CheckCircle2}
            title="No skills in this filter"
            description="Switch to another classification filter to inspect the rest of this role's requirements."
          />
        ) : (
          <div className="space-y-3">
            {visibleItems.map((item) => {
              const clsMeta =
                GAP_CLASSIFICATION_META[item.classification] || GAP_CLASSIFICATION_META.MISSING;
              const tierMeta = PRIORITY_TIER_META[item.priorityTier] || PRIORITY_TIER_META.CORE;
              const confMeta = CONFIDENCE_META[item.confidence] || CONFIDENCE_META.NONE;
              const barTone =
                item.classification === 'STRONG'
                  ? 'success'
                  : item.classification === 'MISSING'
                    ? 'danger'
                    : item.classification === 'BONUS'
                      ? 'secondary'
                      : 'warning';

              return (
                <div
                  key={item.skillId}
                  className="rounded-card border border-line bg-elevated/60 p-4 transition-colors duration-150 hover:border-line-strong"
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <h4 className="font-heading text-sm font-semibold text-ink">
                          {item.skillName}
                        </h4>
                        <Badge tone={clsMeta.tone} dot>
                          {clsMeta.label}
                        </Badge>
                        <Badge tone={tierMeta.tone}>{tierMeta.label}</Badge>
                        <Badge tone={confMeta.tone}>{confMeta.shortLabel} conf.</Badge>
                        {item.mentionedInResume && (
                          <Badge tone="neutral">
                            <FileText className="h-3 w-3" />
                            Resume mention
                          </Badge>
                        )}
                      </div>
                      <p className="mt-1 text-xs text-ink-secondary">
                        {getCategoryLabel(item.category)} · Role weight{' '}
                        <span className="font-metric text-ink">{item.weight}</span> · Priority{' '}
                        <span className="font-metric text-ink">{item.priorityScore}</span>
                        {item.estimatedLearningHours > 0 && (
                          <>
                            {' '}
                            · Est.{' '}
                            <span className="font-metric text-ink">
                              {formatHours(item.estimatedLearningHours)}
                            </span>
                          </>
                        )}
                      </p>
                    </div>

                    <div className="flex items-center gap-3 text-right">
                      <div>
                        <p className="text-[10px] uppercase tracking-wider text-ink-secondary">
                          Estimated / Target
                        </p>
                        <p className="font-metric text-sm font-semibold text-ink">
                          {item.currentEstimatedLevel}/4 → {item.requiredLevel}/4
                        </p>
                      </div>
                    </div>
                  </div>

                  <div className="mt-3">
                    <ProgressBar
                      value={item.currentEstimatedLevel}
                      max={item.requiredLevel}
                      tone={barTone}
                      showValue={false}
                    />
                    <div className="mt-2 grid gap-2 text-[11px] text-ink-secondary sm:grid-cols-3">
                      <span>
                        Self-assessed:{' '}
                        <strong className="font-metric text-ink">
                          {item.selfAssessedLevel}/4 ({getProficiencyMeta(item.selfAssessedLevel).label})
                        </strong>
                      </span>
                      <span>
                        Verified evidence:{' '}
                        <strong className="font-metric text-ink">
                          {item.verifiedEvidenceLevel}/4 ({item.verifiedEvidenceScore.toFixed(1)} pts)
                        </strong>
                      </span>
                      <span>
                        Remaining gap:{' '}
                        <strong className="font-metric text-ink">
                          {item.skillGap > 0 ? `${item.skillGap} level(s)` : 'Met'}
                        </strong>
                      </span>
                    </div>
                  </div>

                  {item.explanation && (
                    <p className="mt-2.5 border-t border-line/70 pt-2 text-xs leading-relaxed text-ink-secondary">
                      {item.explanation}
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </Card>
    </div>
  );
}
