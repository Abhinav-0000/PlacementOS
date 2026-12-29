import axiosClient from './axiosClient';

export async function getDueRevisions() {
  const { data } = await axiosClient.get('/revisions/due');
  return data.data; // { timezone, overdue, dueToday, awaitingFirstReview }
}

export async function getUpcomingRevisions(days = 30) {
  const { data } = await axiosClient.get('/revisions/upcoming', { params: { days } });
  return data.data; // RevisionItemResponse[]
}

export async function getRevisionStats() {
  const { data } = await axiosClient.get('/revisions/stats');
  return data.data; // RevisionStatsResponse
}

export async function getRevisionHistory(problemId) {
  const params = problemId ? { problemId } : {};
  const { data } = await axiosClient.get('/revisions/history', { params });
  return data.data; // RevisionHistoryResponse[]
}

export async function submitRevision(problemId, payload) {
  const { data } = await axiosClient.post(`/revisions/${problemId}/review`, payload);
  return data.data; // RevisionSubmissionResponse
}
