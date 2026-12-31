import { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Code2,
  FileText,
  Info,
  RotateCcw,
  Search,
  ShieldCheck,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  Input,
  Skeleton,
  StatCard,
} from '@/components/ui';
import {
  CONFIDENCE_META,
  getCategoryLabel,
  getProficiencyMeta,
} from '@/utils/careerConstants';
import { cn } from '@/utils/cn';

const CONF_FILTERS = [
  { id: 'ALL', label: 'All' },
  { id: 'HIGH', label: 'High' },
  { id: 'MEDIUM', label: 'Medium' },
  { id: 'LOW', label: 'Low' },
  { id: 'NONE', label: 'None' },
  { id: 'RESUME', label: 'Resume Mentioned' },
];

export function EvidenceBreakdownPanel({
  evidence = null,
  roleDetail = null,
  loading = false,
  error = '',
  onRetry,
}) {
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState('ALL');
  const [showRoleOnly, setShowRoleOnly] = useState(true);

  const skillMetaBySlug = useMemo(() => {
    const map = new Map();
    (roleDetail?.skills || []).forEach((s) => map.set(s.slug, s));
    return map;
  }, [roleDetail?.skills]);

  const rows = useMemo(() => {
    const bySlug = evidence?.skillsBySlug || {};
    const query = search.trim().toLowerCase();

    return Object.values(bySlug)
      .filter((row) => {
        if (showRoleOnly && skillMetaBySlug.size > 0 && !skillMetaBySlug.has(row.skillSlug)) {
          return false;
        }
        if (filter === 'RESUME' && !row.mentionedInResume) return false;
        if (filter !== 'ALL' && filter !== 'RESUME' && row.confidence !== filter) {
          return false;
        }
        if (!query) return true;
        const name = skillMetaBySlug.get(row.skillSlug)?.name || row.skillSlug;
        return (
          name.toLowerCase().includes(query) ||
          row.skillSlug.toLowerCase().includes(query) ||
          (row.explanation || '').toLowerCase().includes(query)
        );
      })
      .sort((a, b) => {
        if (b.verifiedEvidenceScore !== a.verifiedEvidenceScore) {
          return b.verifiedEvidenceScore - a.verifiedEvidenceScore;
        }
        if (b.estimatedLevel !== a.estimatedLevel) {
          return b.estimatedLevel - a.estimatedLevel;
        }
        return a.skillSlug.localeCompare(b.skillSlug);
      });
  }, [evidence?.skillsBySlug, skillMetaBySlug, search, filter, showRoleOnly]);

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
              <p className="text-sm font-medium text-ink">Failed to load evidence breakdown</p>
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

  if (!evidence) {
    return (
      <EmptyState
        icon={ShieldCheck}
        title="No evidence summary available"
        description="Select a career role to inspect how your DSA problems, revisions, self-assessments, and resume mentions combine."
      />
    );
  }

  return (
    <div className="space-y-5">
      {/* Anti-Inflation Notice */}
      <div className="flex items-start gap-3 rounded-card border border-secondary/35 bg-secondary/10 px-4 py-3 text-xs leading-relaxed text-ink">
        <Info className="mt-0.5 h-4 w-4 shrink-0 text-secondary-text" />
        <p>
          <strong>Resume mentions do not establish verified proficiency.</strong> Skills found
          only in an uploaded PDF resume contribute <strong>0 proficiency points</strong> and{' '}
          <strong>NONE confidence</strong>. Verified proficiency comes strictly from solved
          algorithmic/topic evidence and retention metrics; self-assessments stay clearly
          separated at LOW confidence until backed by verified proof.
        </p>
      </div>

      {/* Signal Summary Cards */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Algorithmic DSA Solved"
          value={evidence.dsaSolvedTotal}
          icon={Code2}
          subtitle={`E ${evidence.easySolved} · M ${evidence.mediumSolved} · H ${evidence.hardSolved} (${evidence.dsaWeightedPoints} pts)`}
        />
        <StatCard
          label="Revision Recall"
          value={`${evidence.independentRecallRate}%`}
          icon={RotateCcw}
          subtitle={
            evidence.totalRevisions > 0
              ? `${evidence.totalRevisions} reviews · avg conf ${evidence.averageRevisionConfidence}/5`
              : 'No solved-problem revisions yet'
          }
        />
        <StatCard
          label="Parsed Resume"
          value={evidence.hasParsedResume ? 'Available' : 'None'}
          icon={FileText}
          subtitle={
            evidence.hasParsedResume
              ? 'Latest parsed PDF checked for mentions'
              : 'Upload a PDF in Resume Analyzer'
          }
        />
        <StatCard
          label="Resume JD Analyses"
          value={evidence.resumeAnalysesCount}
          icon={ShieldCheck}
          subtitle={
            evidence.resumeAnalysesCount > 0
              ? `Avg JD overlap ${evidence.averageResumeJdMatchScore}%`
              : 'No JD comparisons saved yet'
          }
        />
      </div>

      {/* Skill Evidence Table */}
      <Card>
        <CardHeader
          title="Per-Skill Evidence Comparison"
          description="Transparent breakdown distinguishing self-assessed level, verified evidence, estimated level, confidence, and resume mentions."
          action={
            skillMetaBySlug.size > 0 && (
              <Button
                type="button"
                variant="ghost"
                size="sm"
                onClick={() => setShowRoleOnly((prev) => !prev)}
              >
                {showRoleOnly ? 'Show All 55 Skills' : `Only ${roleDetail.name}`}
              </Button>
            )
          }
        />

        <div className="mb-4 flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap gap-1.5">
            {CONF_FILTERS.map((item) => {
              const active = filter === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setFilter(item.id)}
                  className={cn(
                    'rounded-full border px-2.5 py-1 text-[11px] font-medium transition-colors duration-150',
                    active
                      ? 'border-accent/50 bg-accent/15 text-accent-text'
                      : 'border-line bg-elevated text-ink-secondary hover:border-line-strong hover:text-ink'
                  )}
                >
                  {item.label}
                </button>
              );
            })}
          </div>

          <div className="w-full lg:w-64">
            <Input
              leftIcon={Search}
              placeholder="Search skills..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              aria-label="Search skill evidence"
            />
          </div>
        </div>

        {rows.length === 0 ? (
          <EmptyState
            icon={ShieldCheck}
            title="No matching skills"
            description="Adjust your search or confidence filter to view skill evidence."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[760px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-line text-[11px] uppercase tracking-wider text-ink-secondary">
                  <th className="py-2.5 pr-3 font-medium">Skill</th>
                  <th className="px-3 py-2.5 font-medium">Self-Assessed</th>
                  <th className="px-3 py-2.5 font-medium">Verified</th>
                  <th className="px-3 py-2.5 font-medium">Estimated</th>
                  <th className="px-3 py-2.5 font-medium">Confidence</th>
                  <th className="px-3 py-2.5 font-medium">Resume</th>
                  <th className="py-2.5 pl-3 font-medium">Sources & Explanation</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {rows.map((row) => {
                  const meta = skillMetaBySlug.get(row.skillSlug);
                  const confMeta = CONFIDENCE_META[row.confidence] || CONFIDENCE_META.NONE;
                  return (
                    <tr
                      key={row.skillSlug}
                      className="align-top transition-colors hover:bg-elevated/50"
                    >
                      <td className="py-3 pr-3">
                        <p className="font-medium text-ink">{meta?.name || row.skillSlug}</p>
                        <p className="mt-0.5 text-[11px] text-ink-secondary">
                          {meta ? getCategoryLabel(meta.category) : row.skillSlug}
                        </p>
                      </td>
                      <td className="px-3 py-3 font-metric text-ink">
                        {row.selfAssessedLevel}/4
                        <span className="block font-sans text-[11px] text-ink-secondary">
                          {getProficiencyMeta(row.selfAssessedLevel).label}
                        </span>
                      </td>
                      <td className="px-3 py-3 font-metric text-ink">
                        {row.verifiedEvidenceLevel}/4
                        <span className="block text-[11px] text-ink-secondary">
                          {row.verifiedEvidenceScore.toFixed(1)} pts
                        </span>
                      </td>
                      <td className="px-3 py-3 font-metric font-semibold text-ink">
                        {row.estimatedLevel}/4
                        <span className="block font-sans text-[11px] font-normal text-ink-secondary">
                          {getProficiencyMeta(row.estimatedLevel).label}
                        </span>
                      </td>
                      <td className="px-3 py-3">
                        <Badge tone={confMeta.tone}>{confMeta.shortLabel}</Badge>
                      </td>
                      <td className="px-3 py-3">
                        {row.mentionedInResume ? (
                          <Badge tone="neutral">
                            <FileText className="h-3 w-3" />
                            Mentioned
                          </Badge>
                        ) : (
                          <span className="text-ink-secondary">—</span>
                        )}
                      </td>
                      <td className="max-w-xs py-3 pl-3">
                        <p className="leading-relaxed text-ink-secondary">{row.explanation}</p>
                        {(row.sources || []).length > 0 && (
                          <div className="mt-1.5 flex flex-wrap gap-1">
                            {row.sources.map((src, idx) => (
                              <span
                                key={idx}
                                className="rounded border border-line bg-elevated px-1.5 py-0.5 font-metric text-[10px] text-ink-secondary"
                              >
                                {src}
                              </span>
                            ))}
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}
