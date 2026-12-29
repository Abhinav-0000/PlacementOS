import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  CalendarClock,
  CheckCircle2,
  Clock,
  ExternalLink,
  History,
  RefreshCw,
  RotateCcw,
  Sparkles,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  Select,
  Skeleton,
  StatCard,
  Tabs,
} from '@/components/ui';
import { RecordRevisionModal } from '@/components/domain/revision/RecordRevisionModal';
import {
  getDueRevisions,
  getRevisionHistory,
  getRevisionStats,
  getUpcomingRevisions,
} from '@/api/revisionsApi';
import { extractApiError } from '@/api/axiosClient';
import { useToast } from '@/hooks';
import { DIFFICULTY_META, isSafeHttpUrl } from '@/utils/dsaConstants';
import {
  RECALL_META,
  UPCOMING_DAY_OPTIONS,
  formatDateTime,
  formatScheduleDate,
} from '@/utils/revisionConstants';

function RevisionItemRow({ item, timeZone, badgeLabel, badgeTone, onReview }) {
  const diffMeta = DIFFICULTY_META[item.difficulty] || { label: item.difficulty, tone: 'neutral' };
  const safeLink = isSafeHttpUrl(item.problemUrl);

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 py-3.5 first:pt-1 last:pb-1">
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex flex-wrap items-center gap-2">
          <span className="truncate text-sm font-medium text-ink">{item.title}</span>
          {safeLink && (
            <a
              href={item.problemUrl}
              target="_blank"
              rel="noopener noreferrer"
              aria-label={`Open ${item.title}`}
              className="text-ink-secondary transition-colors hover:text-secondary-text"
            >
              <ExternalLink className="h-3.5 w-3.5" />
            </a>
          )}
          <Badge tone={diffMeta.tone} dot>
            {diffMeta.label}
          </Badge>
          {badgeLabel && <Badge tone={badgeTone}>{badgeLabel}</Badge>}
        </div>
        <div className="flex flex-wrap items-center gap-x-3 gap-y-0.5 text-xs text-ink-secondary">
          <span>{item.topic}</span>
          <span className="font-metric">
            {item.nextReviewAt
              ? `Next: ${formatScheduleDate(item.nextReviewAt, timeZone)}`
              : 'Not yet reviewed'}
          </span>
          {item.revisionCount > 0 && (
            <span className="font-metric">
              {item.currentIntervalDays}d interval · {item.revisionCount} review{item.revisionCount === 1 ? '' : 's'}
            </span>
          )}
        </div>
      </div>

      <Button variant="secondary" size="sm" leftIcon={RotateCcw} onClick={() => onReview(item)}>
        Review
      </Button>
    </div>
  );
}

export function RevisionsPage() {
  const { toast } = useToast();

  const [activeTab, setActiveTab] = useState('due');
  const [upcomingDays, setUpcomingDays] = useState('30');

  const [due, setDue] = useState({ timezone: 'Asia/Kolkata', overdue: [], dueToday: [], awaitingFirstReview: [] });
  const [upcoming, setUpcoming] = useState([]);
  const [history, setHistory] = useState([]);
  const [stats, setStats] = useState(null);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [activeProblem, setActiveProblem] = useState(null);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [dueData, upcomingData, historyData, statsData] = await Promise.all([
        getDueRevisions(),
        getUpcomingRevisions(Number(upcomingDays)),
        getRevisionHistory(),
        getRevisionStats(),
      ]);
      setDue(dueData);
      setUpcoming(upcomingData);
      setHistory(historyData);
      setStats(statsData);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load revision data.').message);
    } finally {
      setLoading(false);
    }
  }, [upcomingDays]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleRevisionCompleted = async (submission) => {
    toast({
      tone: 'success',
      title: `Next review in ${submission.newIntervalDays} ${submission.newIntervalDays === 1 ? 'day' : 'days'}`,
    });
    await loadAll();
  };

  const tz = stats?.timezone || due?.timezone || 'Asia/Kolkata';
  const totalDueBucketCount =
    (due.overdue?.length || 0) +
    (due.dueToday?.length || 0) +
    (due.awaitingFirstReview?.length || 0);

  return (
    <div className="space-y-6 pb-8">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <div className="mb-2 flex items-center gap-2">
            <Badge tone="secondary" dot>
              Timezone: {tz}
            </Badge>
          </div>
          <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">
            Adaptive Revision System
          </h2>
          <p className="mt-1 text-sm text-ink-secondary">
            Strengthen long-term recall with deterministic intervals tuned to your confidence and independence.
          </p>
        </div>
        <Link to="/dsa">
          <Button variant="secondary" size="sm">
            Go to DSA Tracker
          </Button>
        </Link>
      </div>

      {/* Live KPI row */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {loading ? (
          Array.from({ length: 4 }).map((_, idx) => (
            <Card key={idx} className="space-y-3 p-4">
              <Skeleton className="h-3 w-20" />
              <Skeleton className="h-7 w-12" />
              <Skeleton className="h-2.5 w-24" />
            </Card>
          ))
        ) : (
          <>
            <StatCard
              label="Due Today"
              value={stats?.dueTodayCount ?? 0}
              subtitle={`${stats?.awaitingFirstReviewCount ?? 0} awaiting first review`}
              icon={CalendarClock}
            />
            <StatCard
              label="Overdue"
              value={stats?.overdueCount ?? 0}
              deltaTone={(stats?.overdueCount ?? 0) > 0 ? 'negative' : 'positive'}
              subtitle="Scheduled before today"
              icon={Clock}
            />
            <StatCard
              label="Upcoming"
              value={stats?.upcomingCount ?? 0}
              subtitle="Scheduled after today"
              icon={Sparkles}
            />
            <StatCard
              label="Completed"
              value={stats?.completedTotal ?? 0}
              subtitle={`${stats?.completedToday ?? 0} today · ${stats?.independentRate ?? 0}% independent`}
              icon={CheckCircle2}
            />
          </>
        )}
      </div>

      {/* Error state */}
      {error && !loading && (
        <Card className="border-danger/35 bg-danger/10">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 text-sm text-danger">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={loadAll}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* Tabs */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Tabs
          activeTab={activeTab}
          onChange={setActiveTab}
          tabs={[
            { id: 'due', label: 'Due & Overdue', icon: RotateCcw, count: totalDueBucketCount },
            { id: 'upcoming', label: 'Upcoming', icon: CalendarClock, count: upcoming.length },
            { id: 'history', label: 'History', icon: History, count: history.length },
          ]}
        />

        {activeTab === 'upcoming' && (
          <div className="w-40">
            <Select
              aria-label="Upcoming window"
              value={upcomingDays}
              onChange={(e) => setUpcomingDays(e.target.value)}
              options={UPCOMING_DAY_OPTIONS}
            />
          </div>
        )}
      </div>

      {/* Tab Content */}
      {loading ? (
        <Card className="space-y-3">
          {Array.from({ length: 4 }).map((_, idx) => (
            <Skeleton key={idx} className="h-14 w-full" />
          ))}
        </Card>
      ) : activeTab === 'due' ? (
        totalDueBucketCount === 0 ? (
          <EmptyState
            icon={CheckCircle2}
            title="You're all caught up"
            description="No overdue, due-today, or unreviewed solved problems right now. Solve more problems in the DSA Tracker or check Upcoming revisions."
            action={
              <Link to="/dsa">
                <Button variant="secondary">Open DSA Tracker</Button>
              </Link>
            }
          />
        ) : (
          <div className="space-y-5">
            {due.overdue?.length > 0 && (
              <Card className="border-danger/30">
                <CardHeader
                  title="Overdue"
                  description="Problems scheduled before today — prioritize these first."
                  action={<Badge tone="danger" dot>{due.overdue.length} overdue</Badge>}
                />
                <div className="divide-y divide-line">
                  {due.overdue.map((item) => (
                    <RevisionItemRow
                      key={item.problemId}
                      item={item}
                      timeZone={tz}
                      badgeLabel="Overdue"
                      badgeTone="danger"
                      onReview={setActiveProblem}
                    />
                  ))}
                </div>
              </Card>
            )}

            {due.dueToday?.length > 0 && (
              <Card>
                <CardHeader
                  title="Due Today"
                  description="Scheduled for review today to keep recall sharp."
                  action={<Badge tone="warning" dot>{due.dueToday.length} due</Badge>}
                />
                <div className="divide-y divide-line">
                  {due.dueToday.map((item) => (
                    <RevisionItemRow
                      key={item.problemId}
                      item={item}
                      timeZone={tz}
                      badgeLabel="Due Today"
                      badgeTone="warning"
                      onReview={setActiveProblem}
                    />
                  ))}
                </div>
              </Card>
            )}

            {due.awaitingFirstReview?.length > 0 && (
              <Card>
                <CardHeader
                  title="Awaiting First Review"
                  description="Solved problems with no revision recorded yet — log your first check-in to start adaptive scheduling."
                  action={<Badge tone="secondary" dot>{due.awaitingFirstReview.length} solved</Badge>}
                />
                <div className="divide-y divide-line">
                  {due.awaitingFirstReview.map((item) => (
                    <RevisionItemRow
                      key={item.problemId}
                      item={item}
                      timeZone={tz}
                      badgeLabel="First Review"
                      badgeTone="secondary"
                      onReview={setActiveProblem}
                    />
                  ))}
                </div>
              </Card>
            )}
          </div>
        )
      ) : activeTab === 'upcoming' ? (
        upcoming.length === 0 ? (
          <EmptyState
            icon={CalendarClock}
            title="No upcoming revisions in this window"
            description="Complete a revision review to schedule future follow-ups automatically."
          />
        ) : (
          <Card>
            <CardHeader
              title="Upcoming Revisions"
              description={`Scheduled within the next ${upcomingDays} days.`}
            />
            <div className="divide-y divide-line">
              {upcoming.map((item) => (
                <RevisionItemRow
                  key={item.problemId}
                  item={item}
                  timeZone={tz}
                  badgeLabel={`${item.currentIntervalDays}d cycle`}
                  badgeTone="accent"
                  onReview={setActiveProblem}
                />
              ))}
            </div>
          </Card>
        )
      ) : history.length === 0 ? (
        <EmptyState
          icon={History}
          title="No revision history yet"
          description="Every revision you record will be preserved here with confidence, time taken, and scheduling rationale."
        />
      ) : (
        <div className="space-y-3">
          {history.map((entry) => {
            const recallMeta = RECALL_META[entry.recallResult] || { label: entry.recallResult, tone: 'neutral' };
            const diffMeta = DIFFICULTY_META[entry.problemDifficulty] || { label: entry.problemDifficulty, tone: 'neutral' };
            return (
              <Card key={entry.id} className="space-y-2.5 p-4">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-heading text-sm font-semibold text-ink">
                        {entry.problemTitle}
                      </span>
                      <Badge tone={diffMeta.tone}>{diffMeta.label}</Badge>
                      <Badge tone={recallMeta.tone} dot>
                        {recallMeta.label}
                      </Badge>
                    </div>
                    <p className="mt-0.5 text-xs text-ink-secondary">
                      {entry.problemTopic} ·{' '}
                      <span className="font-metric">{formatDateTime(entry.reviewedAt, tz)}</span>
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-2 font-metric text-xs text-ink-secondary">
                    <span>Conf {entry.confidence}/5</span>
                    <span>·</span>
                    <span>{entry.timeTakenMinutes}m</span>
                    <span>·</span>
                    <span>{entry.solvedIndependently ? 'Independent' : 'With hints'}</span>
                    <Badge tone="accent">
                      {entry.previousIntervalDays === 0 ? 'Initial' : `${entry.previousIntervalDays}d`} → {entry.newIntervalDays}d
                    </Badge>
                  </div>
                </div>

                <p className="rounded-control border border-line bg-elevated/50 px-3 py-2 text-xs text-ink-secondary">
                  {entry.explanation}
                </p>

                {entry.notes && (
                  <p className="whitespace-pre-wrap text-xs text-ink">{entry.notes}</p>
                )}
              </Card>
            );
          })}
        </div>
      )}

      <RecordRevisionModal
        open={Boolean(activeProblem)}
        onClose={() => setActiveProblem(null)}
        problem={activeProblem}
        timeZone={tz}
        onCompleted={handleRevisionCompleted}
      />
    </div>
  );
}
