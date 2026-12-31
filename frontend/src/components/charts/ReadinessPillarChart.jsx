import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';

function PillarTooltip({ active, payload }) {
  if (!active || !payload?.length) return null;
  const item = payload[0].payload;
  return (
    <div className="max-w-xs rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="text-xs font-semibold text-ink">{item.label}</p>
      <div className="mt-1 space-y-0.5 font-metric text-[11px] text-ink-secondary">
        <p>
          Score: <span className="font-semibold text-ink">{item.score.toFixed(1)} / 100</span>
        </p>
        <p>
          Weight: <span className="text-ink">{item.weightPercent}%</span>
        </p>
        <p>
          Contribution: <span className="text-accent-text">{item.weightedContribution.toFixed(1)} pts</span>
        </p>
      </div>
    </div>
  );
}

export function ReadinessPillarChart({ pillars = [], height = 240 }) {
  if (!pillars.length) return null;

  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart
          data={pillars}
          layout="vertical"
          margin={{ top: 4, right: 18, left: 8, bottom: 4 }}
        >
          <CartesianGrid strokeDasharray="3 3" horizontal={false} stroke="rgb(var(--border-default))" />
          <XAxis
            type="number"
            domain={[0, 100]}
            axisLine={false}
            tickLine={false}
            tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
          />
          <YAxis
            type="category"
            dataKey="label"
            width={132}
            axisLine={false}
            tickLine={false}
            tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
          />
          <Tooltip cursor={{ fill: 'rgb(var(--bg-subtle) / 0.35)' }} content={<PillarTooltip />} />
          <Bar
            dataKey="score"
            fill="rgb(var(--accent-primary))"
            radius={[0, 4, 4, 0]}
            maxBarSize={22}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
