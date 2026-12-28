import { Link } from 'react-router-dom';
import { ArrowRight, CheckCircle2 } from 'lucide-react';
import { Badge, Button, Card, EmptyState } from '@/components/ui';

export function ModulePlaceholderPage({
  icon: Icon,
  title,
  phase,
  summary,
  plannedFeatures = [],
}) {
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="mb-2 flex items-center gap-2">
            <Badge tone="secondary" dot>
              {phase}
            </Badge>
            <Badge tone="neutral">Shell Ready</Badge>
          </div>
          <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">{title}</h2>
          <p className="mt-1 max-w-2xl text-sm text-ink-secondary">{summary}</p>
        </div>

        <Link to="/design-system">
          <Button variant="secondary" size="sm" rightIcon={ArrowRight}>
            View Design System
          </Button>
        </Link>
      </div>

      <EmptyState
        icon={Icon}
        title={`${title} is scheduled for ${phase}`}
        description="This workspace route, navigation entry, and Midnight Slate shell are wired. Business logic and backend APIs will be added in its dedicated phase."
      />

      {plannedFeatures.length > 0 && (
        <Card>
          <h3 className="mb-3 font-heading text-sm font-semibold text-ink">
            Planned capabilities
          </h3>
          <ul className="grid gap-2 sm:grid-cols-2">
            {plannedFeatures.map((feature) => (
              <li
                key={feature}
                className="flex items-start gap-2 rounded-control border border-line bg-elevated/50 px-3 py-2 text-xs text-ink-secondary"
              >
                <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-accent-text" />
                <span>{feature}</span>
              </li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  );
}
