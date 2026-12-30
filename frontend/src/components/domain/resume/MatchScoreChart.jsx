import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';

function getScoreColor(score) {
  if (score >= 75) return 'rgb(var(--status-success))';
  if (score >= 45) return 'rgb(var(--status-warning))';
  return 'rgb(var(--status-error))';
}

function ScoreTooltip({ active, payload }) {
  if (!active || !payload?.length) return null;
  const entry = payload[0];
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-2.5 py-1.5 text-xs shadow-surface">
      <span className="text-ink-secondary">{entry.name}: </span>
      <span className="font-metric font-medium text-ink">{entry.value}%</span>
    </div>
  );
}

export function MatchScoreChart({ score = 0, size = 156 }) {
  const numeric = Number.isFinite(Number(score)) ? Number(score) : 0;
  const clamped = Math.max(0, Math.min(100, Math.round(numeric * 10) / 10));
  const remaining = Math.max(0, Math.round((100 - clamped) * 10) / 10);
  const fill = getScoreColor(clamped);

  const data = [
    { name: 'Skill Match', value: clamped },
    { name: 'Gap', value: remaining },
  ];

  return (
    <div
      className="relative flex shrink-0 items-center justify-center"
      style={{ width: size, height: size }}
    >
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={data}
            dataKey="value"
            nameKey="name"
            innerRadius="70%"
            outerRadius="92%"
            startAngle={90}
            endAngle={-270}
            stroke="none"
            isAnimationActive={false}
          >
            <Cell fill={fill} />
            <Cell fill="rgb(var(--bg-subtle))" />
          </Pie>
          <Tooltip content={<ScoreTooltip />} />
        </PieChart>
      </ResponsiveContainer>
      <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
        <span className="font-metric text-2xl font-semibold tracking-tight text-ink">
          {Math.round(clamped)}%
        </span>
        <span className="text-[10px] font-medium uppercase tracking-wide text-ink-secondary">
          Overlap
        </span>
      </div>
    </div>
  );
}
