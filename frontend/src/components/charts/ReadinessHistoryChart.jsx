import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { formatDateTime } from '@/utils/revisionConstants';

function formatAxisDate(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short' });
}

function HistoryTooltip({ active, payload }) {
  if (!active || !payload?.length) return null;
  const item = payload[0].payload;
  return (
    <div className="rounded-control border border-line-strong bg-elevated px-3 py-2 shadow-surface">
      <p className="text-xs font-semibold text-ink">{item.roleName}</p>
      <p className="font-metric mt-0.5 text-xs text-accent-text">
        Overall: <span className="font-semibold text-ink">{item.overallScore.toFixed(1)}</span> / 100
      </p>
      <p className="mt-0.5 text-[11px] text-ink-secondary">
        {formatDateTime(item.calculatedAt)} · {item.formulaVersion}
      </p>
    </div>
  );
}

export function ReadinessHistoryChart({ snapshots = [], height = 240 }) {
  // Backend returns snapshots newest-first (DESC); reverse a copy for chronological left-to-right axis
  const chartData = [...snapshots].reverse().map((s, idx) => ({
    ...s,
    label: formatAxisDate(s.calculatedAt) || `#${idx + 1}`,
  }));

  if (chartData.length < 2) return null;

  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={chartData} margin={{ top: 10, right: 16, left: -16, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="rgb(var(--border-default))" />
          <XAxis
            dataKey="label"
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
          <Tooltip content={<HistoryTooltip />} />
          <Line
            type="monotone"
            dataKey="overallScore"
            stroke="rgb(var(--accent-primary))"
            strokeWidth={2}
            dot={{ r: 4, fill: 'rgb(var(--accent-primary))', strokeWidth: 0 }}
            activeDot={{ r: 6 }}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
