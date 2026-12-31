import axiosClient from './axiosClient';

/**
 * Career Intelligence Engine API client (Phases 7A–7C).
 * Identity is always derived server-side from the authenticated JWT principal.
 * Never pass a userId from the frontend.
 */

export async function listCareerRoles() {
  const { data } = await axiosClient.get('/career/roles');
  return data.data; // CareerRoleResponse[]
}

export async function getCareerRoleDetail(roleId) {
  const { data } = await axiosClient.get(`/career/roles/${roleId}`);
  return data.data; // CareerRoleDetailResponse
}

export async function getCareerRoleSkills(roleId) {
  const { data } = await axiosClient.get(`/career/roles/${roleId}/skills`);
  return data.data; // RoleSkillResponse[]
}

export async function getCareerProfile() {
  const { data } = await axiosClient.get('/career/profile');
  return data.data; // CareerProfileResponse
}

export async function updateCareerProfile({ roleId, weeklyStudyHours }) {
  const payload = {
    roleId: Number(roleId),
    weeklyStudyHours:
      weeklyStudyHours === '' || weeklyStudyHours === null || weeklyStudyHours === undefined
        ? null
        : Number(weeklyStudyHours),
  };
  const { data } = await axiosClient.put('/career/profile', payload);
  return data.data; // CareerProfileResponse
}

export async function listSkillAssessments() {
  const { data } = await axiosClient.get('/career/assessments');
  return data.data; // SkillAssessmentResponse[]
}

export async function upsertSkillAssessments(items) {
  const { data } = await axiosClient.put('/career/assessments', { items });
  return data.data; // SkillAssessmentResponse[]
}

export async function getCareerEvidence(roleId) {
  const params = roleId ? { roleId } : undefined;
  const { data } = await axiosClient.get('/career/evidence', { params });
  return data.data; // CareerEvidenceResponse
}

export async function getSkillGap(roleId) {
  const params = roleId ? { roleId } : undefined;
  const { data } = await axiosClient.get('/career/skill-gap', { params });
  return data.data; // SkillGapReport
}

export async function getRoadmap(roleId) {
  const params = roleId ? { roleId } : undefined;
  const { data } = await axiosClient.get('/career/roadmap', { params });
  return data.data; // RoadmapPlanResult
}

export async function generateRoadmap(roleId) {
  // Pass roleId exclusively in the request body when specified to avoid query/body conflicts
  const body = roleId ? { roleId: Number(roleId) } : {};
  const { data } = await axiosClient.post('/career/roadmap/generate', body);
  return data.data; // RoadmapPlanResult
}

export async function updateRoadmapItemStatus(itemId, status) {
  const { data } = await axiosClient.patch(`/career/roadmap/items/${itemId}`, { status });
  return data.data; // RoadmapPlanResult.PlannedRoadmapItem
}

export async function getCareerReadiness(roleId) {
  const params = roleId ? { roleId } : undefined;
  const { data } = await axiosClient.get('/career/readiness', { params });
  return data.data; // CareerReadinessResult
}

export async function compareCareerReadiness() {
  const { data } = await axiosClient.get('/career/readiness/compare');
  return data.data; // CareerReadinessResult[]
}

export async function createReadinessSnapshot(roleId) {
  // Pass roleId exclusively in the request body when specified to avoid query/body conflicts
  const body = roleId ? { roleId: Number(roleId) } : {};
  const { data } = await axiosClient.post('/career/readiness/snapshots', body);
  return data.data; // ReadinessSnapshotResponse
}

export async function listReadinessSnapshots(roleId) {
  const params = roleId ? { roleId } : undefined;
  const { data } = await axiosClient.get('/career/readiness/snapshots', { params });
  return data.data; // ReadinessSnapshotResponse[]
}
