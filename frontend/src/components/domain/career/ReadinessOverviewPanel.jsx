import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowRight,
  BookmarkPlus,
  CheckCircle2,
  Code2,
  FileText,
  Gauge,
  Info,
  Layers,
  Lightbulb,
  RotateCcw,
  ShieldCheck,
  Target,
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
import { ReadinessPillarChart } from '@/components/charts/ReadinessPillarChart';
import { CONFIDENCE_META } from '@/utils/careerConstants';
import { formatDateTime } from '@/utils/revisionConstants';

function getScoreTone(score) {
  if (score >= 75) return 'success';
  if (score >= 45) return 'warning';
  return 'danger';
}

export function ReadinessOverviewPanel({
  readiness = null,
  evidence = null,
  roleDetail = null,
  loading = false,
  error = '',
  savingSnapshot = false,
  onRetry,
  onRequestSaveSnapshot,
}) {
  const weightByKey = useMemo(() => {
    const map = {};
    (readiness?.pillars || []).forEach((p) => {
      map[p.key] = p.weightPercent;
    });
    return map;
  }, [readiness?.pillars]);

  // Exact counts of confidence tiers across the role's required skills (from backend evidence)
  const confidenceCounts = useMemo(() => {
    const counts = { HIGH: 0, MEDIUM: 0, LOW: 0, NONE: 0 };
    const bySlug = evidence?.skillsBySlug;
    const roleSkills = roleDetail?.skills || [];
    if (!bySlug || roleSkills.length === 0) return null;

    roleSkills.forEach((skill) => {
      const conf = bySlug[skill.slug]?.confidence || 'NONE';
      counts[conf] = (counts[conf] || 0) + 1;
    });
    return { ...counts, total: roleSkills.length };
  }, [evidence?.skillsBySlug, roleDetail?.skills]);

  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-32 w-full" />
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          {Array.from({ length: 5 }).map((_, idx) => (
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
              <p className="text-sm font-medium text-ink">Failed to load career readiness</p>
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

  if (!readiness) {
    return (
      <EmptyState
        icon={Gauge}
        title="No readiness score available"
        description="Select a target career role to view your deterministic readiness breakdown across tracked pillars."
        action={
          <Link to="/skill-gap">
            <Button variant="secondary" size="sm" rightIcon={ArrowRight}>
              Open Skill Gap Workspace
            </Button>
          </Link>
        }
      />
    );
  }

  const scoreTone = getScoreTone(readiness.overallScore);

  return (
    <div className="space-y-5">
      {/* Overall Score Hero Card */}
      <Card className="p-6">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap items-center gap-5">
            <div className="flex h-24 w-24 shrink-0 flex-col items-center justify-center rounded-full border border-line-strong bg-elevated">
              <span className="font-metric text-3xl font-semibold leading-none text-ink">
                {readiness.overallScore.toFixed(1)}
              </span>
              <span className="mt-1 text-[10px] uppercase tracking-wider text-ink-secondary">
                / 100
              </span>
            </div>

            <div className="min-w-0 space-y-1.5">
              <div className="flex flex-wrap items-center gap-2">
                <h2 className="font-heading text-lg font-semibold text-ink">
                  {readiness.roleName}
                </h2>
                <Badge tone={scoreTone} dot>
                  Formula {readiness.formulaVersion}
                </Badge>
              </div>
              <p className="max-w-xl text-xs leading-relaxed text-ink-secondary">
                Deterministic role-specific score computed strictly from your assessments, verified
                DSA/topic evidence, adaptive revisions, and resume analysis.
              </p>
              <p className="font-metric text-[11px] text-ink-secondary">
                Calculated {formatDateTime(readiness.calculatedAt)} · Roadmap completion (
                {readiness.roadmapCompletionScore.toFixed(1)}%) is tracked separately from the
                weighted score.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Link to="/skill-gap">
              <Button variant="secondary" size="sm" leftIcon={Target}>
                Skill Gap & Roadmap
              </Button>
            </Link>
            <Button
              size="sm"
              leftIcon={BookmarkPlus}
              loading={savingSnapshot}
              onClick={onRequestSaveSnapshot}
            >
              Save Snapshot
            </Button>
          </div>
        </div>
      </Card>

      {/* 5 Weighted Pillar Stat Cards */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <StatCard
          label="Technical Skills"
          value={readiness.technicalSkillScore.toFixed(1)}
          subtitle={
            weightByKey.technicalSkills != null
              ? `Weight ${weightByKey.technicalSkills}%`
              : 'Weighted mastery'
          }
          icon={Layers}
        />
        <StatCard
          label="Core Coverage"
          value={readiness.coreSkillCoverage.toFixed(1)}
          subtitle={
            weightByKey.coreCoverage != null
              ? `Weight ${weightByKey.coreCoverage}%`
              : 'Core target coverage'
          }
          icon={ShieldCheck}
        />
        <StatCard
          label="DSA Practice"
          value={readiness.dsaScore.toFixed(1)}
          subtitle={
            weightByKey.dsaPractice != null
              ? `Weight ${weightByKey.dsaPractice}%`
              : 'Algorithmic solved pts'
          }
          icon={Code2}
        />
        <StatCard
          label="Revision Retention"
          value={readiness.revisionScore.toFixed(1)}
          subtitle={
            weightByKey.revisionRetention != null
              ? `Weight ${weightByKey.revisionRetention}%`
              : 'Independent recall'
          }
          icon={RotateCcw}
        />
        <StatCard
          label="Resume Readiness"
          value={readiness.resumeScore.toFixed(1)}
          subtitle={
            weightByKey.resumeReadiness != null
              ? `Weight ${weightByKey.resumeReadiness}%`
              : 'Parsed PDF + JD overlap'
          }
          icon={FileText}
        />
      </div>

      {/* Pillar Chart + Detailed Explanation Table */}
      <div className="grid gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader
            title="Readiness Pillar Scores"
            description="Exact 0–100 backend score for each weighted pillar."
          />
          <ReadinessPillarChart pillars={readiness.pillars || []} />
          <div className="mt-4 border-t border-line pt-3">
            <ProgressBar
              value={readiness.roadmapCompletionScore}
              max={100}
              label="Roadmap Completion (informational)"
              tone="secondary"
            />
          </div>
        </Card>

        <Card>
          <CardHeader
            title="Pillar Formula Breakdown"
            description="Weight percentages and exact weighted contributions returned by the backend."
          />
          <div className="space-y-3">
            {(readiness.pillars || []).map((pillar) => (
              <div
                key={pillar.key}
                className="rounded-control border border-line bg-elevated/60 p-3"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-semibold text-ink">{pillar.label}</span>
                    <Badge tone="neutral">{pillar.weightPercent}% weight</Badge>
                  </div>
                  <div className="font-metric text-xs">
                    <span className="font-semibold text-ink">{pillar.score.toFixed(1)}</span>
                    <span className="text-ink-secondary">
                      {' '}
                      → +{pillar.weightedContribution.toFixed(1)} pts
                    </span>
                  </div>
                </div>
                <p className="mt-1.5 text-[11px] leading-relaxed text-ink-secondary">
                  {pillar.explanation}
                </p>
              </div>
            ))}
          </div>
        </Card>
      </div>

      {/* Strongest, Important Missing, & Confidence Distribution */}
      <div className="grid gap-5 lg:grid-cols-3">
        <Card>
          <CardHeader
            title="Strongest Skills"
            description="Role skills meeting target proficiency, prioritized by confidence."
          />
          {(readiness.strongestSkills || []).length === 0 ? (
            <p className="text-xs text-ink-secondary">
              No skills currently meet target proficiency for this role yet.
            </p>
          ) : (
            <div className="flex flex-wrap gap-2">
              {readiness.strongestSkills.map((skill) => (
                <Badge key={skill} tone="success" dot>
                  {skill}
                </Badge>
              ))}
            </div>
          )}
        </Card>

        <Card>
          <CardHeader
            title="Important Missing Skills"
            description="Highest-priority Core and Important gaps to close next."
            action={
              <Link
                to="/skill-gap"
                className="text-xs font-medium text-accent-text hover:underline"
              >
                Fix gaps
              </Link>
            }
          />
          {(readiness.importantMissingSkills || []).length === 0 ? (
            <div className="flex items-center gap-2 text-xs text-success">
              <CheckCircle2 className="h-4 w-4" />
              <span>All Core and Important skills meet target proficiency.</span>
            </div>
          ) : (
            <div className="flex flex-wrap gap-2">
              {readiness.importantMissingSkills.map((skill) => (
                <Badge key={skill} tone="danger" dot>
                  {skill}
                </Badge>
              ))}
            </div>
          )}
        </Card>

        <Card>
          <CardHeader
            title="Skill Evidence Confidence"
            description="Verified evidence vs. unverified self-assessments across this role's skills."
          />
          {!confidenceCounts ? (
            <p className="text-xs text-ink-secondary">
              Evidence confidence breakdown is currently unavailable.
            </p>
          ) : (
            <div className="space-y-2.5">
              {['HIGH', 'MEDIUM', 'LOW', 'NONE'].map((key) => {
                const meta = CONFIDENCE_META[key];
                const count = confidenceCounts[key] || 0;
                const barTone =
                  key === 'HIGH'
                    ? 'success'
                    : key === 'MEDIUM'
                      ? 'secondary'
                      : key === 'LOW'
                        ? 'warning'
                        : 'accent';
                return (
                  <div key={key} className="space-y-1">
                    <div className="flex items-center justify-between text-[11px]">
                      <Badge tone={meta.tone}>{meta.label}</Badge>
                      <span className="font-metric text-ink">
                        {count} / {confidenceCounts.total}
                      </span>
                    </div>
                    <ProgressBar
                      value={count}
                      max={confidenceCounts.total}
                      tone={barTone}
                      showValue={false}
                    />
                  </div>
                );
              })}
            </div>
          )}
        </Card>
      </div>

      {/* Recommendations & Scoring Caveats */}
      <div className="grid gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader
            title="Backend Recommendations"
            description="Deterministic next actions generated from your current gaps and signals."
          />
          {(readiness.recommendations || []).length === 0 ? (
            <p className="text-xs text-ink-secondary">No recommendations returned.</p>
          ) : (
            <ul className="space-y-2.5">
              {readiness.recommendations.map((rec, idx) => (
                <li
                  key={idx}
                  className="flex items-start gap-2.5 rounded-control border border-line bg-elevated/50 px-3 py-2.5 text-xs leading-relaxed text-ink"
                >
                  <Lightbulb className="mt-0.5 h-3.5 w-3.5 shrink-0 text-accent-text" />
                  <span>{rec}</span>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card>
          <CardHeader
            title="Methodology & Scoring Caveats"
            description={`Transparency notes for formula ${readiness.formulaVersion}.`}
          />
          {(readiness.dataCaveats || []).length === 0 ? (
            <p className="text-xs text-ink-secondary">No caveats provided.</p>
          ) : (
            <ul className="space-y-2">
              {readiness.dataCaveats.map((caveat, idx) => (
                <li
                  key={idx}
                  className="flex items-start gap-2 text-xs leading-relaxed text-ink-secondary"
                >
                  <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-secondary-text" />
                  <span>{caveat}</span>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>
    </div>
  );
}
