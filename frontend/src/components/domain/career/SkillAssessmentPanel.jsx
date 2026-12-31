import { useEffect, useMemo, useState } from 'react';
import {
  FileText,
  RotateCcw,
  Save,
  ShieldCheck,
  SlidersHorizontal,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  EmptyState,
  Skeleton,
  Textarea,
} from '@/components/ui';
import {
  CONFIDENCE_META,
  MAX_ASSESSMENT_BATCH_SIZE,
  MAX_ASSESSMENT_NOTES_LENGTH,
  PRIORITY_TIER_META,
  PROFICIENCY_LEVELS,
  SKILL_CATEGORY_ORDER,
  getCategoryLabel,
  getProficiencyMeta,
} from '@/utils/careerConstants';
import { cn } from '@/utils/cn';

export function SkillAssessmentPanel({
  roleDetail = null,
  assessments = [],
  evidence = null,
  loading = false,
  saving = false,
  saveError = '',
  onSaveAssessments,
}) {
  const [drafts, setDrafts] = useState({});
  const [validationError, setValidationError] = useState('');

  const assessmentBySkillId = useMemo(() => {
    const map = new Map();
    assessments.forEach((row) => map.set(row.skillId, row));
    return map;
  }, [assessments]);

  // Reset local edits cleanly when server assessments or role changes
  useEffect(() => {
    const initial = {};
    const skills = roleDetail?.skills || [];
    skills.forEach((skill) => {
      const existing = assessmentBySkillId.get(skill.skillId);
      initial[skill.skillId] = {
        level: existing ? existing.selfAssessedLevel : 0,
        notes: existing?.notes || '',
      };
    });
    setDrafts(initial);
    setValidationError('');
  }, [roleDetail?.id, roleDetail?.skills, assessmentBySkillId]);

  const groupedSkills = useMemo(() => {
    const groups = new Map();
    (roleDetail?.skills || []).forEach((skill) => {
      const cat = skill.category || 'OTHER';
      if (!groups.has(cat)) groups.set(cat, []);
      groups.get(cat).push(skill);
    });
    return Array.from(groups.entries()).sort(([a], [b]) => {
      const ia = SKILL_CATEGORY_ORDER.indexOf(a);
      const ib = SKILL_CATEGORY_ORDER.indexOf(b);
      return (ia === -1 ? 999 : ia) - (ib === -1 ? 999 : ib);
    });
  }, [roleDetail?.skills]);

  const changedItems = useMemo(() => {
    const list = [];
    (roleDetail?.skills || []).forEach((skill) => {
      const draft = drafts[skill.skillId];
      if (!draft) return;
      const existing = assessmentBySkillId.get(skill.skillId);
      const prevLevel = existing ? existing.selfAssessedLevel : 0;
      const prevNotes = existing?.notes || '';
      const nextNotes = (draft.notes || '').trim();
      const changed =
        !existing
          ? draft.level > 0 || nextNotes.length > 0
          : draft.level !== prevLevel || nextNotes !== prevNotes.trim();
      if (changed) {
        list.push({
          skillId: skill.skillId,
          selfAssessedLevel: draft.level,
          notes: nextNotes || null,
        });
      }
    });
    return list;
  }, [roleDetail?.skills, drafts, assessmentBySkillId]);

  const handleReset = () => {
    const reset = {};
    (roleDetail?.skills || []).forEach((skill) => {
      const existing = assessmentBySkillId.get(skill.skillId);
      reset[skill.skillId] = {
        level: existing ? existing.selfAssessedLevel : 0,
        notes: existing?.notes || '',
      };
    });
    setDrafts(reset);
    setValidationError('');
  };

  const handleLevelChange = (skillId, level) => {
    setDrafts((prev) => ({
      ...prev,
      [skillId]: {
        ...(prev[skillId] || { level: 0, notes: '' }),
        level,
      },
    }));
    setValidationError('');
  };

  const handleNotesChange = (skillId, notes) => {
    setDrafts((prev) => ({
      ...prev,
      [skillId]: {
        ...(prev[skillId] || { level: 0, notes: '' }),
        notes,
      },
    }));
    setValidationError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setValidationError('');

    if (changedItems.length === 0) {
      setValidationError('Make at least one change before saving.');
      return;
    }
    if (changedItems.length > MAX_ASSESSMENT_BATCH_SIZE) {
      setValidationError(
        `Cannot update more than ${MAX_ASSESSMENT_BATCH_SIZE} skills in one request.`
      );
      return;
    }
    for (const item of changedItems) {
      if (item.selfAssessedLevel < 0 || item.selfAssessedLevel > 4) {
        setValidationError('Proficiency levels must be between 0 and 4.');
        return;
      }
      if (item.notes && item.notes.length > MAX_ASSESSMENT_NOTES_LENGTH) {
        setValidationError(
          `Notes must not exceed ${MAX_ASSESSMENT_NOTES_LENGTH} characters.`
        );
        return;
      }
    }

    await onSaveAssessments(changedItems);
  };

  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-24 w-full" />
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  if (!roleDetail || (roleDetail.skills || []).length === 0) {
    return (
      <EmptyState
        icon={SlidersHorizontal}
        title="No role skills to assess"
        description="Select a career role first to assess your current proficiency across its required skills."
      />
    );
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      {/* Sticky Summary & Save Bar */}
      <Card className="sticky top-2 z-10 border-line-strong bg-card/95 backdrop-blur-sm">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 className="font-heading text-sm font-semibold text-ink">
              Self-Assess Skills — {roleDetail.name}
            </h3>
            <p className="mt-0.5 text-xs text-ink-secondary">
              Rate each skill from 0 (None) to 4 (Advanced). Unverified self-assessments are
              tracked separately from verified evidence.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {changedItems.length > 0 && (
              <Badge tone="accent" dot>
                {changedItems.length} unsaved{' '}
                {changedItems.length === 1 ? 'change' : 'changes'}
              </Badge>
            )}
            <Button
              type="button"
              variant="ghost"
              size="sm"
              leftIcon={RotateCcw}
              disabled={changedItems.length === 0 || saving}
              onClick={handleReset}
            >
              Reset
            </Button>
            <Button
              type="submit"
              size="sm"
              leftIcon={Save}
              loading={saving}
              disabled={changedItems.length === 0}
            >
              Save Assessments
            </Button>
          </div>
        </div>

        {(validationError || saveError) && (
          <p
            role="alert"
            className="mt-3 rounded-control border border-danger/35 bg-danger/10 px-3 py-2 text-xs text-danger"
          >
            {validationError || saveError}
          </p>
        )}
      </Card>

      {/* Proficiency Legend */}
      <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-5">
        {PROFICIENCY_LEVELS.map((lvl) => (
          <div
            key={lvl.value}
            className="rounded-control border border-line bg-elevated px-3 py-2"
          >
            <p className="font-metric text-xs font-semibold text-ink">
              {lvl.value} · {lvl.label}
            </p>
            <p className="mt-0.5 text-[11px] leading-snug text-ink-secondary">
              {lvl.description}
            </p>
          </div>
        ))}
      </div>

      {/* Category Groups */}
      {groupedSkills.map(([category, skills]) => (
        <Card key={category}>
          <CardHeader
            title={getCategoryLabel(category)}
            description={`${skills.length} ${skills.length === 1 ? 'skill' : 'skills'} in this category`}
          />
          <div className="divide-y divide-line">
            {skills.map((skill) => {
              const draft = drafts[skill.skillId] || { level: 0, notes: '' };
              const existing = assessmentBySkillId.get(skill.skillId);
              const ev = evidence?.skillsBySlug?.[skill.slug] || null;
              const tierMeta = PRIORITY_TIER_META[skill.priorityTier] || PRIORITY_TIER_META.CORE;
              const confMeta =
                CONFIDENCE_META[ev?.confidence || existing?.confidence || 'NONE'] ||
                CONFIDENCE_META.NONE;
              const verifiedLevel =
                ev?.verifiedEvidenceLevel ?? existing?.verifiedEvidenceLevel ?? 0;
              const mentionedInResume =
                ev?.mentionedInResume ?? existing?.mentionedInResume ?? false;

              const isDirty =
                !existing
                  ? draft.level > 0 || (draft.notes || '').trim().length > 0
                  : draft.level !== existing.selfAssessedLevel ||
                    (draft.notes || '').trim() !== (existing.notes || '').trim();

              return (
                <div key={skill.skillId} className="py-4 first:pt-0 last:pb-0">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <h4 className="font-heading text-sm font-semibold text-ink">
                          {skill.name}
                        </h4>
                        <Badge tone={tierMeta.tone}>{tierMeta.label}</Badge>
                        <Badge tone="neutral">
                          Target {skill.requiredLevel}/4 ({skill.requiredLevelLabel})
                        </Badge>
                        {isDirty && <Badge tone="accent">Modified</Badge>}
                      </div>
                      {skill.description && (
                        <p className="mt-1 text-xs text-ink-secondary">
                          {skill.description}
                        </p>
                      )}
                      <div className="mt-2 flex flex-wrap items-center gap-2 text-[11px] text-ink-secondary">
                        <span className="inline-flex items-center gap-1 font-metric">
                          <ShieldCheck className="h-3.5 w-3.5 text-secondary-text" />
                          Verified: {verifiedLevel}/4
                        </span>
                        <Badge tone={confMeta.tone}>{confMeta.shortLabel} conf.</Badge>
                        {mentionedInResume && (
                          <Badge tone="neutral">
                            <FileText className="h-3 w-3" />
                            On resume (unverified)
                          </Badge>
                        )}
                      </div>
                    </div>

                    {/* 0–4 Level Selector Buttons */}
                    <div className="flex flex-col items-start gap-1.5 sm:items-end">
                      <span className="text-[11px] text-ink-secondary">
                        Self-assessed: <strong className="text-ink">{getProficiencyMeta(draft.level).label}</strong>
                      </span>
                      <div
                        role="group"
                        aria-label={`Proficiency level for ${skill.name}`}
                        className="inline-flex overflow-hidden rounded-control border border-line bg-elevated"
                      >
                        {PROFICIENCY_LEVELS.map((lvl) => {
                          const active = draft.level === lvl.value;
                          return (
                            <button
                              key={lvl.value}
                              type="button"
                              aria-pressed={active}
                              title={`${lvl.value} · ${lvl.label}: ${lvl.description}`}
                              onClick={() => handleLevelChange(skill.skillId, lvl.value)}
                              className={cn(
                                'font-metric border-r border-line px-3 py-1.5 text-xs font-medium transition-colors duration-150 last:border-r-0',
                                active
                                  ? 'bg-accent-solid font-semibold text-on-accent'
                                  : 'text-ink-secondary hover:bg-subtle hover:text-ink'
                              )}
                            >
                              {lvl.value}
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  </div>

                  {/* Optional Assessment Notes */}
                  <div className="mt-3">
                    <Textarea
                      id={`assessment-notes-${skill.skillId}`}
                      label={`Notes for ${skill.name} (optional)`}
                      rows={2}
                      maxLength={MAX_ASSESSMENT_NOTES_LENGTH}
                      placeholder="Projects built, topics studied, or specific areas you want to strengthen..."
                      value={draft.notes}
                      onChange={(e) => handleNotesChange(skill.skillId, e.target.value)}
                      helperText={`${(draft.notes || '').length}/${MAX_ASSESSMENT_NOTES_LENGTH}`}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </Card>
      ))}
    </form>
  );
}
