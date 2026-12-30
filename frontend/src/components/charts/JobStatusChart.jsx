import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { JOB_STATUS_META } from '@/utils/jobConstants';

function StatusTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="text-xs font-medium text-ink">{label}</p>
      <p className="font-metric mt-0.5 text-xs text-ink-secondary">
        Applications: <span className="font-semibold text-ink">{payload[0].value}</span>
      </p>
    </div>
  );
}

export function JobStatusChart({ distribution = [], height = 220 }) {
  const data = distribution.map((bucket) => ({
    name: JOB_STATUS_META[bucket.status]?.label || bucket.status,
    count: bucket.count,
  }));

  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 8, left: -24, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="rgb(var(--border-default))" />
          <XAxis
            dataKey="name"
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
          <Tooltip cursor={{ fill: 'rgb(var(--bg-subtle) / 0.4)' }} content={<StatusTooltip />} />
          <Bar
            dataKey="count"
            fill="rgb(var(--accent-primary))"
            radius={[4, 4, 0, 0]}
            maxBarSize={36}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
