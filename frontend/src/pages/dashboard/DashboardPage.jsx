import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Plus,
  ArrowRight,
  Code2,
  CheckCircle2,
  Flame,
  Clock,
  AlertCircle,
  RefreshCw,
  RotateCcw,
  Briefcase,
  FileText,
  Gauge,
  Target,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  ProgressBar,
  Skeleton,
  StatCard,
} from '@/components/ui';
import { DifficultyChart } from '@/components/charts/DifficultyChart';
import { TopicProgressChart } from '@/components/charts/TopicProgressChart';
import { ProblemFormModal } from '@/components/domain/dsa/ProblemFormModal';
import { createProblem, getProblemStats } from '@/api/problemsApi';
import { getRevisionStats } from '@/api/revisionsApi';
import { getJobAnalytics } from '@/api/jobsApi';
import { getResumeStats } from '@/api/resumesApi';
import { getCareerReadiness } from '@/api/careerApi';
import { extractApiError } from '@/api/axiosClient';
import { useAuth, useToast } from '@/hooks';
import {
  DIFFICULTY_META,
  STATUS_META,
  formatLongDate,
  formatShortDate,
} from '@/utils/dsaConstants';

const QUICK_NAV = [
  { to: '/dsa', label: 'DSA Tracker', description: 'Browse & filter your problems', icon: Code2 },
  { to: '/revisions', label: 'Revisions', description: 'Adaptive spaced repetition', icon: RotateCcw },
  { to: '/jobs', label: 'Job Applications', description: 'Track roles, rounds & timelines', icon: Briefcase },
  { to: '/resumes', label: 'Resume Analyzer', description: 'Parse PDFs & match JDs', icon: FileText },
  { to: '/skill-gap', label: 'Skill Gap', description: 'Assess skills & build roadmaps', icon: Target },
  { to: '/readiness', label: 'Career Readiness', description: 'Role scores, compare & history', icon: Gauge },
];

export function DashboardPage() {
  const { user } = useAuth();
  const { toast } = useToast();

  const [stats, setStats] = useState(null);
  const [revisionStats, setRevisionStats] = useState(null);
  const [jobStats, setJobStats] = useState(null);
  const [resumeStats, setResumeStats] = useState(null);
  const [readiness, setReadiness] = useState(null);
  const [readinessMissingProfile, setReadinessMissingProfile] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [addModalOpen, setAddModalOpen] = useState(false);

  const loadStats = useCallback(async () => {
    setLoading(true);
    setError('');
    const [problemResult, revisionResult, jobResult, resumeResult, readinessResult] =
      await Promise.allSettled([
        getProblemStats(),
        getRevisionStats(),
        getJobAnalytics(),
        getResumeStats(),
        getCareerReadiness(),
      ]);

    if (problemResult.status === 'fulfilled') {
      setStats(problemResult.value);
    } else {
      setError(extractApiError(problemResult.reason, 'Failed to load dashboard statistics.').message);
    }

    if (revisionResult.status === 'fulfilled') {
      setRevisionStats(revisionResult.value);
    }

    if (jobResult.status === 'fulfilled') {
      setJobStats(jobResult.value);
    } else {
      setJobStats(null);
    }

    if (resumeResult.status === 'fulfilled') {
      setResumeStats(resumeResult.value);
    } else {
      setResumeStats(null);
    }

    if (readinessResult.status === 'fulfilled') {
      setReadiness(readinessResult.value);
      setReadinessMissingProfile(false);
    } else {
      const apiErr = extractApiError(readinessResult.reason);
      setReadiness(null);
      setReadinessMissingProfile(
        apiErr.status === 404 && apiErr.errorCode === 'PROFILE_NOT_FOUND'
      );
    }

    setLoading(false);
  }, []);

  useEffect(() => {
    loadStats();
  }, [loadStats]);

  const handleAddProblem = async (payload) => {
    await createProblem(payload);
    toast({ tone: 'success', title: 'Problem added to tracker' });
    await loadStats();
  };

  const firstName = user?.fullName?.split(' ')[0] || 'there';
  const solvePct = stats?.totalProblems
    ? Math.round((stats.totalSolved / stats.totalProblems) * 100)
    : 0;

  return (
    <div className="space-y-6 pb-8">
      {/* Welcome header */}
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <p className="font-metric text-xs text-ink-secondary">{formatLongDate()}</p>
          <h2 className="mt-1 font-heading text-2xl font-semibold tracking-tight text-ink">
            Welcome back, {firstName}
          </h2>
          <p className="mt-1 text-sm text-ink-secondary">
            Consistency beats cramming. Log what you actually solve today.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Link to="/dsa">
            <Button variant="secondary" size="sm" rightIcon={ArrowRight}>
              View all problems
            </Button>
          </Link>
          <Button size="sm" leftIcon={Plus} onClick={() => setAddModalOpen(true)}>
            Add problem
          </Button>
        </div>
      </div>

      {/* Error state */}
      {error && !loading && (
        <Card className="border-danger/35 bg-danger/10">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 text-sm text-danger">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={loadStats}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* Preparation KPI row */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        {loading ? (
          Array.from({ length: 5 }).map((_, idx) => (
            <Card key={idx} className="space-y-3 p-4">
              <Skeleton className="h-3 w-20" />
              <Skeleton className="h-7 w-12" />
              <Skeleton className="h-2.5 w-24" />
            </Card>
          ))
        ) : (
          <>
            <StatCard
              label="Total Solved"
              value={stats?.totalSolved ?? 0}
              subtitle={`${stats?.totalProblems ?? 0} tracked overall`}
              icon={CheckCircle2}
            />
            <StatCard
              label="Easy Solved"
              value={stats?.easySolved ?? 0}
              deltaTone="positive"
              subtitle="Warm-up & foundations"
            />
            <StatCard
              label="Medium Solved"
              value={stats?.mediumSolved ?? 0}
              deltaTone="warning"
              subtitle="Core interview range"
            />
            <StatCard
              label="Hard Solved"
              value={stats?.hardSolved ?? 0}
              deltaTone="negative"
              subtitle="Stretch & optimization"
              icon={Flame}
            />
            <StatCard
              label="Attempted"
              value={stats?.attempted ?? 0}
              subtitle={`${stats?.notStarted ?? 0} not started`}
              icon={Clock}
            />
          </>
        )}
      </div>

      {/* Visualizations */}
      {!loading && stats && stats.totalProblems === 0 ? (
        <EmptyState
          icon={Code2}
          title="No DSA problems tracked yet"
          description="Your difficulty breakdown, topic-wise progress, and recent activity will appear here as soon as you log your first problem."
          action={
            <Button leftIcon={Plus} onClick={() => setAddModalOpen(true)}>
              Add your first problem
            </Button>
          }
        />
      ) : (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader
              title="Difficulty Distribution"
              description="Tracked vs. solved problems by difficulty level."
              action={
                !loading && (
                  <Badge tone="accent">{solvePct}% solved</Badge>
                )
              }
            />
            {loading ? (
              <Skeleton className="h-[220px] w-full" />
            ) : (
              <DifficultyChart distribution={stats?.difficultyDistribution || []} />
            )}
          </Card>

          <Card>
            <CardHeader
              title="Topic-wise Progress"
              description="Solved vs. remaining across your most active topics."
            />
            {loading ? (
              <Skeleton className="h-[220px] w-full" />
            ) : (
              <TopicProgressChart topics={stats?.topicProgress || []} />
            )}
          </Card>
        </div>
      )}

      {/* Lower grid: Recent Activity + Topic list / Quick Actions */}
      <div className="grid gap-6 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader
            title="Recent DSA Activity"
            description="Your most recently updated problems."
            action={
              <Link
                to="/dsa"
                className="text-xs font-medium text-accent-text hover:underline"
              >
                Open tracker
              </Link>
            }
          />
          {loading ? (
            <div className="space-y-3">
              {Array.from({ length: 4 }).map((_, idx) => (
                <Skeleton key={idx} className="h-12 w-full" />
              ))}
            </div>
          ) : !stats?.recentActivity?.length ? (
            <p className="rounded-control border border-dashed border-line-strong px-4 py-8 text-center text-xs text-ink-secondary">
              No recent activity yet. Add or update a problem to see your timeline here.
            </p>
          ) : (
            <div className="divide-y divide-line">
              {stats.recentActivity.map((item) => {
                const diffMeta = DIFFICULTY_META[item.difficulty] || { label: item.difficulty, tone: 'neutral' };
                const statusMeta = STATUS_META[item.status] || { label: item.status, tone: 'neutral' };
                return (
                  <Link
                    key={item.id}
                    to="/dsa"
                    className="flex flex-wrap items-center justify-between gap-3 py-3 transition-colors hover:bg-elevated/40 sm:px-2 sm:-mx-2 sm:rounded-control"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-ink">{item.title}</p>
                      <p className="text-xs text-ink-secondary">
                        {item.topic} ·{' '}
                        <span className="font-metric">
                          {item.dateSolved ? `Solved ${formatShortDate(item.dateSolved)}` : `Updated ${formatShortDate(item.updatedAt)}`}
                        </span>
                      </p>
                    </div>
                    <div className="flex shrink-0 items-center gap-2">
                      <Badge tone={diffMeta.tone}>{diffMeta.label}</Badge>
                      <Badge tone={statusMeta.tone} dot>
                        {statusMeta.label}
                      </Badge>
                    </div>
                  </Link>
                );
              })}
            </div>
          )}
        </Card>

        <div className="space-y-6">
          <Card>
            <CardHeader
              title="Career Readiness"
              description={readiness ? `${readiness.roleName} · ${readiness.formulaVersion}` : 'Role-specific readiness score'}
              action={
                <Link to="/readiness" className="text-xs font-medium text-accent-text hover:underline">
                  Open
                </Link>
              }
            />
            {loading ? (
              <Skeleton className="h-28 w-full" />
            ) : readiness ? (
              <div className="space-y-3">
                <div className="flex items-baseline justify-between gap-2 rounded-control border border-line bg-elevated/60 px-3 py-2.5">
                  <div>
                    <p className="text-[10px] uppercase tracking-wider text-ink-secondary">
                      Overall Score
                    </p>
                    <p className="font-metric text-2xl font-semibold text-ink">
                      {readiness.overallScore.toFixed(1)}
                      <span className="text-xs font-normal text-ink-secondary"> / 100</span>
                    </p>
                  </div>
                  <Badge
                    tone={
                      readiness.overallScore >= 75
                        ? 'success'
                        : readiness.overallScore >= 45
                          ? 'warning'
                          : 'danger'
                    }
                    dot
                  >
                    {readiness.formulaVersion}
                  </Badge>
                </div>

                <div className="grid grid-cols-3 gap-1.5 text-center">
                  <div className="rounded-control border border-line bg-elevated/40 p-2">
                    <p className="font-metric text-sm font-semibold text-ink">
                      {readiness.technicalSkillScore.toFixed(1)}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Tech</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/40 p-2">
                    <p className="font-metric text-sm font-semibold text-ink">
                      {readiness.coreSkillCoverage.toFixed(1)}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Core</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/40 p-2">
                    <p className="font-metric text-sm font-semibold text-ink">
                      {readiness.dsaScore.toFixed(1)}
                    </p>
                    <p className="text-[10px] text-ink-secondary">DSA</p>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-1.5 text-center">
                  <div className="rounded-control border border-line bg-elevated/40 p-2">
                    <p className="font-metric text-sm font-semibold text-ink">
                      {readiness.revisionScore.toFixed(1)}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Revisions</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/40 p-2">
                    <p className="font-metric text-sm font-semibold text-ink">
                      {readiness.resumeScore.toFixed(1)}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Resume</p>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <Link to="/readiness" className="block">
                    <Button variant="secondary" size="sm" className="w-full" leftIcon={Gauge}>
                      Details
                    </Button>
                  </Link>
                  <Link to="/skill-gap" className="block">
                    <Button variant="ghost" size="sm" className="w-full" leftIcon={Target}>
                      Skill Gap
                    </Button>
                  </Link>
                </div>
              </div>
            ) : readinessMissingProfile ? (
              <div className="space-y-3">
                <p className="text-xs leading-relaxed text-ink-secondary">
                  Select a target career role in the Skill Gap workspace to calculate your
                  personalized readiness score.
                </p>
                <Link to="/skill-gap" className="block">
                  <Button variant="secondary" size="sm" className="w-full" leftIcon={Target}>
                    Select Target Role
                  </Button>
                </Link>
              </div>
            ) : (
              <p className="text-xs text-ink-secondary">
                Career readiness data is temporarily unavailable.
              </p>
            )}
          </Card>

          <Card>
            <CardHeader
              title="Revision Queue"
              description={revisionStats?.timezone ? `Schedule (${revisionStats.timezone})` : 'Adaptive spaced repetition'}
              action={
                <Link to="/revisions" className="text-xs font-medium text-accent-text hover:underline">
                  Open
                </Link>
              }
            />
            {loading ? (
              <Skeleton className="h-24 w-full" />
            ) : revisionStats ? (
              <div className="space-y-3">
                <div className="grid grid-cols-3 gap-2">
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-ink">
                      {revisionStats.dueTodayCount + revisionStats.awaitingFirstReviewCount}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Due / New</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p
                      className={`font-metric text-lg font-semibold ${
                        revisionStats.overdueCount > 0 ? 'text-danger' : 'text-ink'
                      }`}
                    >
                      {revisionStats.overdueCount}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Overdue</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-success">
                      {revisionStats.completedTotal}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Completed</p>
                  </div>
                </div>
                <Link to="/revisions" className="block">
                  <Button variant="secondary" size="sm" className="w-full" leftIcon={RotateCcw}>
                    Start Revision Session
                  </Button>
                </Link>
              </div>
            ) : (
              <p className="text-xs text-ink-secondary">
                Revision statistics are temporarily unavailable.
              </p>
            )}
          </Card>

          <Card>
            <CardHeader
              title="Job Applications"
              description={jobStats?.timezone ? `Pipeline (${jobStats.timezone})` : 'Roles, interviews & offers'}
              action={
                <Link to="/jobs" className="text-xs font-medium text-accent-text hover:underline">
                  Open
                </Link>
              }
            />
            {loading ? (
              <Skeleton className="h-28 w-full" />
            ) : jobStats ? (
              <div className="space-y-3">
                <div className="grid grid-cols-2 gap-2">
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-ink">
                      {jobStats.totalApplications}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Total</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-secondary-text">
                      {jobStats.activeApplications}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Active</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-accent-text">
                      {jobStats.interviewCount}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Interviews</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-success">
                      {jobStats.offerCount}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Offers</p>
                  </div>
                </div>

                <div className="rounded-control border border-line bg-elevated/40 px-3 py-2 text-xs text-ink-secondary">
                  {jobStats.upcomingDeadlines?.length > 0 ? (
                    <Link
                      to={`/jobs/${jobStats.upcomingDeadlines[0].id}`}
                      className="flex items-center justify-between gap-2 transition-colors hover:text-ink"
                    >
                      <span className="truncate">
                        {jobStats.upcomingDeadlines.length} deadline
                        {jobStats.upcomingDeadlines.length === 1 ? '' : 's'} ·{' '}
                        {jobStats.upcomingDeadlines[0].companyName}
                      </span>
                      <span className="shrink-0 font-metric text-warning">
                        {formatShortDate(jobStats.upcomingDeadlines[0].applicationDeadline)}
                      </span>
                    </Link>
                  ) : (
                    <span>No upcoming deadlines in the next 14 days.</span>
                  )}
                </div>

                <Link to="/jobs" className="block">
                  <Button variant="secondary" size="sm" className="w-full" leftIcon={Briefcase}>
                    Open Job Tracker
                  </Button>
                </Link>
              </div>
            ) : (
              <p className="text-xs text-ink-secondary">
                Job application analytics are temporarily unavailable.
              </p>
            )}
          </Card>

          <Card>
            <CardHeader
              title="Resume Analyzer"
              description="PDF parsing & JD skill overlap"
              action={
                <Link to="/resumes" className="text-xs font-medium text-accent-text hover:underline">
                  Open
                </Link>
              }
            />
            {loading ? (
              <Skeleton className="h-24 w-full" />
            ) : resumeStats ? (
              <div className="space-y-3">
                <div className="grid grid-cols-3 gap-2">
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-ink">
                      {resumeStats.totalResumes}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Resumes</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-secondary-text">
                      {resumeStats.totalAnalyses}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Analyses</p>
                  </div>
                  <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                    <p className="font-metric text-lg font-semibold text-accent-text">
                      {resumeStats.totalAnalyses > 0
                        ? `${Math.round(resumeStats.averageMatchScore)}%`
                        : '—'}
                    </p>
                    <p className="text-[10px] text-ink-secondary">Avg Match</p>
                  </div>
                </div>
                {resumeStats.latestAnalysis && (
                  <p className="truncate rounded-control border border-line bg-elevated/40 px-3 py-1.5 text-[11px] text-ink-secondary">
                    Latest: {resumeStats.latestAnalysis.jobTitle || 'Target Role'}
                    {resumeStats.latestAnalysis.companyName
                      ? ` · ${resumeStats.latestAnalysis.companyName}`
                      : ''}{' '}
                    <span className="font-metric text-ink">
                      ({Math.round(resumeStats.latestAnalysis.matchScore)}%)
                    </span>
                  </p>
                )}
                <Link to="/resumes" className="block">
                  <Button variant="secondary" size="sm" className="w-full" leftIcon={FileText}>
                    Open Resume Analyzer
                  </Button>
                </Link>
              </div>
            ) : (
              <p className="text-xs text-ink-secondary">
                Resume analyzer statistics are temporarily unavailable.
              </p>
            )}
          </Card>

          {!loading && stats?.topicProgress?.length > 0 && (
            <Card>
              <CardHeader title="Top Topics" description="Real completion ratios." />
              <div className="space-y-3">
                {stats.topicProgress.slice(0, 5).map((topic) => (
                  <ProgressBar
                    key={topic.topic}
                    label={`${topic.topic} (${topic.solved}/${topic.total})`}
                    value={topic.solved}
                    max={topic.total}
                    tone="accent"
                  />
                ))}
              </div>
            </Card>
          )}

          <Card>
            <CardHeader title="Quick Navigation" description="Jump across PlacementOS modules." />
            <div className="space-y-1.5">
              {QUICK_NAV.map((item) => {
                const Icon = item.icon;
                return (
                  <Link
                    key={item.to}
                    to={item.to}
                    className="flex items-center gap-3 rounded-control border border-transparent px-2.5 py-2 transition-colors hover:border-line hover:bg-elevated"
                  >
                    <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-control border border-line bg-elevated text-ink-secondary">
                      <Icon className="h-3.5 w-3.5" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="text-xs font-medium text-ink">{item.label}</p>
                      <p className="truncate text-[11px] text-ink-secondary">{item.description}</p>
                    </div>
                    <ArrowRight className="h-3.5 w-3.5 text-ink-secondary/60" />
                  </Link>
                );
              })}
            </div>
          </Card>
        </div>
      </div>

      <ProblemFormModal
        open={addModalOpen}
        onClose={() => setAddModalOpen(false)}
        onSubmit={handleAddProblem}
        existingTopics={stats?.availableTopics || []}
      />
    </div>
  );
}
