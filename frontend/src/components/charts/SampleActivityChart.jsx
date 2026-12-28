import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';

const DEMO_SERIES = [
  { day: 'Mon', solved: 3, revised: 2 },
  { day: 'Tue', solved: 2, revised: 4 },
  { day: 'Wed', solved: 4, revised: 1 },
  { day: 'Thu', solved: 1, revised: 3 },
  { day: 'Fri', solved: 3, revised: 3 },
  { day: 'Sat', solved: 5, revised: 2 },
  { day: 'Sun', solved: 2, revised: 5 },
];

function ChartTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="mb-1 text-xs font-medium text-ink">{label}</p>
      {payload.map((entry) => (
        <div key={entry.dataKey} className="flex items-center justify-between gap-4 text-xs">
          <span className="flex items-center gap-1.5 text-ink-secondary">
            <span
              className="h-2 w-2 rounded-full"
              style={{ backgroundColor: entry.color }}
            />
            {entry.name}
          </span>
          <span className="font-metric font-medium text-ink">{entry.value}</span>
        </div>
      ))}
    </div>
  );
}

/**
 * Midnight Slate styled Recharts bar chart wrapper (used in the Design System showcase).
 */
export function SampleActivityChart({ data = DEMO_SERIES, height = 220 }) {
  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} barGap={4} margin={{ top: 8, right: 4, left: -24, bottom: 0 }}>
          <CartesianGrid
            strokeDasharray="3 3"
            vertical={false}
            stroke="rgb(var(--border-default))"
          />
          <XAxis
            dataKey="day"
            axisLine={false}
            tickLine={false}
            tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
          />
          <YAxis
            axisLine={false}
            tickLine={false}
            allowDecimals={false}
            tick={{ fill: 'rgb(var(--text-secondary))', fontSize: 11 }}
          />
          <Tooltip
            cursor={{ fill: 'rgb(var(--bg-subtle) / 0.45)' }}
            content={<ChartTooltip />}
          />
          <Bar
            dataKey="solved"
            name="Solved"
            fill="rgb(var(--accent-primary))"
            radius={[4, 4, 0, 0]}
            maxBarSize={22}
          />
          <Bar
            dataKey="revised"
            name="Revised"
            fill="rgb(var(--accent-secondary))"
            radius={[4, 4, 0, 0]}
            maxBarSize={22}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
