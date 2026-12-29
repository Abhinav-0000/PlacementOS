import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';

function DifficultyTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="mb-1 text-xs font-medium text-ink">{label}</p>
      {payload.map((entry) => (
        <div key={entry.dataKey} className="flex items-center justify-between gap-4 text-xs">
          <span className="flex items-center gap-1.5 text-ink-secondary">
            <span className="h-2 w-2 rounded-full" style={{ backgroundColor: entry.color }} />
            {entry.name}
          </span>
          <span className="font-metric font-medium text-ink">{entry.value}</span>
        </div>
      ))}
    </div>
  );
}

const LABELS = {
  EASY: 'Easy',
  MEDIUM: 'Medium',
  HARD: 'Hard',
};

export function DifficultyChart({ distribution = [], height = 220 }) {
  const chartData = distribution.map((bucket) => ({
    name: LABELS[bucket.difficulty] || bucket.difficulty,
    Solved: bucket.solved,
    Total: bucket.total,
  }));

  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={chartData} barGap={6} margin={{ top: 8, right: 8, left: -22, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="rgb(var(--border-default))" />
          <XAxis
            dataKey="name"
            axisLine={false}
            tickLine={false}
            tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 12 }}
          />
          <YAxis
            axisLine={false}
            tickLine={false}
            allowDecimals={false}
            tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
          />
          <Tooltip cursor={{ fill: 'rgb(var(--bg-subtle) / 0.4)' }} content={<DifficultyTooltip />} />
          <Bar
            dataKey="Total"
            fill="rgb(var(--accent-secondary))"
            radius={[4, 4, 0, 0]}
            maxBarSize={32}
          />
          <Bar
            dataKey="Solved"
            fill="rgb(var(--accent-primary))"
            radius={[4, 4, 0, 0]}
            maxBarSize={32}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
