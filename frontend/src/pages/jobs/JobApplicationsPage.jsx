import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Plus,
  Search,
  ExternalLink,
  Pencil,
  Trash2,
  Eye,
  Briefcase,
  BarChart3,
  CalendarClock,
  AlertCircle,
  RefreshCw,
  X,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  ConfirmDialog,
  EmptyState,
  Input,
  Select,
  Skeleton,
  StatCard,
  Tabs,
} from '@/components/ui';
import { JobFormModal } from '@/components/domain/jobs/JobFormModal';
import { JobStatusChart } from '@/components/charts/JobStatusChart';
import { ApplicationTrendChart } from '@/components/charts/ApplicationTrendChart';
import {
  createJobApplication,
  deleteJobApplication,
  getJobAnalytics,
  listJobApplications,
  updateJobApplication,
  updateJobApplicationStatus,
} from '@/api/jobsApi';
import { extractApiError } from '@/api/axiosClient';
import { useDebounce } from '@/hooks/useDebounce';
import { useToast } from '@/hooks';
import { formatShortDate, isSafeHttpUrl } from '@/utils/dsaConstants';
import { formatDateTime } from '@/utils/revisionConstants';
import {
  ANALYTICS_RANGE_OPTIONS,
  JOB_SORT_DIR_OPTIONS,
  JOB_SORT_OPTIONS,
  JOB_STATUS_META,
  JOB_STATUS_OPTIONS,
  ROUND_TYPE_LABELS,
} from '@/utils/jobConstants';

export function JobApplicationsPage() {
  const { toast } = useToast();

  const [activeTab, setActiveTab] = useState('list');
  const [rangeDays, setRangeDays] = useState('90');

  const [applications, setApplications] = useState([]);
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Filters & allowlisted sorting
  const [searchInput, setSearchInput] = useState('');
  const debouncedSearch = useDebounce(searchInput, 250);
  const [statusFilter, setStatusFilter] = useState('');
  const [locationFilter, setLocationFilter] = useState('');
  const [sortBy, setSortBy] = useState('updatedAt');
  const [sortDir, setSortDir] = useState('desc');

  // Modal & row action state
  const [formOpen, setFormOpen] = useState(false);
  const [editingApp, setEditingApp] = useState(null);
  const [deletingApp, setDeletingApp] = useState(null);
  const [deleteLoading, setDeleteLoading] = useState(false);
  const [statusUpdatingId, setStatusUpdatingId] = useState(null);

  const hasActiveFilters = Boolean(debouncedSearch.trim() || statusFilter || locationFilter);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [listData, analyticsData] = await Promise.all([
        listJobApplications({
          search: debouncedSearch || undefined,
          status: statusFilter || undefined,
          location: locationFilter || undefined,
          sortBy,
          sortDir,
        }),
        getJobAnalytics(Number(rangeDays)),
      ]);
      setApplications(listData);
      setSummary(analyticsData);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load job applications.').message);
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, statusFilter, locationFilter, sortBy, sortDir, rangeDays]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleOpenCreate = () => {
    setEditingApp(null);
    setFormOpen(true);
  };

  const handleOpenEdit = (application) => {
    setEditingApp(application);
    setFormOpen(true);
  };

  const handleSave = async (payload) => {
    if (editingApp) {
      await updateJobApplication(editingApp.id, payload);
      toast({ tone: 'success', title: 'Application updated' });
    } else {
      await createJobApplication(payload);
      toast({ tone: 'success', title: 'Application added' });
    }
    await loadData();
  };

  const handleQuickStatusChange = async (application, nextStatus) => {
    if (application.status === nextStatus) return;
    setStatusUpdatingId(application.id);
    try {
      await updateJobApplicationStatus(application.id, { status: nextStatus });
      toast({ tone: 'success', title: 'Application status updated' });
      await loadData();
    } catch (err) {
      toast({
        tone: 'error',
        title: 'Status update failed',
        description: extractApiError(err).message,
      });
    } finally {
      setStatusUpdatingId(null);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deletingApp) return;
    setDeleteLoading(true);
    try {
      await deleteJobApplication(deletingApp.id);
      toast({ tone: 'info', title: 'Application deleted' });
      setDeletingApp(null);
      await loadData();
    } catch (err) {
      toast({
        tone: 'error',
        title: 'Delete failed',
        description: extractApiError(err).message,
      });
    } finally {
      setDeleteLoading(false);
    }
  };

  const clearFilters = () => {
    setSearchInput('');
    setStatusFilter('');
    setLocationFilter('');
  };

  const locationOptions = [
    { value: '', label: 'All locations' },
    ...(summary?.availableLocations || []).map((loc) => ({ value: loc, label: loc })),
  ];

  return (
    <div className="space-y-6 pb-8">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">
            Job Application Tracker
          </h2>
          <p className="mt-1 text-sm text-ink-secondary">
            Manage companies, roles, deadlines, and application statuses in one calm workspace.
          </p>
        </div>
        <Button leftIcon={Plus} onClick={handleOpenCreate}>
          Add application
        </Button>
      </div>

      {/* Live status summary */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <StatCard label="Total" value={summary?.totalApplications ?? '—'} />
        <StatCard
          label="Active Pipeline"
          value={summary?.activeApplications ?? '—'}
          subtitle="Applied, OA & Interview"
        />
        <StatCard label="Interviews" value={summary?.interviewCount ?? '—'} />
        <StatCard label="Offers" value={summary?.offerCount ?? '—'} />
        <StatCard label="Rejected" value={summary?.rejectedCount ?? '—'} />
      </div>

      {/* Tabs */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Tabs
          activeTab={activeTab}
          onChange={setActiveTab}
          tabs={[
            { id: 'list', label: 'Applications', icon: Briefcase, count: summary?.totalApplications ?? applications.length },
            { id: 'analytics', label: 'Analytics', icon: BarChart3 },
          ]}
        />
        {activeTab === 'analytics' && (
          <div className="w-40">
            <Select
              aria-label="Analytics range"
              value={rangeDays}
              onChange={(e) => setRangeDays(e.target.value)}
              options={ANALYTICS_RANGE_OPTIONS}
            />
          </div>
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
            <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={loadData}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {activeTab === 'analytics' ? (
        loading ? (
          <div className="grid gap-6 lg:grid-cols-2">
            <Skeleton className="h-[280px] w-full" />
            <Skeleton className="h-[280px] w-full" />
          </div>
        ) : !summary || summary.totalApplications === 0 ? (
          <EmptyState
            icon={BarChart3}
            title="No analytics data yet"
            description="Add and update job applications to unlock real pipeline metrics, conversion rates, deadlines, and monthly trends."
            action={
              <Button leftIcon={Plus} onClick={handleOpenCreate}>
                Add your first application
              </Button>
            }
          />
        ) : (
          <div className="space-y-6">
            {/* Conversion Rates */}
            <div className="grid gap-4 sm:grid-cols-3">
              <StatCard
                label="Response Rate"
                value={`${summary.responseRate}%`}
                subtitle={`${summary.everRespondedCount} / ${summary.everSubmittedCount} submitted reached OA+`}
              />
              <StatCard
                label="Interview Rate"
                value={`${summary.interviewRate}%`}
                subtitle={`${summary.everInterviewCount} / ${summary.everSubmittedCount} submitted reached Interview`}
              />
              <StatCard
                label="Offer Rate"
                value={`${summary.offerRate}%`}
                subtitle={`${summary.everOfferCount} / ${summary.everSubmittedCount} submitted reached Offer`}
              />
            </div>

            {/* Charts */}
            <div className="grid gap-6 lg:grid-cols-2">
              <Card>
                <CardHeader
                  title="Pipeline Overview"
                  description="Current distribution across all application statuses."
                />
                <JobStatusChart distribution={summary.statusDistribution || []} />
              </Card>

              <Card>
                <CardHeader
                  title="Monthly Application Trend"
                  description={`Applications submitted within the last ${rangeDays} days.`}
                />
                {summary.applicationTrend?.length > 0 ? (
                  <ApplicationTrendChart trend={summary.applicationTrend} />
                ) : (
                  <div className="flex h-[220px] items-center justify-center rounded-control border border-dashed border-line-strong text-xs text-ink-secondary">
                    No submitted applications in this time window.
                  </div>
                )}
              </Card>
            </div>

            {/* Deadlines & Upcoming Rounds */}
            <div className="grid gap-6 lg:grid-cols-2">
              <Card>
                <CardHeader
                  title="Upcoming Deadlines"
                  description={`Next 14 days (${summary.timezone})`}
                />
                {!summary.upcomingDeadlines?.length ? (
                  <p className="rounded-control border border-dashed border-line-strong px-4 py-6 text-center text-xs text-ink-secondary">
                    No upcoming deadlines in the next 14 days.
                  </p>
                ) : (
                  <div className="divide-y divide-line">
                    {summary.upcomingDeadlines.map((item) => {
                      const statusMeta = JOB_STATUS_META[item.status] || { label: item.status, tone: 'neutral' };
                      return (
                        <Link
                          key={item.id}
                          to={`/jobs/${item.id}`}
                          className="flex flex-wrap items-center justify-between gap-3 py-3 transition-colors hover:bg-elevated/40 sm:-mx-2 sm:rounded-control sm:px-2"
                        >
                          <div className="min-w-0">
                            <p className="truncate text-sm font-medium text-ink">{item.companyName}</p>
                            <p className="truncate text-xs text-ink-secondary">{item.jobRole}</p>
                          </div>
                          <div className="flex shrink-0 items-center gap-2">
                            <Badge tone={statusMeta.tone}>{statusMeta.label}</Badge>
                            <span className="font-metric text-xs text-warning">
                              {formatShortDate(item.applicationDeadline)}
                            </span>
                          </div>
                        </Link>
                      );
                    })}
                  </div>
                )}
              </Card>

              <Card>
                <CardHeader
                  title="Upcoming Interview Rounds"
                  description={`Scheduled rounds (${summary.timezone})`}
                />
                {!summary.upcomingRounds?.length ? (
                  <p className="rounded-control border border-dashed border-line-strong px-4 py-6 text-center text-xs text-ink-secondary">
                    No upcoming scheduled rounds yet.
                  </p>
                ) : (
                  <div className="divide-y divide-line">
                    {summary.upcomingRounds.map((round) => (
                      <Link
                        key={round.roundId}
                        to={`/jobs/${round.jobApplicationId}`}
                        className="flex flex-wrap items-center justify-between gap-3 py-3 transition-colors hover:bg-elevated/40 sm:-mx-2 sm:rounded-control sm:px-2"
                      >
                        <div className="min-w-0">
                          <p className="truncate text-sm font-medium text-ink">
                            {round.companyName} — R{round.roundNumber}: {round.roundName}
                          </p>
                          <p className="truncate text-xs text-ink-secondary">
                            {round.jobRole} · {ROUND_TYPE_LABELS[round.roundType] || round.roundType}
                          </p>
                        </div>
                        <span className="inline-flex shrink-0 items-center gap-1 font-metric text-xs text-secondary-text">
                          <CalendarClock className="h-3.5 w-3.5" />
                          {formatDateTime(round.scheduledAt, summary.timezone)}
                        </span>
                      </Link>
                    ))}
                  </div>
                )}
              </Card>
            </div>
          </div>
        )
      ) : (
        <>
          {/* Search, filter & allowlisted sort toolbar */}
          <Card padded={false} className="p-3.5">
            <div className="grid gap-3 md:grid-cols-12 md:items-end">
              <div className="md:col-span-4">
                <Input
                  aria-label="Search by company or role"
                  placeholder="Search company or role..."
                  leftIcon={Search}
                  value={searchInput}
                  onChange={(e) => setSearchInput(e.target.value)}
                />
              </div>
              <div className="md:col-span-2">
                <Select
                  aria-label="Filter by status"
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                  options={[{ value: '', label: 'All statuses' }, ...JOB_STATUS_OPTIONS]}
                />
              </div>
              <div className="md:col-span-2">
                <Select
                  aria-label="Filter by location"
                  value={locationFilter}
                  onChange={(e) => setLocationFilter(e.target.value)}
                  options={locationOptions}
                />
              </div>
              <div className="md:col-span-2">
                <Select
                  aria-label="Sort by"
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value)}
                  options={JOB_SORT_OPTIONS}
                />
              </div>
              <div className="flex items-center gap-1.5 md:col-span-2">
                <Select
                  aria-label="Sort direction"
                  value={sortDir}
                  onChange={(e) => setSortDir(e.target.value)}
                  options={JOB_SORT_DIR_OPTIONS}
                />
                {hasActiveFilters && (
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={clearFilters}
                    aria-label="Clear filters"
                    title="Clear filters"
                  >
                    <X className="h-4 w-4" />
                  </Button>
                )}
              </div>
            </div>
          </Card>

          {/* List / Loading / Empty states */}
          {loading ? (
            <Card className="space-y-3">
              {Array.from({ length: 5 }).map((_, idx) => (
                <Skeleton key={idx} className="h-12 w-full" />
              ))}
            </Card>
          ) : applications.length === 0 ? (
            <EmptyState
              icon={Briefcase}
              title={hasActiveFilters ? 'No matching applications found' : 'No job applications tracked yet'}
              description={
                hasActiveFilters
                  ? 'Try adjusting or clearing your search and filters.'
                  : 'Start logging roles you are saving or applying to so you can track every deadline and outcome.'
              }
              action={
                hasActiveFilters ? (
                  <Button variant="secondary" onClick={clearFilters}>
                    Clear filters
                  </Button>
                ) : (
                  <Button leftIcon={Plus} onClick={handleOpenCreate}>
                    Add your first application
                  </Button>
                )
              }
            />
          ) : (
            <div className="w-full overflow-x-auto rounded-card border border-line bg-card">
              <table className="w-full min-w-[740px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-line bg-elevated/60">
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                      Company & Role
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                      Location
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                      Status
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                      Deadline
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                      Applied
                    </th>
                    <th className="px-4 py-2.5 text-right text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                      Actions
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-line">
                  {applications.map((app) => {
                    const safeLink = isSafeHttpUrl(app.jobUrl);
                    return (
                      <tr
                        key={app.id}
                        className="transition-colors duration-100 hover:bg-elevated/50"
                      >
                        <td className="px-4 py-3">
                          <div className="flex items-center gap-2">
                            <Link to={`/jobs/${app.id}`} className="min-w-0 group">
                              <p className="truncate font-medium text-ink transition-colors group-hover:text-accent-text">
                                {app.companyName}
                              </p>
                              <p className="truncate text-xs text-ink-secondary">
                                {app.jobRole}
                                {app.roundCount > 0 ? ` · ${app.roundCount} round${app.roundCount === 1 ? '' : 's'}` : ''}
                              </p>
                            </Link>
                            {safeLink && (
                              <a
                                href={app.jobUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                aria-label={`Open job posting for ${app.companyName}`}
                                className="shrink-0 text-ink-secondary transition-colors hover:text-secondary-text"
                              >
                                <ExternalLink className="h-3.5 w-3.5" />
                              </a>
                            )}
                          </div>
                        </td>
                        <td className="px-4 py-3 text-xs text-ink-secondary">
                          {app.location || '—'}
                        </td>
                        <td className="px-4 py-3">
                          <select
                            aria-label={`Status for ${app.companyName}`}
                            value={app.status}
                            disabled={statusUpdatingId === app.id}
                            onChange={(e) => handleQuickStatusChange(app, e.target.value)}
                            className="h-8 rounded-control border border-line bg-elevated px-2.5 text-xs font-medium text-ink transition-colors hover:border-line-strong focus:border-accent focus:outline-none disabled:opacity-50"
                          >
                            {JOB_STATUS_OPTIONS.map((opt) => (
                              <option key={opt.value} value={opt.value}>
                                {opt.label}
                              </option>
                            ))}
                          </select>
                        </td>
                        <td className="px-4 py-3 font-metric text-xs text-ink-secondary">
                          {formatShortDate(app.applicationDeadline)}
                        </td>
                        <td className="px-4 py-3 font-metric text-xs text-ink-secondary">
                          {formatShortDate(app.appliedAt)}
                        </td>
                        <td className="px-4 py-3">
                          <div className="flex items-center justify-end gap-1">
                            <Link
                              to={`/jobs/${app.id}`}
                              aria-label={`View details for ${app.companyName}`}
                              className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
                            >
                              <Eye className="h-3.5 w-3.5" />
                            </Link>
                            <button
                              type="button"
                              onClick={() => handleOpenEdit(app)}
                              aria-label={`Edit ${app.companyName}`}
                              className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
                            >
                              <Pencil className="h-3.5 w-3.5" />
                            </button>
                            <button
                              type="button"
                              onClick={() => setDeletingApp(app)}
                              aria-label={`Delete ${app.companyName}`}
                              className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-danger/15 hover:text-danger"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}

      <JobFormModal
        open={formOpen}
        onClose={() => {
          setFormOpen(false);
          setEditingApp(null);
        }}
        onSubmit={handleSave}
        application={editingApp}
      />

      <ConfirmDialog
        open={Boolean(deletingApp)}
        onClose={() => (deleteLoading ? undefined : setDeletingApp(null))}
        onConfirm={handleConfirmDelete}
        loading={deleteLoading}
        destructive
        title="Delete job application?"
        description={
          deletingApp
            ? `Remove "${deletingApp.companyName} — ${deletingApp.jobRole}" along with its rounds and timeline? This action cannot be undone.`
            : ''
        }
        confirmLabel="Delete"
      />
    </div>
  );
}
