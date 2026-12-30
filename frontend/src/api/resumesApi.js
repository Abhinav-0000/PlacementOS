import axiosClient from './axiosClient';

export async function uploadResume(file, title = '', onUploadProgress) {
  const formData = new FormData();
  formData.append('file', file);
  if (title?.trim()) {
    formData.append('title', title.trim());
  }

  const { data } = await axiosClient.post('/resumes/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress,
  });
  return data.data; // ResumeResponse
}

export async function listResumes() {
  const { data } = await axiosClient.get('/resumes');
  return data.data; // ResumeResponse[]
}

export async function getResumeById(id) {
  const { data } = await axiosClient.get(`/resumes/${id}`);
  return data.data; // ResumeResponse
}

export async function deleteResume(id) {
  await axiosClient.delete(`/resumes/${id}`);
}

export async function analyzeResume(resumeId, payload) {
  const { data } = await axiosClient.post(`/resumes/${resumeId}/analyze`, {
    jobTitle: payload.jobTitle?.trim() || null,
    companyName: payload.companyName?.trim() || null,
    jobDescription: payload.jobDescription?.trim() || '',
  });
  return data.data; // ResumeAnalysisDetailResponse
}

export async function listResumeAnalyses(resumeId) {
  const params = resumeId ? { resumeId } : undefined;
  const { data } = await axiosClient.get('/resumes/analyses', { params });
  return data.data; // ResumeAnalysisSummaryResponse[]
}

export async function getResumeAnalysisById(analysisId) {
  const { data } = await axiosClient.get(`/resumes/analyses/${analysisId}`);
  return data.data; // ResumeAnalysisDetailResponse
}

export async function getResumeStats() {
  const { data } = await axiosClient.get('/resumes/stats');
  return data.data; // ResumeStatsResponse
}
