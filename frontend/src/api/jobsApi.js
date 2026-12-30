import axiosClient from './axiosClient';

export async function listJobApplications(filters = {}) {
  const params = {};
  if (filters.search?.trim()) params.search = filters.search.trim();
  if (filters.status) params.status = filters.status;
  if (filters.location) params.location = filters.location;
  if (filters.sortBy) params.sortBy = filters.sortBy;
  if (filters.sortDir) params.sortDir = filters.sortDir;

  const { data } = await axiosClient.get('/jobs', { params });
  return data.data; // JobApplicationResponse[]
}

export async function getJobApplicationById(id) {
  const { data } = await axiosClient.get(`/jobs/${id}`);
  return data.data; // JobApplicationDetailResponse
}

export async function createJobApplication(payload) {
  const { data } = await axiosClient.post('/jobs', payload);
  return data.data; // JobApplicationDetailResponse
}

export async function updateJobApplication(id, payload) {
  const { data } = await axiosClient.put(`/jobs/${id}`, payload);
  return data.data; // JobApplicationDetailResponse
}

export async function updateJobApplicationStatus(id, { status, note = null }) {
  const { data } = await axiosClient.patch(`/jobs/${id}/status`, { status, note });
  return data.data; // JobApplicationDetailResponse
}

export async function deleteJobApplication(id) {
  await axiosClient.delete(`/jobs/${id}`);
}

export async function getJobAnalytics(rangeDays = 90) {
  const { data } = await axiosClient.get('/jobs/analytics', { params: { rangeDays } });
  return data.data; // JobAnalyticsResponse
}

export async function addInterviewRound(applicationId, payload) {
  const { data } = await axiosClient.post(`/jobs/${applicationId}/rounds`, payload);
  return data.data; // JobRoundResponse
}

export async function updateInterviewRound(applicationId, roundId, payload) {
  const { data } = await axiosClient.put(`/jobs/${applicationId}/rounds/${roundId}`, payload);
  return data.data; // JobRoundResponse
}

export async function deleteInterviewRound(applicationId, roundId) {
  await axiosClient.delete(`/jobs/${applicationId}/rounds/${roundId}`);
}
