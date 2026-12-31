import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { AlertTriangle, Eye, Layers } from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  Skeleton,
} from '@/components/ui';

function CompareTooltip({ active, payload }) {
  if (!active || !payload?.length) return null;
  const item = payload[0].payload;
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="text-xs font-semibold text-ink">{item.roleName}</p>
      <p className="font-metric mt-0.5 text-xs text-accent-text">
        Overall: <span className="font-semibold text-ink">{item.overallScore.toFixed(1)}</span> / 100
      </p>
      <p className="mt-0.5 font-metric text-[11px] text-ink-secondary">
        Tech {item.technicalSkillScore.toFixed(1)} · Core {item.coreSkillCoverage.toFixed(1)} · DSA{' '}
        {item.dsaScore.toFixed(1)}
      </p>
    </div>
  );
}

export function RoleComparisonPanel({
  comparisons = [],
  activeRoleId = null,
  targetRoleId = null,
  loading = false,
  error = '',
  onRetry,
  onInspectRole,
}) {
  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-64 w-full" />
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
              <p className="text-sm font-medium text-ink">Failed to load role comparison</p>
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

  if (!comparisons.length) {
    return (
      <EmptyState
        icon={Layers}
        title="No role comparisons available"
        description="Backend comparison returned no career roles."
      />
    );
  }

  const sorted = [...comparisons].sort((a, b) => b.overallScore - a.overallScore);

  return (
    <div className="space-y-5">
      <Card>
        <CardHeader
          title="Overall Readiness Across Roles"
          description="Exact backend readiness scores computed with each role's own pillar weights and required skills."
        />
        <div style={{ width: '100%', height: 260 }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={sorted} margin={{ top: 10, right: 16, left: -16, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="rgb(var(--border-default))" />
              <XAxis
                dataKey="roleName"
                axisLine={false}
                tickLine={false}
                tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
              />
              <YAxis
                domain={[0, 100]}
                axisLine={false}
                tickLine={false}
                tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
              />
              <Tooltip cursor={{ fill: 'rgb(var(--bg-subtle) / 0.35)' }} content={<CompareTooltip />} />
              <Bar
                dataKey="overallScore"
                fill="rgb(var(--accent-secondary))"
                radius={[4, 4, 0, 0]}
                maxBarSize={48}
              />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </Card>

      <Card>
        <CardHeader
          title="Role-by-Role Pillar Matrix"
          description="Scores are returned directly by /api/v1/career/readiness/compare — never recalculated in the browser."
        />
        <div className="overflow-x-auto">
          <table className="w-full min-w-[820px] border-collapse text-left text-xs">
            <thead>
              <tr className="border-b border-line text-[11px] uppercase tracking-wider text-ink-secondary">
                <th className="py-2.5 pr-3 font-medium">Role</th>
                <th className="px-2.5 py-2.5 text-right font-medium">Overall</th>
                <th className="px-2.5 py-2.5 text-right font-medium">Tech</th>
                <th className="px-2.5 py-2.5 text-right font-medium">Core</th>
                <th className="px-2.5 py-2.5 text-right font-medium">DSA</th>
                <th className="px-2.5 py-2.5 text-right font-medium">Revision</th>
                <th className="px-2.5 py-2.5 text-right font-medium">Resume</th>
                <th className="px-3 py-2.5 font-medium">Top Missing Skills</th>
                <th className="py-2.5 pl-2 text-right font-medium">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-line">
              {sorted.map((role) => {
                const isTarget = role.roleId === targetRoleId;
                const isActive = role.roleId === activeRoleId;
                return (
                  <tr
                    key={role.roleId}
                    className="align-top transition-colors hover:bg-elevated/50"
                  >
                    <td className="py-3 pr-3">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="font-medium text-ink">{role.roleName}</span>
                        {isTarget && (
                          <Badge tone="success" dot>
                            Target
                          </Badge>
                        )}
                      </div>
                      <p className="mt-0.5 text-[11px] text-ink-secondary">
                        Formula {role.formulaVersion} · Roadmap {role.roadmapCompletionScore.toFixed(1)}%
                      </p>
                    </td>
                    <td className="px-2.5 py-3 text-right font-metric font-semibold text-ink">
                      {role.overallScore.toFixed(1)}
                    </td>
                    <td className="px-2.5 py-3 text-right font-metric text-ink-secondary">
                      {role.technicalSkillScore.toFixed(1)}
                    </td>
                    <td className="px-2.5 py-3 text-right font-metric text-ink-secondary">
                      {role.coreSkillCoverage.toFixed(1)}
                    </td>
                    <td className="px-2.5 py-3 text-right font-metric text-ink-secondary">
                      {role.dsaScore.toFixed(1)}
                    </td>
                    <td className="px-2.5 py-3 text-right font-metric text-ink-secondary">
                      {role.revisionScore.toFixed(1)}
                    </td>
                    <td className="px-2.5 py-3 text-right font-metric text-ink-secondary">
                      {role.resumeScore.toFixed(1)}
                    </td>
                    <td className="max-w-xs px-3 py-3">
                      {(role.importantMissingSkills || []).length === 0 ? (
                        <span className="text-success">All core/important met</span>
                      ) : (
                        <div className="flex flex-wrap gap-1">
                          {role.importantMissingSkills.slice(0, 4).map((skill) => (
                            <Badge key={skill} tone="neutral">
                              {skill}
                            </Badge>
                          ))}
                          {role.importantMissingSkills.length > 4 && (
                            <span className="text-[11px] text-ink-secondary">
                              +{role.importantMissingSkills.length - 4} more
                            </span>
                          )}
                        </div>
                      )}
                    </td>
                    <td className="py-3 pl-2 text-right">
                      <Button
                        size="sm"
                        variant={isActive ? 'secondary' : 'ghost'}
                        leftIcon={Eye}
                        onClick={() => onInspectRole(role.roleId)}
                      >
                        {isActive ? 'Viewing' : 'Inspect'}
                      </Button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </Card>

      {/* Compact Pillar Explanations per Role */}
      <div className="grid gap-4 md:grid-cols-2">
        {sorted.map((role) => (
          <Card key={role.roleId} className="p-4">
            <div className="mb-2 flex items-center justify-between gap-2">
              <h4 className="font-heading text-xs font-semibold text-ink">{role.roleName}</h4>
              <span className="font-metric text-xs text-accent-text">
                {role.overallScore.toFixed(1)} / 100
              </span>
            </div>
            <div className="flex flex-wrap gap-1.5 text-[11px] text-ink-secondary">
              {(role.pillars || []).map((p) => (
                <span
                  key={p.key}
                  title={p.explanation}
                  className="rounded border border-line bg-elevated px-2 py-0.5 font-metric"
                >
                  {p.label}: {p.weightPercent}%
                </span>
              ))}
            </div>
            {(role.recommendations || [])[0] && (
              <p className="mt-2.5 text-[11px] leading-relaxed text-ink-secondary">
                {role.recommendations[0]}
              </p>
            )}
          </Card>
        ))}
      </div>
    </div>
  );
}
