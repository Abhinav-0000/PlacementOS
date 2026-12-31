import { useEffect, useState } from 'react';
import { CheckCircle2, Clock, Compass, Eye, Layers, Target } from 'lucide-react';
import { Badge, Button, Card, CardHeader, EmptyState, Input } from '@/components/ui';
import {
  MAX_WEEKLY_STUDY_HOURS,
  MIN_WEEKLY_STUDY_HOURS,
} from '@/utils/careerConstants';
import { formatDateTime } from '@/utils/revisionConstants';
import { cn } from '@/utils/cn';

export function RoleSelectorPanel({
  roles = [],
  profile = null,
  activeRoleId = null,
  onSelectPreviewRole,
  onSaveProfile,
  saving = false,
  saveError = '',
}) {
  const [selectedRoleId, setSelectedRoleId] = useState(
    profile?.targetRoleId || activeRoleId || ''
  );
  const [weeklyStudyHours, setWeeklyStudyHours] = useState(
    profile?.weeklyStudyHours ?? 10
  );
  const [validationError, setValidationError] = useState('');

  useEffect(() => {
    if (profile?.targetRoleId) {
      setSelectedRoleId(profile.targetRoleId);
      setWeeklyStudyHours(profile.weeklyStudyHours ?? 10);
    } else if (activeRoleId && !selectedRoleId) {
      setSelectedRoleId(activeRoleId);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [profile?.targetRoleId, profile?.weeklyStudyHours, activeRoleId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setValidationError('');

    if (!selectedRoleId) {
      setValidationError('Please select a target career role.');
      return;
    }

    const parsedHours = Number(weeklyStudyHours);
    if (
      weeklyStudyHours === '' ||
      !Number.isInteger(parsedHours) ||
      parsedHours < MIN_WEEKLY_STUDY_HOURS ||
      parsedHours > MAX_WEEKLY_STUDY_HOURS
    ) {
      setValidationError(
        `Weekly study hours must be a whole number between ${MIN_WEEKLY_STUDY_HOURS} and ${MAX_WEEKLY_STUDY_HOURS}.`
      );
      return;
    }

    await onSaveProfile({
      roleId: Number(selectedRoleId),
      weeklyStudyHours: parsedHours,
    });
  };

  if (roles.length === 0) {
    return (
      <EmptyState
        icon={Compass}
        title="No career roles available"
        description="The career catalogue returned no roles. Try refreshing the page or check backend connectivity."
      />
    );
  }

  const isDirty =
    !profile ||
    Number(selectedRoleId) !== profile.targetRoleId ||
    Number(weeklyStudyHours) !== profile.weeklyStudyHours;

  return (
    <div className="space-y-6">
      {/* Saved Profile & Weekly Study Hours Form */}
      <Card>
        <CardHeader
          title="Career Profile"
          description={
            profile
              ? 'Your saved target role and study pace power roadmap duration estimates and default analysis.'
              : 'No career profile configured yet. Select a target role and weekly study pace to get started.'
          }
          action={
            profile ? (
              <Badge tone="success" dot>
                Target saved
              </Badge>
            ) : (
              <Badge tone="warning" dot>
                Setup required
              </Badge>
            )
          }
        />

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid gap-4 md:grid-cols-3">
            <div className="md:col-span-2">
              <p className="mb-1.5 text-xs font-medium text-ink-secondary">
                Selected Target Role
              </p>
              <div className="flex min-h-[38px] items-center justify-between gap-2 rounded-control border border-line bg-elevated px-3 py-2 text-sm text-ink">
                <span className="truncate font-medium">
                  {roles.find((r) => r.id === Number(selectedRoleId))?.name ||
                    'Choose a role card below'}
                </span>
                {profile?.targetRoleId === Number(selectedRoleId) && (
                  <Badge tone="accent">Saved</Badge>
                )}
              </div>
              {profile?.updatedAt && (
                <p className="mt-1 text-[11px] text-ink-secondary">
                  Last updated {formatDateTime(profile.updatedAt)}
                </p>
              )}
            </div>

            <div>
              <Input
                id="career-weekly-hours"
                label="Weekly Study Hours (1–80)"
                type="number"
                min={MIN_WEEKLY_STUDY_HOURS}
                max={MAX_WEEKLY_STUDY_HOURS}
                step={1}
                value={weeklyStudyHours}
                onChange={(e) => {
                  setWeeklyStudyHours(e.target.value);
                  setValidationError('');
                }}
                helperText="Used to estimate roadmap weeks."
              />
            </div>
          </div>

          {(validationError || saveError) && (
            <p
              role="alert"
              className="rounded-control border border-danger/35 bg-danger/10 px-3 py-2 text-xs text-danger"
            >
              {validationError || saveError}
            </p>
          )}

          <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
            <p className="text-xs text-ink-secondary">
              You can preview any role below without changing your saved target role.
            </p>
            <Button
              type="submit"
              loading={saving}
              disabled={!selectedRoleId || (!isDirty && Boolean(profile))}
              leftIcon={CheckCircle2}
            >
              {profile ? 'Update Career Profile' : 'Save Career Profile'}
            </Button>
          </div>
        </form>
      </Card>

      {/* Career Roles Grid */}
      <div>
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="font-heading text-sm font-semibold text-ink">
              Available Career Roles
            </h3>
            <p className="text-xs text-ink-secondary">
              Click a role card to select it as your target profile or preview its skill gap.
            </p>
          </div>
          <span className="font-metric text-xs text-ink-secondary">
            {roles.length} tracks
          </span>
        </div>

        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {roles.map((role) => {
            const isFormSelected = Number(selectedRoleId) === role.id;
            const isSavedTarget = profile?.targetRoleId === role.id;
            const isActivePreview = activeRoleId === role.id;

            return (
              <div
                key={role.id}
                role="button"
                tabIndex={0}
                aria-pressed={isFormSelected}
                onClick={() => {
                  setSelectedRoleId(role.id);
                  setValidationError('');
                }}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    setSelectedRoleId(role.id);
                    setValidationError('');
                  }
                }}
                className={cn(
                  'group flex h-full cursor-pointer flex-col rounded-card border bg-card p-5 text-left transition-colors duration-150 ease-smooth focus:outline-none focus:ring-2 focus:ring-accent/40',
                  isFormSelected
                    ? 'border-accent bg-accent/5'
                    : 'border-line hover:border-line-strong'
                )}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-control border border-line bg-elevated text-accent-text">
                    <Target className="h-4 w-4" />
                  </div>
                  <div className="flex flex-wrap items-center justify-end gap-1.5">
                    {isSavedTarget && (
                      <Badge tone="success" dot>
                        Target
                      </Badge>
                    )}
                    {isFormSelected && !isSavedTarget && (
                      <Badge tone="accent">Selected</Badge>
                    )}
                  </div>
                </div>

                <h4 className="mt-3 font-heading text-sm font-semibold text-ink">
                  {role.name}
                </h4>
                {role.tagline && (
                  <p className="mt-0.5 text-xs font-medium text-secondary-text">
                    {role.tagline}
                  </p>
                )}
                {role.description && (
                  <p className="mt-2 flex-1 text-xs leading-relaxed text-ink-secondary">
                    {role.description}
                  </p>
                )}

                <div className="mt-4 flex flex-wrap items-center gap-3 border-t border-line pt-3 text-[11px] text-ink-secondary">
                  <span className="inline-flex items-center gap-1 font-metric">
                    <Layers className="h-3 w-3" />
                    {role.skillCount} skills ({role.coreSkillCount} core)
                  </span>
                  <span className="inline-flex items-center gap-1 font-metric">
                    <Clock className="h-3 w-3" />
                    DSA target {role.dsaTargetPoints} pts
                  </span>
                </div>

                <div className="mt-3 flex items-center justify-between gap-2">
                  <span className="text-[11px] font-medium text-ink-secondary">
                    {role.code}
                  </span>
                  <Button
                    type="button"
                    size="sm"
                    variant={isActivePreview ? 'secondary' : 'ghost'}
                    leftIcon={Eye}
                    onClick={(e) => {
                      e.stopPropagation();
                      onSelectPreviewRole(role.id);
                    }}
                  >
                    {isActivePreview ? 'Viewing' : 'Inspect Gaps'}
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
