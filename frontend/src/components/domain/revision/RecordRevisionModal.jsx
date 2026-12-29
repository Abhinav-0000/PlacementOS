import { useEffect, useState } from 'react';
import { AlertCircle, CalendarClock, CheckCircle2, ExternalLink } from 'lucide-react';
import { Badge, Button, Input, Modal, Textarea } from '@/components/ui';
import { submitRevision } from '@/api/revisionsApi';
import { extractApiError } from '@/api/axiosClient';
import { DIFFICULTY_META, isSafeHttpUrl } from '@/utils/dsaConstants';
import {
  CONFIDENCE_LEVELS,
  RECALL_OPTIONS,
  formatScheduleDate,
} from '@/utils/revisionConstants';
import { cn } from '@/utils/cn';

const SELECTED_TONE_CLASSES = {
  danger: 'border-danger/60 bg-danger/15 text-danger',
  warning: 'border-warning/60 bg-warning/15 text-warning',
  secondary: 'border-secondary/60 bg-secondary/15 text-secondary-text',
  success: 'border-success/60 bg-success/15 text-success',
};

const INITIAL_FORM = {
  recallResult: 'GOOD',
  confidence: 3,
  timeTakenMinutes: '20',
  solvedIndependently: true,
  notes: '',
};

export function RecordRevisionModal({ open, onClose, problem, timeZone, onCompleted }) {
  const [form, setForm] = useState(INITIAL_FORM);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submissionResult, setSubmissionResult] = useState(null);

  useEffect(() => {
    if (open) {
      setForm(INITIAL_FORM);
      setErrors({});
      setFormError('');
      setSubmissionResult(null);
    }
  }, [open, problem]);

  if (!problem) return null;

  const problemId = problem.problemId ?? problem.id;
  const diffMeta = DIFFICULTY_META[problem.difficulty] || { label: problem.difficulty, tone: 'neutral' };
  const hasSafeLink = isSafeHttpUrl(problem.problemUrl);

  const validate = () => {
    const next = {};
    if (!form.recallResult) {
      next.recallResult = 'Select a recall result.';
    }
    const time = Number(form.timeTakenMinutes);
    if (!Number.isInteger(time) || time < 1 || time > 600) {
      next.timeTakenMinutes = 'Enter a whole number between 1 and 600 minutes.';
    }
    if (form.notes.length > 3000) {
      next.notes = 'Notes must not exceed 3000 characters.';
    }
    return next;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    const validation = validate();
    setErrors(validation);
    if (Object.keys(validation).length > 0) return;

    setSubmitting(true);
    try {
      const result = await submitRevision(problemId, {
        recallResult: form.recallResult,
        confidence: form.confidence,
        timeTakenMinutes: Number(form.timeTakenMinutes),
        solvedIndependently: form.solvedIndependently,
        notes: form.notes.trim() || null,
      });
      setSubmissionResult(result);
      onCompleted?.(result);
    } catch (err) {
      const apiErr = extractApiError(err, 'Could not record revision. Please try again.');
      if (Object.keys(apiErr.fieldErrorMap).length > 0) {
        setErrors(apiErr.fieldErrorMap);
      }
      setFormError(apiErr.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={submitting ? undefined : onClose}
      title={submissionResult ? 'Revision scheduled' : 'Record revision'}
      description={
        submissionResult
          ? `${problem.title} has been updated in your revision schedule.`
          : `Rate your recall for "${problem.title}".`
      }
      size="lg"
      footer={
        submissionResult ? (
          <Button onClick={onClose}>Done</Button>
        ) : (
          <>
            <Button variant="ghost" onClick={onClose} disabled={submitting}>
              Cancel
            </Button>
            <Button type="submit" form="record-revision-form" loading={submitting}>
              Save revision
            </Button>
          </>
        )
      }
    >
      {submissionResult ? (
        <div className="space-y-4">
          <div className="flex items-start gap-3 rounded-card border border-success/35 bg-success/10 p-4">
            <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-success" />
            <div className="space-y-1">
              <p className="font-heading text-sm font-semibold text-ink">
                Next review: {formatScheduleDate(submissionResult.nextReviewAt, timeZone)}
              </p>
              <p className="font-metric text-xs text-ink-secondary">
                Interval: {submissionResult.previousIntervalDays === 0 ? 'Initial' : `${submissionResult.previousIntervalDays}d`} →{' '}
                {submissionResult.newIntervalDays} {submissionResult.newIntervalDays === 1 ? 'day' : 'days'} · Streak: {submissionResult.newStreak}
              </p>
            </div>
          </div>

          <div className="space-y-1.5 rounded-card border border-line bg-elevated/60 p-4">
            <p className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-ink-secondary">
              <CalendarClock className="h-3.5 w-3.5" />
              Why this interval?
            </p>
            <p className="text-sm leading-relaxed text-ink">{submissionResult.explanation}</p>
          </div>
        </div>
      ) : (
        <form id="record-revision-form" onSubmit={handleSubmit} noValidate className="space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-card border border-line bg-elevated/50 px-3.5 py-2.5">
            <div className="flex flex-wrap items-center gap-2">
              <Badge tone={diffMeta.tone} dot>
                {diffMeta.label}
              </Badge>
              <span className="text-xs text-ink-secondary">{problem.topic}</span>
              {problem.revisionCount > 0 && (
                <span className="font-metric text-[11px] text-ink-secondary">
                  · {problem.currentIntervalDays}d interval · {problem.revisionCount} prior review{problem.revisionCount === 1 ? '' : 's'}
                </span>
              )}
            </div>
            {hasSafeLink && (
              <a
                href={problem.problemUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 text-xs font-medium text-secondary-text hover:underline"
              >
                <ExternalLink className="h-3.5 w-3.5" />
                Open problem
              </a>
            )}
          </div>

          {formError && (
            <div
              role="alert"
              className="flex items-start gap-2 rounded-control border border-danger/35 bg-danger/10 px-3 py-2.5 text-xs text-danger"
            >
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{formError}</span>
            </div>
          )}

          {/* Recall result selector */}
          <div className="space-y-2">
            <label className="block text-xs font-medium text-ink-secondary">
              How well did you recall the solution?
            </label>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              {RECALL_OPTIONS.map((opt) => {
                const selected = form.recallResult === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => setForm((prev) => ({ ...prev, recallResult: opt.value }))}
                    className={cn(
                      'rounded-control border p-3 text-left transition-colors duration-150',
                      selected
                        ? SELECTED_TONE_CLASSES[opt.tone]
                        : 'border-line bg-elevated text-ink-secondary hover:border-line-strong hover:text-ink'
                    )}
                  >
                    <div className="flex items-center justify-between gap-1">
                      <span className="text-xs font-semibold">{opt.label}</span>
                      <span className="font-metric text-[10px] opacity-80">{opt.initialHint}</span>
                    </div>
                    <p className="mt-1 text-[11px] opacity-80">{opt.description}</p>
                  </button>
                );
              })}
            </div>
            {errors.recallResult && <p className="text-xs text-danger">{errors.recallResult}</p>}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            {/* Confidence 1–5 */}
            <div className="space-y-2">
              <label className="block text-xs font-medium text-ink-secondary">
                Confidence level (1–5)
              </label>
              <div className="flex items-center gap-1.5">
                {CONFIDENCE_LEVELS.map((level) => {
                  const active = form.confidence === level;
                  return (
                    <button
                      key={level}
                      type="button"
                      onClick={() => setForm((prev) => ({ ...prev, confidence: level }))}
                      aria-label={`Confidence ${level} out of 5`}
                      className={cn(
                        'font-metric flex h-9 flex-1 items-center justify-center rounded-control border text-sm font-semibold transition-colors',
                        active
                          ? 'border-accent bg-accent/20 text-accent-text'
                          : 'border-line bg-elevated text-ink-secondary hover:border-line-strong hover:text-ink'
                      )}
                    >
                      {level}
                    </button>
                  );
                })}
              </div>
            </div>

            <Input
              label="Time taken (minutes)"
              name="timeTakenMinutes"
              type="number"
              min={1}
              max={600}
              value={form.timeTakenMinutes}
              onChange={(e) => {
                setForm((prev) => ({ ...prev, timeTakenMinutes: e.target.value }));
                if (errors.timeTakenMinutes) setErrors((prev) => ({ ...prev, timeTakenMinutes: '' }));
              }}
              error={errors.timeTakenMinutes}
              disabled={submitting}
            />
          </div>

          {/* Independence toggle */}
          <label className="flex cursor-pointer items-start gap-3 rounded-card border border-line bg-elevated/50 px-3.5 py-3 transition-colors hover:border-line-strong">
            <input
              type="checkbox"
              checked={form.solvedIndependently}
              onChange={(e) =>
                setForm((prev) => ({ ...prev, solvedIndependently: e.target.checked }))
              }
              className="mt-0.5 h-4 w-4 rounded border-line accent-[#A3B18A]"
            />
            <div>
              <p className="text-xs font-medium text-ink">
                Solved independently without hints or editorial
              </p>
              <p className="mt-0.5 text-[11px] text-ink-secondary">
                Unchecking applies a gentle interval reduction so hint-assisted recalls are reviewed sooner.
              </p>
            </div>
          </label>

          <Textarea
            label="Revision notes (optional)"
            name="notes"
            rows={3}
            placeholder="Edge cases missed, complexity reminder, or key insight to check next time..."
            value={form.notes}
            onChange={(e) => {
              setForm((prev) => ({ ...prev, notes: e.target.value }));
              if (errors.notes) setErrors((prev) => ({ ...prev, notes: '' }));
            }}
            error={errors.notes}
            disabled={submitting}
          />
        </form>
      )}
    </Modal>
  );
}
