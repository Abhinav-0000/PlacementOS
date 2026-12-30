import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { Button, Input, Modal, Select, Textarea } from '@/components/ui';
import { extractApiError } from '@/api/axiosClient';
import {
  JOB_FIELD_LIMITS,
  ROUND_OUTCOME_OPTIONS,
  ROUND_TYPE_OPTIONS,
  dateTimeLocalToIso,
  isoToDateTimeLocal,
} from '@/utils/jobConstants';

function createInitialForm(round, nextRoundNumber) {
  if (round) {
    return {
      roundNumber: String(round.roundNumber),
      roundName: round.roundName || '',
      roundType: round.roundType || 'TECHNICAL',
      scheduledAt: isoToDateTimeLocal(round.scheduledAt),
      outcome: round.outcome || 'SCHEDULED',
      notes: round.notes || '',
    };
  }
  return {
    roundNumber: String(nextRoundNumber || 1),
    roundName: '',
    roundType: 'TECHNICAL',
    scheduledAt: '',
    outcome: 'SCHEDULED',
    notes: '',
  };
}

export function RoundFormModal({ open, onClose, onSubmit, round = null, nextRoundNumber = 1 }) {
  const isEditing = Boolean(round);
  const [form, setForm] = useState(() => createInitialForm(round, nextRoundNumber));
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (open) {
      setForm(createInitialForm(round, nextRoundNumber));
      setErrors({});
      setFormError('');
    }
  }, [open, round, nextRoundNumber]);

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: '' }));
    }
  };

  const validate = () => {
    const next = {};
    const num = Number(form.roundNumber);
    if (!Number.isInteger(num) || num < 1) {
      next.roundNumber = 'Round number must be a positive whole number.';
    }

    const name = form.roundName.trim();
    if (!name) {
      next.roundName = 'Round name is required.';
    } else if (name.length < JOB_FIELD_LIMITS.ROUND_NAME_MIN || name.length > JOB_FIELD_LIMITS.ROUND_NAME_MAX) {
      next.roundName = `Round name must be between ${JOB_FIELD_LIMITS.ROUND_NAME_MIN} and ${JOB_FIELD_LIMITS.ROUND_NAME_MAX} characters.`;
    }

    if (form.notes.length > JOB_FIELD_LIMITS.NOTES_MAX) {
      next.notes = `Notes must not exceed ${JOB_FIELD_LIMITS.NOTES_MAX} characters.`;
    }

    return next;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    const validation = validate();
    setErrors(validation);
    if (Object.keys(validation).length > 0) return;

    const payload = {
      roundNumber: Number(form.roundNumber),
      roundName: form.roundName.trim(),
      roundType: form.roundType,
      scheduledAt: dateTimeLocalToIso(form.scheduledAt),
      outcome: form.outcome,
      notes: form.notes.trim() || null,
    };

    setSubmitting(true);
    try {
      await onSubmit(payload);
      onClose();
    } catch (err) {
      const apiErr = extractApiError(err, 'Could not save interview round.');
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
      title={isEditing ? 'Edit interview round' : 'Add interview round'}
      description={
        isEditing
          ? 'Update schedule, outcome, or feedback notes.'
          : 'Round numbers must be unique within this application.'
      }
      size="md"
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={submitting}>
            Cancel
          </Button>
          <Button type="submit" form="job-round-form" loading={submitting}>
            {isEditing ? 'Save round' : 'Add round'}
          </Button>
        </>
      }
    >
      <form id="job-round-form" onSubmit={handleSubmit} noValidate className="space-y-4">
        {formError && (
          <div
            role="alert"
            className="flex items-start gap-2 rounded-control border border-danger/35 bg-danger/10 px-3 py-2.5 text-xs text-danger"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        <div className="grid gap-3 sm:grid-cols-3">
          <Input
            label="Round #"
            name="roundNumber"
            type="number"
            min={1}
            value={form.roundNumber}
            onChange={(e) => handleFieldChange('roundNumber', e.target.value)}
            error={errors.roundNumber}
            disabled={submitting}
          />
          <div className="sm:col-span-2">
            <Input
              label="Round name"
              name="roundName"
              placeholder="e.g. DSA Coding Screen"
              value={form.roundName}
              onChange={(e) => handleFieldChange('roundName', e.target.value)}
              error={errors.roundName}
              disabled={submitting}
              autoFocus
            />
          </div>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <Select
            label="Round type"
            name="roundType"
            value={form.roundType}
            onChange={(e) => handleFieldChange('roundType', e.target.value)}
            options={ROUND_TYPE_OPTIONS}
            disabled={submitting}
          />
          <Select
            label="Outcome"
            name="outcome"
            value={form.outcome}
            onChange={(e) => handleFieldChange('outcome', e.target.value)}
            options={ROUND_OUTCOME_OPTIONS}
            disabled={submitting}
          />
        </div>

        <Input
          label="Scheduled date & time (optional)"
          name="scheduledAt"
          type="datetime-local"
          value={form.scheduledAt}
          onChange={(e) => handleFieldChange('scheduledAt', e.target.value)}
          helperText="Stored in UTC and shown in your configured timezone."
          disabled={submitting}
        />

        <Textarea
          label="Round notes / feedback (optional)"
          name="notes"
          rows={3}
          placeholder="Questions asked, topics to revise, interviewer feedback..."
          value={form.notes}
          onChange={(e) => handleFieldChange('notes', e.target.value)}
          error={errors.notes}
          disabled={submitting}
        />
      </form>
    </Modal>
  );
}
