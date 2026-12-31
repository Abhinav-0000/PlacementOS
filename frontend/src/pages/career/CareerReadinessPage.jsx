import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  BookmarkPlus,
  Gauge,
  History,
  Layers,
  RefreshCw,
  Target,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Select,
  Skeleton,
  Tabs,
} from '@/components/ui';
import { ReadinessOverviewPanel } from '@/components/domain/career/ReadinessOverviewPanel';
import { RoleComparisonPanel } from '@/components/domain/career/RoleComparisonPanel';
import { ReadinessHistoryPanel } from '@/components/domain/career/ReadinessHistoryPanel';
import {
  compareCareerReadiness,
  createReadinessSnapshot,
  getCareerEvidence,
  getCareerProfile,
  getCareerReadiness,
  getCareerRoleDetail,
  listCareerRoles,
  listReadinessSnapshots,
} from '@/api/careerApi';
import { extractApiError } from '@/api/axiosClient';
import { useToast } from '@/hooks';

export function CareerReadinessPage() {
  const { toast } = useToast();
  const roleFetchSeqRef = useRef(0);

  const [activeTab, setActiveTab] = useState('overview');

  // Bootstrap state
  const [roles, setRoles] = useState([]);
  const [profile, setProfile] = useState(null);
  const [comparisons, setComparisons] = useState([]);
  const [compareError, setCompareError] = useState('');
  const [bootLoading, setBootLoading] = useState(true);
  const [bootError, setBootError] = useState('');

  // Currently inspected role
  const [activeRoleId, setActiveRoleId] = useState(null);

  // Role-scoped data
  const [readiness, setReadiness] = useState(null);
  const [snapshots, setSnapshots] = useState([]);
  const [evidence, setEvidence] = useState(null);
  const [roleDetail, setRoleDetail] = useState(null);
  const [roleLoading, setRoleLoading] = useState(false);
  const [roleErrors, setRoleErrors] = useState({
    readiness: '',
    snapshots: '',
  });

  // Explicit snapshot confirmation & mutation state
  const [confirmSnapshotOpen, setConfirmSnapshotOpen] = useState(false);
  const [savingSnapshot, setSavingSnapshot] = useState(false);

  const loadRoleData = useCallback(async (roleId) => {
    if (!roleId) return;
    const seq = ++roleFetchSeqRef.current;
    setRoleLoading(true);
    setRoleErrors({ readiness: '', snapshots: '' });

    const [readinessRes, snapshotsRes, evidenceRes, detailRes] = await Promise.allSettled([
      getCareerReadiness(roleId),
      listReadinessSnapshots(roleId),
      getCareerEvidence(roleId),
      getCareerRoleDetail(roleId),
    ]);

    if (seq !== roleFetchSeqRef.current) return;

    const nextErrors = { readiness: '', snapshots: '' };

    if (readinessRes.status === 'fulfilled') {
      setReadiness(readinessRes.value);
    } else {
      setReadiness(null);
      nextErrors.readiness = extractApiError(
        readinessRes.reason,
        'Could not load readiness score.'
      ).message;
    }

    if (snapshotsRes.status === 'fulfilled') {
      setSnapshots(snapshotsRes.value || []);
    } else {
      setSnapshots([]);
      nextErrors.snapshots = extractApiError(
        snapshotsRes.reason,
        'Could not load readiness history.'
      ).message;
    }

    if (evidenceRes.status === 'fulfilled') {
      setEvidence(evidenceRes.value);
    } else {
      setEvidence(null);
    }

    if (detailRes.status === 'fulfilled') {
      setRoleDetail(detailRes.value);
    } else {
      setRoleDetail(null);
    }

    setRoleErrors(nextErrors);
    setRoleLoading(false);
  }, []);

  const loadComparisons = useCallback(async () => {
    setCompareError('');
    try {
      const list = await compareCareerReadiness();
      setComparisons(list || []);
    } catch (err) {
      setCompareError(extractApiError(err, 'Could not load role comparison.').message);
    }
  }, []);

  const loadBootstrap = useCallback(async () => {
    setBootLoading(true);
    setBootError('');
    setCompareError('');

    const [rolesRes, profileRes, compareRes] = await Promise.allSettled([
      listCareerRoles(),
      getCareerProfile(),
      compareCareerReadiness(),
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

    if (compareRes.status === 'fulfilled') {
      setComparisons(compareRes.value || []);
    } else {
      setCompareError(
        extractApiError(compareRes.reason, 'Could not load role comparison.').message
      );
    }

    const initialRoleId = loadedProfile?.targetRoleId || loadedRoles[0]?.id || null;
    setActiveRoleId(initialRoleId);
    setBootLoading(false);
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

  const handleSaveSnapshot = async () => {
    if (!activeRoleId) return;
    setConfirmSnapshotOpen(false);
    setSavingSnapshot(true);
    try {
      const created = await createReadinessSnapshot(activeRoleId);
      setSnapshots((prev) => [created, ...prev]);
      toast({
        title: 'Readiness snapshot saved',
        description: `${created.roleName} · ${created.overallScore.toFixed(1)} / 100`,
        tone: 'success',
      });
    } catch (err) {
      const apiErr = extractApiError(err, 'Failed to save readiness snapshot.');
      toast({ title: 'Snapshot failed', description: apiErr.message, tone: 'error' });
    } finally {
      setSavingSnapshot(false);
    }
  };

  const handleRefresh = async () => {
    await Promise.allSettled([
      activeRoleId ? loadRoleData(activeRoleId) : Promise.resolve(),
      loadComparisons(),
    ]);
  };

  const handleInspectRole = (roleId) => {
    setActiveRoleId(roleId);
    setActiveTab('overview');
  };

  const tabs = useMemo(
    () => [
      { id: 'overview', label: 'Overview', icon: Gauge },
      {
        id: 'compare',
        label: 'Role Comparison',
        icon: Layers,
        count: comparisons.length || undefined,
      },
      {
        id: 'history',
        label: 'History & Snapshots',
        icon: History,
        count: snapshots.length || undefined,
      },
    ],
    [comparisons.length, snapshots.length]
  );

  if (bootLoading) {
    return (
      <div className="space-y-5">
        <Skeleton className="h-24 w-full" />
        <Skeleton className="h-10 w-full max-w-md" />
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          {Array.from({ length: 5 }).map((_, idx) => (
            <Skeleton key={idx} className="h-24 w-full" />
          ))}
        </div>
        <Skeleton className="h-72 w-full" />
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
                Unable to load Career Readiness Engine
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
    <div className="space-y-6 pb-8">
      {/* Header Card */}
      <Card className="p-5">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="font-heading text-lg font-semibold text-ink">
                Career Readiness Dashboard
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
                <Badge tone="secondary">Previewing {activeRole?.name}</Badge>
              )}
            </div>
            <p className="mt-1 text-xs text-ink-secondary">
              Explainable readiness scores across your role pillars, side-by-side role comparison,
              and explicit historical snapshot tracking.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {roles.length > 0 && (
              <div className="w-56">
                <Select
                  aria-label="Select role for readiness"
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
            <Link to="/skill-gap">
              <Button variant="ghost" size="sm" leftIcon={Target}>
                Skill Gap
              </Button>
            </Link>
            <Button
              variant="secondary"
              size="sm"
              leftIcon={RefreshCw}
              loading={roleLoading}
              onClick={handleRefresh}
            >
              Refresh
            </Button>
            <Button
              size="sm"
              leftIcon={BookmarkPlus}
              disabled={!activeRoleId}
              loading={savingSnapshot}
              onClick={() => setConfirmSnapshotOpen(true)}
            >
              Save Snapshot
            </Button>
          </div>
        </div>
      </Card>

      {/* No saved target profile banner */}
      {!profile && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-card border border-warning/35 bg-warning/10 px-4 py-3 text-xs text-ink">
          <p>
            You haven&apos;t saved a target career profile yet. Previewing{' '}
            <strong>{activeRole?.name || 'default role'}</strong> — set your target role and study
            hours in the Skill Gap workspace.
          </p>
          <Link to="/skill-gap">
            <Button variant="secondary" size="sm">
              Set Target Role
            </Button>
          </Link>
        </div>
      )}

      {/* Navigation Tabs */}
      <div className="overflow-x-auto pb-1">
        <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />
      </div>

      {/* Active Panel */}
      {activeTab === 'overview' && (
        <ReadinessOverviewPanel
          readiness={readiness}
          evidence={evidence}
          roleDetail={roleDetail}
          loading={roleLoading && !readiness}
          error={roleErrors.readiness}
          savingSnapshot={savingSnapshot}
          onRetry={() => activeRoleId && loadRoleData(activeRoleId)}
          onRequestSaveSnapshot={() => setConfirmSnapshotOpen(true)}
        />
      )}

      {activeTab === 'compare' && (
        <RoleComparisonPanel
          comparisons={comparisons}
          activeRoleId={activeRoleId}
          targetRoleId={profile?.targetRoleId || null}
          loading={false}
          error={compareError}
          onRetry={loadComparisons}
          onInspectRole={handleInspectRole}
        />
      )}

      {activeTab === 'history' && (
        <ReadinessHistoryPanel
          snapshots={snapshots}
          roleName={activeRole?.name || ''}
          loading={roleLoading && snapshots.length === 0}
          error={roleErrors.snapshots}
          savingSnapshot={savingSnapshot}
          onRetry={() => activeRoleId && loadRoleData(activeRoleId)}
          onRequestSaveSnapshot={() => setConfirmSnapshotOpen(true)}
        />
      )}

      {/* Explicit Snapshot Confirmation */}
      <ConfirmDialog
        open={confirmSnapshotOpen}
        onClose={() => setConfirmSnapshotOpen(false)}
        onConfirm={handleSaveSnapshot}
        loading={savingSnapshot}
        title="Save readiness snapshot?"
        description={`Capture your current ${activeRole?.name || 'role'} readiness score (${
          readiness ? readiness.overallScore.toFixed(1) : 'current'
        }/100) and pillar breakdown into your history log. Snapshots are never overwritten.`}
        confirmLabel="Save Snapshot"
      />
    </div>
  );
}
