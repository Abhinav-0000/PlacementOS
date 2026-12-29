import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { Button, Input, Modal, Select, Textarea } from '@/components/ui';
import { extractApiError } from '@/api/axiosClient';
import {
  DIFFICULTY_OPTIONS,
  STATUS_OPTIONS,
  SUGGESTED_TOPICS,
  isSafeHttpUrl,
} from '@/utils/dsaConstants';

function createInitialForm(problem) {
  if (problem) {
    return {
      title: problem.title || '',
      problemUrl: problem.problemUrl || '',
      difficulty: problem.difficulty || 'MEDIUM',
      topic: problem.topic || '',
      status: problem.status || 'SOLVED',
      dateSolved: problem.dateSolved || '',
      notes: problem.notes || '',
    };
  }
  return {
    title: '',
    problemUrl: '',
    difficulty: 'MEDIUM',
    topic: '',
    status: 'ATTEMPTED',
    dateSolved: '',
    notes: '',
  };
}

export function ProblemFormModal({ open, onClose, onSubmit, problem = null, existingTopics = [] }) {
  const isEditing = Boolean(problem);
  const [form, setForm] = useState(() => createInitialForm(problem));
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (open) {
      setForm(createInitialForm(problem));
      setErrors({});
      setFormError('');
    }
  }, [open, problem]);

  const topicChoices = Array.from(new Set([...existingTopics, ...SUGGESTED_TOPICS])).sort((a, b) =>
    a.localeCompare(b)
  );

  const validate = () => {
    const next = {};
    const title = form.title.trim();
    if (!title) {
      next.title = 'Title is required.';
    } else if (title.length < 2 || title.length > 180) {
      next.title = 'Title must be between 2 and 180 characters.';
    }

    const topic = form.topic.trim();
    if (!topic) {
      next.topic = 'Topic is required.';
    } else if (topic.length < 2 || topic.length > 80) {
      next.topic = 'Topic must be between 2 and 80 characters.';
    }

    const url = form.problemUrl.trim();
    if (url && !isSafeHttpUrl(url)) {
      next.problemUrl = 'URL must start with http:// or https://';
    }

    if (form.notes.length > 5000) {
      next.notes = 'Notes must not exceed 5000 characters.';
    }

    return next;
  };

  const handleFieldChange = (field, value) => {
    setForm((prev) => {
      const next = { ...prev, [field]: value };
      if (field === 'status' && value !== 'SOLVED') {
        next.dateSolved = '';
      }
      return next;
    });
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: '' }));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    const validation = validate();
    setErrors(validation);
    if (Object.keys(validation).length > 0) return;

    const payload = {
      title: form.title.trim(),
      problemUrl: form.problemUrl.trim() || null,
      difficulty: form.difficulty,
      topic: form.topic.trim(),
      status: form.status,
      notes: form.notes.trim() || null,
      dateSolved: form.status === 'SOLVED' && form.dateSolved ? form.dateSolved : null,
    };

    setSubmitting(true);
    try {
      await onSubmit(payload);
      onClose();
    } catch (err) {
      const apiErr = extractApiError(err, 'Could not save problem. Please try again.');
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
      title={isEditing ? 'Edit DSA problem' : 'Add DSA problem'}
      description={
        isEditing
          ? 'Update problem status, notes, or metadata.'
          : 'Log a problem to track your preparation honestly.'
      }
      size="lg"
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={submitting}>
            Cancel
          </Button>
          <Button type="submit" form="dsa-problem-form" loading={submitting}>
            {isEditing ? 'Save changes' : 'Add problem'}
          </Button>
        </>
      }
    >
      <form id="dsa-problem-form" onSubmit={handleSubmit} noValidate className="space-y-4">
        {formError && (
          <div
            role="alert"
            className="flex items-start gap-2 rounded-control border border-danger/35 bg-danger/10 px-3 py-2.5 text-xs text-danger"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        <Input
          label="Problem title"
          name="title"
          placeholder="e.g. Longest Substring Without Repeating Characters"
          value={form.title}
          onChange={(e) => handleFieldChange('title', e.target.value)}
          error={errors.title}
          disabled={submitting}
          autoFocus
        />

        <div className="grid gap-3 sm:grid-cols-2">
          <Input
            label="Topic"
            name="topic"
            list="dsa-topic-suggestions"
            placeholder="e.g. Sliding Window"
            value={form.topic}
            onChange={(e) => handleFieldChange('topic', e.target.value)}
            error={errors.topic}
            disabled={submitting}
          />
          <datalist id="dsa-topic-suggestions">
            {topicChoices.map((topic) => (
              <option key={topic} value={topic} />
            ))}
          </datalist>

          <Input
            label="Problem URL (optional)"
            name="problemUrl"
            type="url"
            placeholder="https://leetcode.com/problems/..."
            value={form.problemUrl}
            onChange={(e) => handleFieldChange('problemUrl', e.target.value)}
            error={errors.problemUrl}
            disabled={submitting}
          />
        </div>

        <div className="grid gap-3 sm:grid-cols-3">
          <Select
            label="Difficulty"
            name="difficulty"
            value={form.difficulty}
            onChange={(e) => handleFieldChange('difficulty', e.target.value)}
            options={DIFFICULTY_OPTIONS}
            error={errors.difficulty}
            disabled={submitting}
          />

          <Select
            label="Status"
            name="status"
            value={form.status}
            onChange={(e) => handleFieldChange('status', e.target.value)}
            options={STATUS_OPTIONS}
            error={errors.status}
            disabled={submitting}
          />

          <Input
            label="Date solved (optional)"
            name="dateSolved"
            type="date"
            value={form.dateSolved}
            onChange={(e) => handleFieldChange('dateSolved', e.target.value)}
            disabled={submitting || form.status !== 'SOLVED'}
            helperText={form.status === 'SOLVED' ? 'Defaults to today if empty' : 'Available when solved'}
          />
        </div>

        <Textarea
          label="Notes & approach (optional)"
          name="notes"
          rows={4}
          placeholder="Key intuition, time/space complexity, mistakes to avoid next time..."
          value={form.notes}
          onChange={(e) => handleFieldChange('notes', e.target.value)}
          error={errors.notes}
          disabled={submitting}
        />
      </form>
    </Modal>
  );
}
