import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';

function TopicTooltip({ active, payload, label }) {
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

export function TopicProgressChart({ topics = [], height = 220 }) {
  const topTopics = topics.slice(0, 7).map((item) => ({
    topic: item.topic.length > 14 ? `${item.topic.slice(0, 12)}…` : item.topic,
    Solved: item.solved,
    Remaining: Math.max(0, item.total - item.solved),
  }));

  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={topTopics} margin={{ top: 8, right: 8, left: -22, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="rgb(var(--border-default))" />
          <XAxis
            dataKey="topic"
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
          <Tooltip cursor={{ fill: 'rgb(var(--bg-subtle) / 0.4)' }} content={<TopicTooltip />} />
          <Bar
            dataKey="Solved"
            stackId="a"
            fill="rgb(var(--accent-primary))"
            radius={[0, 0, 0, 0]}
            maxBarSize={30}
          />
          <Bar
            dataKey="Remaining"
            stackId="a"
            fill="rgb(var(--accent-secondary) / 0.45)"
            radius={[4, 4, 0, 0]}
            maxBarSize={30}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
