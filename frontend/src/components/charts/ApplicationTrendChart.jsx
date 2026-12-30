import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';

function TrendTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="font-metric text-xs font-medium text-ink">{label}</p>
      <p className="font-metric mt-0.5 text-xs text-ink-secondary">
        Submitted: <span className="font-semibold text-ink">{payload[0].value}</span>
      </p>
    </div>
  );
}

export function ApplicationTrendChart({ trend = [], height = 220 }) {
  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={trend} margin={{ top: 8, right: 8, left: -24, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="rgb(var(--border-default))" />
          <XAxis
            dataKey="period"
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
          <Tooltip cursor={{ fill: 'rgb(var(--bg-subtle) / 0.4)' }} content={<TrendTooltip />} />
          <Bar
            dataKey="count"
            fill="rgb(var(--accent-secondary))"
            radius={[4, 4, 0, 0]}
            maxBarSize={36}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
