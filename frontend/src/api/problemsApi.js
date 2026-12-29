import axiosClient from './axiosClient';

export async function listProblems(filters = {}) {
  const params = {};
  if (filters.difficulty) params.difficulty = filters.difficulty;
  if (filters.topic) params.topic = filters.topic;
  if (filters.status) params.status = filters.status;
  if (filters.search?.trim()) params.search = filters.search.trim();

  const { data } = await axiosClient.get('/problems', { params });
  return data.data; // ProblemResponse[]
}

export async function getProblemById(id) {
  const { data } = await axiosClient.get(`/problems/${id}`);
  return data.data;
}

export async function createProblem(payload) {
  const { data } = await axiosClient.post('/problems', payload);
  return data.data;
}

export async function updateProblem(id, payload) {
  const { data } = await axiosClient.put(`/problems/${id}`, payload);
  return data.data;
}

export async function deleteProblem(id) {
  await axiosClient.delete(`/problems/${id}`);
}

export async function getProblemStats() {
  const { data } = await axiosClient.get('/problems/stats');
  return data.data;
}
