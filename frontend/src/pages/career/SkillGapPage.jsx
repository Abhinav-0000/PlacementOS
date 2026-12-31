import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  Compass,
  Map as MapIcon,
  RefreshCw,
  ShieldCheck,
  SlidersHorizontal,
  Target,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  Select,
  Skeleton,
  Tabs,
} from '@/components/ui';
import { RoleSelectorPanel } from '@/components/domain/career/RoleSelectorPanel';
import { SkillAssessmentPanel } from '@/components/domain/career/SkillAssessmentPanel';
import { SkillGapPanel } from '@/components/domain/career/SkillGapPanel';
import { EvidenceBreakdownPanel } from '@/components/domain/career/EvidenceBreakdownPanel';
import { RoadmapPanel } from '@/components/domain/career/RoadmapPanel';
import {
  generateRoadmap,
  getCareerEvidence,
  getCareerProfile,
  getCareerRoleDetail,
  getRoadmap,
  getSkillGap,
  listCareerRoles,
  listSkillAssessments,
  updateCareerProfile,
  updateRoadmapItemStatus,
  upsertSkillAssessments,
} from '@/api/careerApi';
import { extractApiError } from '@/api/axiosClient';
import { useToast } from '@/hooks';

export function SkillGapPage() {
  const { toast } = useToast();
  const roleFetchSeqRef = useRef(0);

  const [activeTab, setActiveTab] = useState('roles');

  // Bootstrap state
  const [roles, setRoles] = useState([]);
  const [profile, setProfile] = useState(null);
  const [assessments, setAssessments] = useState([]);
  const [bootLoading, setBootLoading] = useState(true);
  const [bootError, setBootError] = useState('');

  // Currently inspected role (defaults to saved profile targetRoleId, else first role)
  const [activeRoleId, setActiveRoleId] = useState(null);

  // Role-scoped data
  const [roleDetail, setRoleDetail] = useState(null);
  const [evidence, setEvidence] = useState(null);
  const [skillGap, setSkillGap] = useState(null);
  const [roadmap, setRoadmap] = useState(null);
  const [roleLoading, setRoleLoading] = useState(false);
  const [roleErrors, setRoleErrors] = useState({
    detail: '',
    evidence: '',
    skillGap: '',
    roadmap: '',
  });

  // Mutation states
  const [savingProfile, setSavingProfile] = useState(false);
  const [profileSaveError, setProfileSaveError] = useState('');
  const [savingAssessments, setSavingAssessments] = useState(false);
  const [assessmentSaveError, setAssessmentSaveError] = useState('');
  const [generatingRoadmap, setGeneratingRoadmap] = useState(false);
  const [updatingItemId, setUpdatingItemId] = useState(null);

  const loadRoleData = useCallback(async (roleId) => {
    if (!roleId) return;
    const seq = ++roleFetchSeqRef.current;
    setRoleLoading(true);
    setRoleErrors({ detail: '', evidence: '', skillGap: '', roadmap: '' });

    const [detailRes, evidenceRes, gapRes, roadmapRes] = await Promise.allSettled([
      getCareerRoleDetail(roleId),
      getCareerEvidence(roleId),
      getSkillGap(roleId),
      getRoadmap(roleId),
    ]);

    // Ignore stale responses if the user switched roles quickly
    if (seq !== roleFetchSeqRef.current) return;

    const nextErrors = { detail: '', evidence: '', skillGap: '', roadmap: '' };

    if (detailRes.status === 'fulfilled') {
      setRoleDetail(detailRes.value);
    } else {
      setRoleDetail(null);
      nextErrors.detail = extractApiError(detailRes.reason, 'Could not load role skills.').message;
    }

    if (evidenceRes.status === 'fulfilled') {
      setEvidence(evidenceRes.value);
    } else {
      setEvidence(null);
      nextErrors.evidence = extractApiError(evidenceRes.reason, 'Could not load evidence report.').message;
    }

    if (gapRes.status === 'fulfilled') {
      setSkillGap(gapRes.value);
    } else {
      setSkillGap(null);
      nextErrors.skillGap = extractApiError(gapRes.reason, 'Could not load skill gap analysis.').message;
    }

    if (roadmapRes.status === 'fulfilled') {
      setRoadmap(roadmapRes.value);
    } else {
      setRoadmap(null);
      nextErrors.roadmap = extractApiError(roadmapRes.reason, 'Could not load learning roadmap.').message;
    }

    setRoleErrors(nextErrors);
    setRoleLoading(false);
  }, []);

  const loadBootstrap = useCallback(async () => {
    setBootLoading(true);
    setBootError('');

    const [rolesRes, profileRes, assessmentsRes] = await Promise.allSettled([
      listCareerRoles(),
      getCareerProfile(),
      listSkillAssessments(),
    ]);

    if (rolesRes.status === 'rejected') {
      setBootError(
        extractApiError(rolesRes.reason, 'Unable to load career roles from the backend.').message
      );
      setBootLoading(false);
      return;
    }

    const loadedRoles = rolesRes.value || [];
    setRoles(loadedRoles);

    let loadedProfile = null;
    if (profileRes.status === 'fulfilled') {
      loadedProfile = profileRes.value;
      setProfile(loadedProfile);
    } else {
      const apiErr = extractApiError(profileRes.reason);
      // 404 PROFILE_NOT_FOUND is expected for first-time users
      if (apiErr.status === 404 && apiErr.errorCode === 'PROFILE_NOT_FOUND') {
        setProfile(null);
      } else if (apiErr.status !== 401) {
        toast({
          title: 'Could not load career profile',
          description: apiErr.message,
          tone: 'warning',
        });
      }
    }

    if (assessmentsRes.status === 'fulfilled') {
      setAssessments(assessmentsRes.value || []);
    } else {
      const apiErr = extractApiError(assessmentsRes.reason);
      if (apiErr.status !== 401) {
        toast({
          title: 'Could not load skill assessments',
          description: apiErr.message,
          tone: 'warning',
        });
      }
    }

    const initialRoleId = loadedProfile?.targetRoleId || loadedRoles[0]?.id || null;
    setActiveRoleId(initialRoleId);
    setBootLoading(false);

    if (loadedProfile?.targetRoleId) {
      setActiveTab('gap');
    }
  }, [toast]);

  useEffect(() => {
    loadBootstrap();
  }, [loadBootstrap]);

  useEffect(() => {
    if (!bootLoading && activeRoleId) {
      loadRoleData(activeRoleId);
    }
  }, [bootLoading, activeRoleId, loadRoleData]);

  const activeRole = useMemo(
    () => roles.find((r) => r.id === activeRoleId) || null,
    [roles, activeRoleId]
  );

  const handleSaveProfile = async ({ roleId, weeklyStudyHours }) => {
    setSavingProfile(true);
    setProfileSaveError('');
    try {
      const saved = await updateCareerProfile({ roleId, weeklyStudyHours });
      setProfile(saved);
      const roleChanged = saved.targetRoleId !== activeRoleId;
      setActiveRoleId(saved.targetRoleId);
      if (!roleChanged) {
        // Refresh roadmap timeline estimates with updated weeklyStudyHours
        await loadRoleData(saved.targetRoleId);
      }
      toast({
        title: 'Career profile saved',
        description: `${saved.targetRoleName} · ${saved.weeklyStudyHours} hrs/week`,
        tone: 'success',
      });
    } catch (error) {
      const apiErr = extractApiError(error, 'Failed to save career profile.');
      setProfileSaveError(apiErr.message);
      toast({ title: 'Save failed', description: apiErr.message, tone: 'error' });
    } finally {
      setSavingProfile(false);
    }
  };

  const handleSaveAssessments = async (items) => {
    setSavingAssessments(true);
    setAssessmentSaveError('');
    try {
      const updated = await upsertSkillAssessments(items);
      setAssessments(updated || []);
      // Re-fetch role-scoped evidence, gap, and roadmap so calculations stay authoritative
      if (activeRoleId) {
        await loadRoleData(activeRoleId);
      }
      toast({
        title: 'Skill assessments updated',
        description: `${items.length} ${items.length === 1 ? 'skill' : 'skills'} saved and gap analysis refreshed.`,
        tone: 'success',
      });
    } catch (error) {
      const apiErr = extractApiError(error, 'Failed to save skill assessments.');
      setAssessmentSaveError(apiErr.message);
      toast({ title: 'Assessment save failed', description: apiErr.message, tone: 'error' });
    } finally {
      setSavingAssessments(false);
    }
  };

  const handleGenerateRoadmap = async () => {
    if (!activeRoleId) return;
    setGeneratingRoadmap(true);
    try {
      const generated = await generateRoadmap(activeRoleId);
      setRoadmap(generated);
      // Refresh evidence quietly so completedInRoadmap flags stay in sync
      getCareerEvidence(activeRoleId)
        .then((ev) => setEvidence(ev))
        .catch(() => {});
      toast({
        title: 'Learning roadmap ready',
        description: `${generated.totalItems} step(s) ordered for ${generated.roleName}.`,
        tone: 'success',
      });
    } catch (error) {
      const apiErr = extractApiError(error, 'Failed to generate roadmap.');
      toast({
        title: apiErr.errorCode === 'ROADMAP_CONFLICT' ? 'Concurrent update' : 'Generation failed',
        description: apiErr.message,
        tone: 'error',
      });
    } finally {
      setGeneratingRoadmap(false);
    }
  };

  const handleUpdateRoadmapStatus = async (itemId, nextStatus) => {
    if (!activeRoleId) return;
    setUpdatingItemId(itemId);
    try {
      await updateRoadmapItemStatus(itemId, nextStatus);
      // Always re-fetch roadmap so live downstream prerequisite blocking updates immediately
      const [freshRoadmap, freshEvidence] = await Promise.allSettled([
        getRoadmap(activeRoleId),
        getCareerEvidence(activeRoleId),
      ]);
      if (freshRoadmap.status === 'fulfilled') {
        setRoadmap(freshRoadmap.value);
      }
      if (freshEvidence.status === 'fulfilled') {
        setEvidence(freshEvidence.value);
      }
      toast({
        title: 'Roadmap updated',
        description: `Step marked as ${nextStatus.replaceAll('_', ' ')}. Dependency states refreshed.`,
        tone: 'success',
      });
    } catch (error) {
      const apiErr = extractApiError(error, 'Failed to update roadmap step status.');
      toast({ title: 'Update failed', description: apiErr.message, tone: 'error' });
    } finally {
      setUpdatingItemId(null);
    }
  };

  const handleSelectPreviewRole = (roleId) => {
    setActiveRoleId(roleId);
    setActiveTab('gap');
  };

  const tabs = useMemo(
    () => [
      { id: 'roles', label: 'Roles & Profile', icon: Compass, count: roles.length || undefined },
      {
        id: 'assessments',
        label: 'Assessments',
        icon: SlidersHorizontal,
        count: roleDetail?.skills?.length || undefined,
      },
      {
        id: 'gap',
        label: 'Skill Gap',
        icon: Target,
        count: skillGap ? skillGap.missingCount + skillGap.needsImprovementCount : undefined,
      },
      { id: 'evidence', label: 'Evidence', icon: ShieldCheck },
      {
        id: 'roadmap',
        label: 'Roadmap',
        icon: MapIcon,
        count: roadmap?.totalItems || undefined,
      },
    ],
    [roles.length, roleDetail?.skills?.length, skillGap, roadmap?.totalItems]
  );

  if (bootLoading) {
    return (
      <div className="space-y-5">
        <Skeleton className="h-24 w-full" />
        <Skeleton className="h-10 w-full max-w-xl" />
        <div className="grid gap-4 md:grid-cols-3">
          <Skeleton className="h-44 w-full" />
          <Skeleton className="h-44 w-full" />
          <Skeleton className="h-44 w-full" />
        </div>
      </div>
    );
  }

  if (bootError) {
    return (
      <Card className="border-danger/35 bg-danger/5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-danger" />
            <div>
              <p className="text-sm font-medium text-ink">
                Unable to load Career Intelligence workspace
              </p>
              <p className="mt-0.5 text-xs text-ink-secondary">{bootError}</p>
            </div>
          </div>
          <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={loadBootstrap}>
            Retry
          </Button>
        </div>
      </Card>
    );
  }

  const isPreviewingNonTarget =
    Boolean(profile) && Boolean(activeRoleId) && profile.targetRoleId !== activeRoleId;

  return (
    <div className="space-y-6">
      {/* Workspace Header */}
      <Card className="p-5">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="font-heading text-lg font-semibold text-ink">
                Career Intelligence & Skill Gap
              </h1>
              {profile ? (
                <Badge tone="success" dot>
                  Target: {profile.targetRoleName}
                </Badge>
              ) : (
                <Badge tone="warning" dot>
                  No target role saved
                </Badge>
              )}
              {isPreviewingNonTarget && (
                <Badge tone="secondary">
                  Previewing {activeRole?.name}
                </Badge>
              )}
            </div>
            <p className="mt-1 text-xs text-ink-secondary">
              Compare your self-assessments and verified evidence against role benchmarks, and
              manage a prerequisite-ordered learning roadmap.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {roles.length > 0 && (
              <div className="w-56">
                <Select
                  aria-label="Inspect career role"
                  value={activeRoleId || ''}
                  onChange={(e) => setActiveRoleId(Number(e.target.value))}
                  options={roles.map((role) => ({
                    value: role.id,
                    label:
                      profile?.targetRoleId === role.id
                        ? `${role.name} (Target)`
                        : role.name,
                  }))}
                />
              </div>
            )}
            <Button
              variant="secondary"
              size="sm"
              leftIcon={RefreshCw}
              loading={roleLoading}
              onClick={() => activeRoleId && loadRoleData(activeRoleId)}
            >
              Refresh
            </Button>
          </div>
        </div>
      </Card>

      {/* Navigation Tabs */}
      <div className="overflow-x-auto pb-1">
        <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />
      </div>

      {/* Active Panel */}
      {activeTab === 'roles' && (
        <RoleSelectorPanel
          roles={roles}
          profile={profile}
          activeRoleId={activeRoleId}
          onSelectPreviewRole={handleSelectPreviewRole}
          onSaveProfile={handleSaveProfile}
          saving={savingProfile}
          saveError={profileSaveError}
        />
      )}

      {activeTab === 'assessments' && (
        <SkillAssessmentPanel
          roleDetail={roleDetail}
          assessments={assessments}
          evidence={evidence}
          loading={roleLoading && !roleDetail}
          saving={savingAssessments}
          saveError={assessmentSaveError}
          onSaveAssessments={handleSaveAssessments}
        />
      )}

      {activeTab === 'gap' && (
        <SkillGapPanel
          skillGap={skillGap}
          loading={roleLoading && !skillGap}
          error={roleErrors.skillGap}
          onRetry={() => activeRoleId && loadRoleData(activeRoleId)}
          onGoToAssessments={() => setActiveTab('assessments')}
          onGoToRoadmap={() => setActiveTab('roadmap')}
        />
      )}

      {activeTab === 'evidence' && (
        <EvidenceBreakdownPanel
          evidence={evidence}
          roleDetail={roleDetail}
          loading={roleLoading && !evidence}
          error={roleErrors.evidence}
          onRetry={() => activeRoleId && loadRoleData(activeRoleId)}
        />
      )}

      {activeTab === 'roadmap' && (
        <RoadmapPanel
          roadmap={roadmap}
          roleName={activeRole?.name || ''}
          loading={roleLoading && !roadmap}
          error={roleErrors.roadmap}
          generating={generatingRoadmap}
          updatingItemId={updatingItemId}
          onRetry={() => activeRoleId && loadRoleData(activeRoleId)}
          onGenerate={handleGenerateRoadmap}
          onUpdateStatus={handleUpdateRoadmapStatus}
        />
      )}
    </div>
  );
}
