import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Calendar,
  ExternalLink,
  MapPin,
  Pencil,
  Plus,
  RefreshCw,
  Trash2,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  ConfirmDialog,
  EmptyState,
  Skeleton,
} from '@/components/ui';
import { JobFormModal } from '@/components/domain/jobs/JobFormModal';
import { RoundFormModal } from '@/components/domain/jobs/RoundFormModal';
import { JobTimeline } from '@/components/domain/jobs/JobTimeline';
import {
  addInterviewRound,
  deleteInterviewRound,
  deleteJobApplication,
  getJobApplicationById,
  updateInterviewRound,
  updateJobApplication,
  updateJobApplicationStatus,
} from '@/api/jobsApi';
import { extractApiError } from '@/api/axiosClient';
import { useToast } from '@/hooks';
import { formatShortDate, isSafeHttpUrl } from '@/utils/dsaConstants';
import {
  JOB_STATUS_META,
  JOB_STATUS_OPTIONS,
  ROUND_OUTCOME_META,
  ROUND_TYPE_LABELS,
} from '@/utils/jobConstants';
import { formatDateTime } from '@/utils/revisionConstants';

export function JobDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { toast } = useToast();

  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notFound, setNotFound] = useState(false);

  const [editOpen, setEditOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleteLoading, setDeleteLoading] = useState(false);
  const [statusUpdating, setStatusUpdating] = useState(false);

  const [roundModalOpen, setRoundModalOpen] = useState(false);
  const [editingRound, setEditingRound] = useState(null);
  const [deletingRound, setDeletingRound] = useState(null);
  const [roundDeleteLoading, setRoundDeleteLoading] = useState(false);

  const loadDetail = useCallback(async () => {
    setLoading(true);
    setError('');
    setNotFound(false);
    try {
      const data = await getJobApplicationById(id);
      setDetail(data);
    } catch (err) {
      const apiErr = extractApiError(err, 'Failed to load application details.');
      if (apiErr.status === 404) {
        setNotFound(true);
      } else {
        setError(apiErr.message);
      }
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadDetail();
  }, [loadDetail]);

  const handleStatusChange = async (nextStatus) => {
    if (!detail || detail.application.status === nextStatus) return;
    setStatusUpdating(true);
    try {
      const updated = await updateJobApplicationStatus(detail.application.id, { status: nextStatus });
      setDetail(updated);
      toast({ tone: 'success', title: 'Status updated' });
    } catch (err) {
      toast({ tone: 'error', title: 'Status update failed', description: extractApiError(err).message });
    } finally {
      setStatusUpdating(false);
    }
  };

  const handleUpdateApplication = async (payload) => {
    const updated = await updateJobApplication(detail.application.id, payload);
    setDetail(updated);
    toast({ tone: 'success', title: 'Application updated' });
  };

  const handleDeleteApplication = async () => {
    setDeleteLoading(true);
    try {
      await deleteJobApplication(detail.application.id);
      toast({ tone: 'info', title: 'Application deleted' });
      navigate('/jobs', { replace: true });
    } catch (err) {
      toast({ tone: 'error', title: 'Delete failed', description: extractApiError(err).message });
    } finally {
      setDeleteLoading(false);
    }
  };

  const handleSaveRound = async (payload) => {
    if (editingRound) {
      await updateInterviewRound(detail.application.id, editingRound.id, payload);
      toast({ tone: 'success', title: 'Interview round updated' });
    } else {
      await addInterviewRound(detail.application.id, payload);
      toast({ tone: 'success', title: 'Interview round added' });
    }
    await loadDetail();
  };

  const handleConfirmDeleteRound = async () => {
    if (!deletingRound) return;
    setRoundDeleteLoading(true);
    try {
      await deleteInterviewRound(detail.application.id, deletingRound.id);
      toast({ tone: 'info', title: 'Interview round removed' });
      setDeletingRound(null);
      await loadDetail();
    } catch (err) {
      toast({ tone: 'error', title: 'Delete failed', description: extractApiError(err).message });
    } finally {
      setRoundDeleteLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="space-y-6 pb-8">
        <Skeleton className="h-6 w-36" />
        <Skeleton className="h-24 w-full" />
        <div className="grid gap-6 lg:grid-cols-3">
          <Skeleton className="h-64 w-full lg:col-span-2" />
          <Skeleton className="h-64 w-full" />
        </div>
      </div>
    );
  }

  if (notFound) {
    return (
      <div className="py-12">
        <EmptyState
          icon={AlertCircle}
          title="Application not found"
          description="This job application does not exist or belongs to another account."
          action={
            <Link to="/jobs">
              <Button variant="secondary" leftIcon={ArrowLeft}>
                Back to Job Applications
              </Button>
            </Link>
          }
        />
      </div>
    );
  }

  if (error || !detail) {
    return (
      <Card className="border-danger/35 bg-danger/10">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 text-sm text-danger">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error || 'Unable to display application.'}</span>
          </div>
          <div className="flex items-center gap-2">
            <Link to="/jobs">
              <Button variant="ghost" size="sm">
                Back
              </Button>
            </Link>
            <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={loadDetail}>
              Retry
            </Button>
          </div>
        </div>
      </Card>
    );
  }

  const { application, rounds, timeline } = detail;
  const statusMeta = JOB_STATUS_META[application.status] || { label: application.status, tone: 'neutral' };
  const safeLink = isSafeHttpUrl(application.jobUrl);
  const nextRoundNumber =
    rounds.length > 0 ? Math.max(...rounds.map((r) => r.roundNumber)) + 1 : 1;

  return (
    <div className="space-y-6 pb-8">
      <div>
        <Link
          to="/jobs"
          className="inline-flex items-center gap-1.5 text-xs font-medium text-ink-secondary transition-colors hover:text-ink"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Job Applications
        </Link>
      </div>

      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-4 border-b border-line pb-5">
        <div className="min-w-0 space-y-2">
          <div className="flex flex-wrap items-center gap-2.5">
            <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">
              {application.companyName}
            </h2>
            <Badge tone={statusMeta.tone} dot>
              {statusMeta.label}
            </Badge>
          </div>
          <p className="text-sm text-ink-secondary">{application.jobRole}</p>

          <div className="flex flex-wrap items-center gap-x-4 gap-y-1 pt-1 text-xs text-ink-secondary">
            {application.location && (
              <span className="inline-flex items-center gap-1">
                <MapPin className="h-3.5 w-3.5" />
                {application.location}
              </span>
            )}
            <span className="inline-flex items-center gap-1 font-metric">
              <Calendar className="h-3.5 w-3.5" />
              Deadline: {formatShortDate(application.applicationDeadline)}
            </span>
            <span className="font-metric">
              Applied: {formatShortDate(application.appliedAt)}
            </span>
            {safeLink && (
              <a
                href={application.jobUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 font-medium text-secondary-text hover:underline"
              >
                <ExternalLink className="h-3.5 w-3.5" />
                Job posting
              </a>
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="Application status"
            value={application.status}
            disabled={statusUpdating}
            onChange={(e) => handleStatusChange(e.target.value)}
            className="h-8 rounded-control border border-line bg-elevated px-2.5 text-xs font-medium text-ink transition-colors hover:border-line-strong focus:border-accent focus:outline-none disabled:opacity-50"
          >
            {JOB_STATUS_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
          <Button variant="secondary" size="sm" leftIcon={Pencil} onClick={() => setEditOpen(true)}>
            Edit
          </Button>
          <Button variant="danger" size="sm" leftIcon={Trash2} onClick={() => setDeleteOpen(true)}>
            Delete
          </Button>
        </div>
      </div>

      {/* Main grid */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          {/* Interview Rounds */}
          <Card>
            <CardHeader
              title={`Interview & Selection Rounds (${rounds.length})`}
              description="Ordered chronologically by round number."
              action={
                <Button
                  size="sm"
                  leftIcon={Plus}
                  onClick={() => {
                    setEditingRound(null);
                    setRoundModalOpen(true);
                  }}
                >
                  Add round
                </Button>
              }
            />

            {rounds.length === 0 ? (
              <p className="rounded-control border border-dashed border-line-strong px-4 py-8 text-center text-xs text-ink-secondary">
                No rounds logged yet. Add online assessments, technical interviews, or HR rounds as they are scheduled.
              </p>
            ) : (
              <div className="divide-y divide-line">
                {rounds.map((round) => {
                  const outcomeMeta = ROUND_OUTCOME_META[round.outcome] || {
                    label: round.outcome,
                    tone: 'neutral',
                  };
                  return (
                    <div key={round.id} className="space-y-2 py-3.5 first:pt-1 last:pb-1">
                      <div className="flex flex-wrap items-start justify-between gap-2">
                        <div className="min-w-0 space-y-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="font-metric rounded-md border border-line bg-elevated px-2 py-0.5 text-[11px] font-semibold text-ink">
                              R{round.roundNumber}
                            </span>
                            <span className="text-sm font-medium text-ink">{round.roundName}</span>
                            <Badge tone="neutral">
                              {ROUND_TYPE_LABELS[round.roundType] || round.roundType}
                            </Badge>
                            <Badge tone={outcomeMeta.tone} dot>
                              {outcomeMeta.label}
                            </Badge>
                          </div>
                          <p className="font-metric text-xs text-ink-secondary">
                            {round.scheduledAt ? formatDateTime(round.scheduledAt) : 'Not scheduled yet'}
                          </p>
                        </div>
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => {
                              setEditingRound(round);
                              setRoundModalOpen(true);
                            }}
                            aria-label={`Edit round ${round.roundNumber}`}
                            className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
                          >
                            <Pencil className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => setDeletingRound(round)}
                            aria-label={`Delete round ${round.roundNumber}`}
                            className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-danger/15 hover:text-danger"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>
                      {round.notes && (
                        <p className="whitespace-pre-wrap rounded-control border border-line bg-elevated/40 px-3 py-2 text-xs leading-relaxed text-ink">
                          {round.notes}
                        </p>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </Card>

          {/* Job Description & Notes */}
          <Card className="space-y-5">
            <div>
              <h3 className="mb-2 font-heading text-sm font-semibold text-ink">Job Description</h3>
              {application.jobDescription ? (
                <div className="whitespace-pre-wrap rounded-control border border-line bg-elevated/40 p-4 text-xs leading-relaxed text-ink">
                  {application.jobDescription}
                </div>
              ) : (
                <p className="text-xs text-ink-secondary">No job description saved.</p>
              )}
            </div>

            <div className="border-t border-line pt-4">
              <h3 className="mb-2 font-heading text-sm font-semibold text-ink">Notes</h3>
              {application.notes ? (
                <div className="whitespace-pre-wrap rounded-control border border-line bg-elevated/40 p-4 text-xs leading-relaxed text-ink">
                  {application.notes}
                </div>
              ) : (
                <p className="text-xs text-ink-secondary">No personal notes added yet.</p>
              )}
            </div>
          </Card>
        </div>

        {/* Timeline Rail */}
        <Card className="h-fit">
          <CardHeader
            title="Application Timeline"
            description="Complete history of status changes & rounds."
          />
          <JobTimeline events={timeline} />
        </Card>
      </div>

      {/* Modals */}
      <JobFormModal
        open={editOpen}
        onClose={() => setEditOpen(false)}
        onSubmit={handleUpdateApplication}
        application={application}
      />

      <RoundFormModal
        open={roundModalOpen}
        onClose={() => {
          setRoundModalOpen(false);
          setEditingRound(null);
        }}
        onSubmit={handleSaveRound}
        round={editingRound}
        nextRoundNumber={nextRoundNumber}
      />

      <ConfirmDialog
        open={deleteOpen}
        onClose={() => (deleteLoading ? undefined : setDeleteOpen(false))}
        onConfirm={handleDeleteApplication}
        loading={deleteLoading}
        destructive
        title="Delete job application?"
        description={`Remove "${application.companyName} — ${application.jobRole}" along with all rounds and timeline events?`}
        confirmLabel="Delete"
      />

      <ConfirmDialog
        open={Boolean(deletingRound)}
        onClose={() => (roundDeleteLoading ? undefined : setDeletingRound(null))}
        onConfirm={handleConfirmDeleteRound}
        loading={roundDeleteLoading}
        destructive
        title="Remove interview round?"
        description={
          deletingRound
            ? `Remove Round ${deletingRound.roundNumber} (${deletingRound.roundName})? A removal event will be recorded in the timeline.`
            : ''
        }
        confirmLabel="Remove"
      />
    </div>
  );
}
