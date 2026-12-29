import { useCallback, useEffect, useState } from 'react';
import {
  Plus,
  Search,
  ExternalLink,
  Pencil,
  Trash2,
  Eye,
  RotateCcw,
  Code2,
  AlertCircle,
  RefreshCw,
  X,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  EmptyState,
  Input,
  Select,
  Skeleton,
  StatCard,
} from '@/components/ui';
import { ProblemFormModal } from '@/components/domain/dsa/ProblemFormModal';
import { ProblemDetailDrawer } from '@/components/domain/dsa/ProblemDetailDrawer';
import { RecordRevisionModal } from '@/components/domain/revision/RecordRevisionModal';
import {
  createProblem,
  deleteProblem,
  getProblemStats,
  listProblems,
  updateProblem,
} from '@/api/problemsApi';
import { extractApiError } from '@/api/axiosClient';
import { useDebounce } from '@/hooks/useDebounce';
import { useToast } from '@/hooks';
import {
  DIFFICULTY_META,
  DIFFICULTY_OPTIONS,
  STATUS_OPTIONS,
  formatShortDate,
  isSafeHttpUrl,
} from '@/utils/dsaConstants';

export function DsaTrackerPage() {
  const { toast } = useToast();

  const [problems, setProblems] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Filters
  const [searchInput, setSearchInput] = useState('');
  const debouncedSearch = useDebounce(searchInput, 250);
  const [difficultyFilter, setDifficultyFilter] = useState('');
  const [topicFilter, setTopicFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  // Overlays & row state
  const [formOpen, setFormOpen] = useState(false);
  const [editingProblem, setEditingProblem] = useState(null);
  const [viewingProblem, setViewingProblem] = useState(null);
  const [reviewingProblem, setReviewingProblem] = useState(null);
  const [deletingProblem, setDeletingProblem] = useState(null);
  const [deleteLoading, setDeleteLoading] = useState(false);
  const [statusUpdatingId, setStatusUpdatingId] = useState(null);

  const hasActiveFilters = Boolean(
    debouncedSearch.trim() || difficultyFilter || topicFilter || statusFilter
  );

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [problemList, statsData] = await Promise.all([
        listProblems({
          difficulty: difficultyFilter || undefined,
          topic: topicFilter || undefined,
          status: statusFilter || undefined,
          search: debouncedSearch || undefined,
        }),
        getProblemStats(),
      ]);
      setProblems(problemList);
      setStats(statsData);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load DSA problems.').message);
    } finally {
      setLoading(false);
    }
  }, [difficultyFilter, topicFilter, statusFilter, debouncedSearch]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleOpenCreate = () => {
    setEditingProblem(null);
    setFormOpen(true);
  };

  const handleOpenEdit = (problem) => {
    setViewingProblem(null);
    setEditingProblem(problem);
    setFormOpen(true);
  };

  const handleSave = async (payload) => {
    if (editingProblem) {
      await updateProblem(editingProblem.id, payload);
      toast({ tone: 'success', title: 'Problem updated' });
    } else {
      await createProblem(payload);
      toast({ tone: 'success', title: 'Problem added' });
    }
    await loadData();
  };

  const handleQuickStatusChange = async (problem, nextStatus) => {
    if (problem.status === nextStatus) return;
    setStatusUpdatingId(problem.id);
    try {
      await updateProblem(problem.id, {
        title: problem.title,
        problemUrl: problem.problemUrl || null,
        difficulty: problem.difficulty,
        topic: problem.topic,
        status: nextStatus,
        notes: problem.notes || null,
        dateSolved: nextStatus === 'SOLVED' ? problem.dateSolved || null : null,
      });
      toast({ tone: 'success', title: 'Status updated' });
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
    if (!deletingProblem) return;
    setDeleteLoading(true);
    try {
      await deleteProblem(deletingProblem.id);
      toast({ tone: 'info', title: 'Problem deleted' });
      setDeletingProblem(null);
      setViewingProblem(null);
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
    setDifficultyFilter('');
    setTopicFilter('');
    setStatusFilter('');
  };

  const topicOptions = [
    { value: '', label: 'All topics' },
    ...(stats?.availableTopics || []).map((t) => ({ value: t, label: t })),
  ];

  return (
    <div className="space-y-6 pb-8">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">
            DSA Problem Tracker
          </h2>
          <p className="mt-1 text-sm text-ink-secondary">
            Track problems, status, notes, and difficulty coverage in one clean workspace.
          </p>
        </div>
        <Button leftIcon={Plus} onClick={handleOpenCreate}>
          Add problem
        </Button>
      </div>

      {/* Live summary stats */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <StatCard label="Total Solved" value={stats?.totalSolved ?? '—'} />
        <StatCard label="Easy Solved" value={stats?.easySolved ?? '—'} />
        <StatCard label="Medium Solved" value={stats?.mediumSolved ?? '—'} />
        <StatCard label="Hard Solved" value={stats?.hardSolved ?? '—'} />
        <StatCard label="Attempted" value={stats?.attempted ?? '—'} />
      </div>

      {/* Filters toolbar */}
      <Card padded={false} className="p-3.5">
        <div className="grid gap-3 md:grid-cols-12 md:items-end">
          <div className="md:col-span-4">
            <Input
              aria-label="Search problems by title"
              placeholder="Search by title..."
              leftIcon={Search}
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
            />
          </div>
          <div className="md:col-span-2">
            <Select
              aria-label="Filter by difficulty"
              value={difficultyFilter}
              onChange={(e) => setDifficultyFilter(e.target.value)}
              options={[{ value: '', label: 'All difficulties' }, ...DIFFICULTY_OPTIONS]}
            />
          </div>
          <div className="md:col-span-3">
            <Select
              aria-label="Filter by topic"
              value={topicFilter}
              onChange={(e) => setTopicFilter(e.target.value)}
              options={topicOptions}
            />
          </div>
          <div className="md:col-span-2">
            <Select
              aria-label="Filter by status"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              options={[{ value: '', label: 'All statuses' }, ...STATUS_OPTIONS]}
            />
          </div>
          <div className="flex justify-end md:col-span-1">
            {hasActiveFilters && (
              <Button
                variant="ghost"
                size="sm"
                leftIcon={X}
                onClick={clearFilters}
                title="Clear filters"
              >
                Clear
              </Button>
            )}
          </div>
        </div>
      </Card>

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

      {/* Table / States */}
      {loading ? (
        <Card className="space-y-3">
          {Array.from({ length: 5 }).map((_, idx) => (
            <Skeleton key={idx} className="h-11 w-full" />
          ))}
        </Card>
      ) : problems.length === 0 ? (
        <EmptyState
          icon={Code2}
          title={hasActiveFilters ? 'No matching problems found' : 'Start your DSA tracker'}
          description={
            hasActiveFilters
              ? 'Try adjusting or clearing your search and filter selections.'
              : 'Add coding problems you are solving to build honest, queryable preparation data.'
          }
          action={
            hasActiveFilters ? (
              <Button variant="secondary" onClick={clearFilters}>
                Clear filters
              </Button>
            ) : (
              <Button leftIcon={Plus} onClick={handleOpenCreate}>
                Add your first problem
              </Button>
            )
          }
        />
      ) : (
        <div className="w-full overflow-x-auto rounded-card border border-line bg-card">
          <table className="w-full min-w-[720px] border-collapse text-left text-sm">
            <thead>
              <tr className="border-b border-line bg-elevated/60">
                <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Problem
                </th>
                <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Topic
                </th>
                <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Difficulty
                </th>
                <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Status
                </th>
                <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Date solved
                </th>
                <th className="px-4 py-2.5 text-right text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Actions
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-line">
              {problems.map((problem) => {
                const diffMeta = DIFFICULTY_META[problem.difficulty] || {
                  label: problem.difficulty,
                  tone: 'neutral',
                };
                const safeLink = isSafeHttpUrl(problem.problemUrl);

                return (
                  <tr
                    key={problem.id}
                    className="transition-colors duration-100 hover:bg-elevated/50"
                  >
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setViewingProblem(problem)}
                          className="text-left font-medium text-ink transition-colors hover:text-accent-text"
                        >
                          {problem.title}
                        </button>
                        {safeLink && (
                          <a
                            href={problem.problemUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            aria-label={`Open ${problem.title}`}
                            className="shrink-0 text-ink-secondary transition-colors hover:text-secondary-text"
                          >
                            <ExternalLink className="h-3.5 w-3.5" />
                          </a>
                        )}
                      </div>
                    </td>
                    <td className="px-4 py-3 text-xs text-ink-secondary">{problem.topic}</td>
                    <td className="px-4 py-3">
                      <Badge tone={diffMeta.tone} dot>
                        {diffMeta.label}
                      </Badge>
                    </td>
                    <td className="px-4 py-3">
                      <select
                        aria-label={`Status for ${problem.title}`}
                        value={problem.status}
                        disabled={statusUpdatingId === problem.id}
                        onChange={(e) => handleQuickStatusChange(problem, e.target.value)}
                        className="h-8 rounded-control border border-line bg-elevated px-2.5 text-xs font-medium text-ink transition-colors hover:border-line-strong focus:border-accent focus:outline-none disabled:opacity-50"
                      >
                        {STATUS_OPTIONS.map((opt) => (
                          <option key={opt.value} value={opt.value}>
                            {opt.label}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td className="px-4 py-3 font-metric text-xs text-ink-secondary">
                      {formatShortDate(problem.dateSolved)}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-1">
                        <button
                          type="button"
                          onClick={() => setReviewingProblem(problem)}
                          aria-label={`Review ${problem.title}`}
                          title="Record revision"
                          className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-accent/15 hover:text-accent-text"
                        >
                          <RotateCcw className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => setViewingProblem(problem)}
                          aria-label={`View ${problem.title}`}
                          className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
                        >
                          <Eye className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleOpenEdit(problem)}
                          aria-label={`Edit ${problem.title}`}
                          className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => setDeletingProblem(problem)}
                          aria-label={`Delete ${problem.title}`}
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

      {/* Overlays */}
      <ProblemFormModal
        open={formOpen}
        onClose={() => {
          setFormOpen(false);
          setEditingProblem(null);
        }}
        onSubmit={handleSave}
        problem={editingProblem}
        existingTopics={stats?.availableTopics || []}
      />

      <ProblemDetailDrawer
        problem={viewingProblem}
        open={Boolean(viewingProblem)}
        onClose={() => setViewingProblem(null)}
        onEdit={handleOpenEdit}
        onDelete={(problem) => {
          setViewingProblem(null);
          setDeletingProblem(problem);
        }}
      />

      <RecordRevisionModal
        open={Boolean(reviewingProblem)}
        onClose={() => setReviewingProblem(null)}
        problem={reviewingProblem}
        onCompleted={async (submission) => {
          toast({
            tone: 'success',
            title: `Next review in ${submission.newIntervalDays} ${submission.newIntervalDays === 1 ? 'day' : 'days'}`,
          });
          await loadData();
        }}
      />

      <ConfirmDialog
        open={Boolean(deletingProblem)}
        onClose={() => (deleteLoading ? undefined : setDeletingProblem(null))}
        onConfirm={handleConfirmDelete}
        loading={deleteLoading}
        destructive
        title="Delete problem?"
        description={
          deletingProblem
            ? `Remove "${deletingProblem.title}" from your tracker? This action cannot be undone.`
            : ''
        }
        confirmLabel="Delete"
      />
    </div>
  );
}
