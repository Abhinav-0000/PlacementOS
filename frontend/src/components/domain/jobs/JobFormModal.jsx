import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { Button, Input, Modal, Select, Textarea } from '@/components/ui';
import { extractApiError } from '@/api/axiosClient';
import { isSafeHttpUrl } from '@/utils/dsaConstants';
import { JOB_FIELD_LIMITS, JOB_STATUS_OPTIONS } from '@/utils/jobConstants';

function createInitialForm(application) {
  if (application) {
    return {
      companyName: application.companyName || '',
      jobRole: application.jobRole || '',
      location: application.location || '',
      applicationDeadline: application.applicationDeadline || '',
      status: application.status || 'SAVED',
      appliedAt: application.appliedAt || '',
      jobUrl: application.jobUrl || '',
      jobDescription: application.jobDescription || '',
      notes: application.notes || '',
    };
  }
  return {
    companyName: '',
    jobRole: '',
    location: '',
    applicationDeadline: '',
    status: 'SAVED',
    appliedAt: '',
    jobUrl: '',
    jobDescription: '',
    notes: '',
  };
}

export function JobFormModal({ open, onClose, onSubmit, application = null }) {
  const isEditing = Boolean(application);
  const [form, setForm] = useState(() => createInitialForm(application));
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (open) {
      setForm(createInitialForm(application));
      setErrors({});
      setFormError('');
    }
  }, [open, application]);

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: '' }));
    }
  };

  const validate = () => {
    const next = {};
    const companyName = form.companyName.trim();
    if (!companyName) {
      next.companyName = 'Company name is required.';
    } else if (companyName.length > JOB_FIELD_LIMITS.COMPANY_MAX) {
      next.companyName = `Company name must not exceed ${JOB_FIELD_LIMITS.COMPANY_MAX} characters.`;
    }

    const jobRole = form.jobRole.trim();
    if (!jobRole) {
      next.jobRole = 'Job role is required.';
    } else if (jobRole.length < JOB_FIELD_LIMITS.ROLE_MIN || jobRole.length > JOB_FIELD_LIMITS.ROLE_MAX) {
      next.jobRole = `Job role must be between ${JOB_FIELD_LIMITS.ROLE_MIN} and ${JOB_FIELD_LIMITS.ROLE_MAX} characters.`;
    }

    const jobUrl = form.jobUrl.trim();
    if (jobUrl.length > JOB_FIELD_LIMITS.URL_MAX) {
      next.jobUrl = `Job URL must not exceed ${JOB_FIELD_LIMITS.URL_MAX} characters.`;
    } else if (jobUrl && !isSafeHttpUrl(jobUrl)) {
      next.jobUrl = 'Job URL must start with http:// or https://';
    }

    if (form.location.trim().length > JOB_FIELD_LIMITS.LOCATION_MAX) {
      next.location = `Location must not exceed ${JOB_FIELD_LIMITS.LOCATION_MAX} characters.`;
    }

    if (form.jobDescription.length > JOB_FIELD_LIMITS.DESCRIPTION_MAX) {
      next.jobDescription = `Job description must not exceed ${JOB_FIELD_LIMITS.DESCRIPTION_MAX} characters.`;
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
      companyName: form.companyName.trim(),
      jobRole: form.jobRole.trim(),
      jobDescription: form.jobDescription.trim() || null,
      jobUrl: form.jobUrl.trim() || null,
      location: form.location.trim() || null,
      applicationDeadline: form.applicationDeadline || null,
      status: form.status,
      appliedAt: form.appliedAt || null,
      notes: form.notes.trim() || null,
    };

    setSubmitting(true);
    try {
      await onSubmit(payload);
      onClose();
    } catch (err) {
      const apiErr = extractApiError(err, 'Could not save job application. Please try again.');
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
      title={isEditing ? 'Edit job application' : 'Add job application'}
      description={
        isEditing
          ? 'Update role details, deadline, or application status.'
          : 'Track a new opportunity and its status honestly.'
      }
      size="lg"
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={submitting}>
            Cancel
          </Button>
          <Button type="submit" form="job-application-form" loading={submitting}>
            {isEditing ? 'Save changes' : 'Add application'}
          </Button>
        </>
      }
    >
      <form id="job-application-form" onSubmit={handleSubmit} noValidate className="space-y-4">
        {formError && (
          <div
            role="alert"
            className="flex items-start gap-2 rounded-control border border-danger/35 bg-danger/10 px-3 py-2.5 text-xs text-danger"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        <div className="grid gap-3 sm:grid-cols-2">
          <Input
            label="Company name"
            name="companyName"
            placeholder="e.g. Atlassian"
            value={form.companyName}
            onChange={(e) => handleFieldChange('companyName', e.target.value)}
            error={errors.companyName}
            disabled={submitting}
            autoFocus
          />
          <Input
            label="Job role"
            name="jobRole"
            placeholder="e.g. Software Engineer I"
            value={form.jobRole}
            onChange={(e) => handleFieldChange('jobRole', e.target.value)}
            error={errors.jobRole}
            disabled={submitting}
          />
        </div>

        <div className="grid gap-3 sm:grid-cols-3">
          <Select
            label="Status"
            name="status"
            value={form.status}
            onChange={(e) => handleFieldChange('status', e.target.value)}
            options={JOB_STATUS_OPTIONS}
            error={errors.status}
            disabled={submitting}
          />
          <Input
            label="Location (optional)"
            name="location"
            placeholder="e.g. Bengaluru"
            value={form.location}
            onChange={(e) => handleFieldChange('location', e.target.value)}
            error={errors.location}
            disabled={submitting}
          />
          <Input
            label="Deadline (optional)"
            name="applicationDeadline"
            type="date"
            value={form.applicationDeadline}
            onChange={(e) => handleFieldChange('applicationDeadline', e.target.value)}
            error={errors.applicationDeadline}
            disabled={submitting}
          />
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <Input
            label="Job URL (optional)"
            name="jobUrl"
            type="url"
            placeholder="https://careers.company.com/..."
            value={form.jobUrl}
            onChange={(e) => handleFieldChange('jobUrl', e.target.value)}
            error={errors.jobUrl}
            disabled={submitting}
          />
          <Input
            label="Applied date (optional)"
            name="appliedAt"
            type="date"
            value={form.appliedAt}
            onChange={(e) => handleFieldChange('appliedAt', e.target.value)}
            helperText={form.status === 'SAVED' ? 'Optional while saved' : 'Defaults to today when left blank'}
            disabled={submitting}
          />
        </div>

        <Textarea
          label="Job description (optional)"
          name="jobDescription"
          rows={4}
          placeholder="Paste key responsibilities, required stack, or eligibility notes..."
          value={form.jobDescription}
          onChange={(e) => handleFieldChange('jobDescription', e.target.value)}
          error={errors.jobDescription}
          disabled={submitting}
        />

        <Textarea
          label="Notes (optional)"
          name="notes"
          rows={2}
          placeholder="Referral contact, resume version used, follow-up reminder..."
          value={form.notes}
          onChange={(e) => handleFieldChange('notes', e.target.value)}
          error={errors.notes}
          disabled={submitting}
        />
      </form>
    </Modal>
  );
}
