import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertCircle,
  BarChart3,
  Clock,
  Eye,
  FileText,
  History,
  Info,
  RefreshCw,
  Sparkles,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  ConfirmDialog,
  EmptyState,
  Input,
  ProgressBar,
  Select,
  Skeleton,
  StatCard,
  Tabs,
  Textarea,
} from '@/components/ui';
import { AnalysisResultView } from '@/components/domain/resume/AnalysisResultView';
import {
  analyzeResume,
  deleteResume,
  getResumeAnalysisById,
  getResumeStats,
  listResumeAnalyses,
  listResumes,
  uploadResume,
} from '@/api/resumesApi';
import { extractApiError } from '@/api/axiosClient';
import { useToast } from '@/hooks';
import { cn } from '@/utils/cn';
import { formatDateTime } from '@/utils/revisionConstants';

const MAX_PDF_BYTES = 5 * 1024 * 1024; // 5 MB
const MIN_JD_LENGTH = 20;
const MAX_JD_LENGTH = 20000;

function formatFileSize(bytes) {
  const num = Number(bytes || 0);
  if (num < 1024) return `${num} B`;
  if (num < 1024 * 1024) return `${(num / 1024).toFixed(1)} KB`;
  return `${(num / (1024 * 1024)).toFixed(2)} MB`;
}

function getScoreTone(score) {
  if (score >= 75) return 'success';
  if (score >= 45) return 'warning';
  return 'danger';
}

function getParseStatusMeta(status) {
  switch (status) {
    case 'COMPLETED':
      return { label: 'Parsed', tone: 'success' };
    case 'FAILED':
      return { label: 'Failed', tone: 'danger' };
    default:
      return { label: 'Pending', tone: 'warning' };
  }
}

export function ResumeAnalyzerPage() {
  const { toast } = useToast();
  const fileInputRef = useRef(null);
  const analyzerSectionRef = useRef(null);
  const resultSectionRef = useRef(null);
  const scrollTimerRef = useRef(null);
  const historyFilterRef = useRef('');

  const [activeTab, setActiveTab] = useState('workspace');
  const [resumes, setResumes] = useState([]);
  const [analyses, setAnalyses] = useState([]);
  const [stats, setStats] = useState(null);
  const [statsError, setStatsError] = useState('');
  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [historyError, setHistoryError] = useState('');
  const [loadError, setLoadError] = useState('');

  // Upload state
  const [selectedFile, setSelectedFile] = useState(null);
  const [resumeTitle, setResumeTitle] = useState('');
  const [dragActive, setDragActive] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploadError, setUploadError] = useState('');
  const [uploadSuccess, setUploadSuccess] = useState('');

  // Analysis form state
  const [selectedResumeId, setSelectedResumeId] = useState('');
  const [jobTitle, setJobTitle] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [jobDescription, setJobDescription] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [analyzing, setAnalyzing] = useState(false);
  const [analyzeError, setAnalyzeError] = useState('');

  // Active detail view
  const [activeAnalysis, setActiveAnalysis] = useState(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  // History filter
  const [historyResumeFilter, setHistoryResumeFilter] = useState('');

  // Delete confirmation
  const [resumeToDelete, setResumeToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const scheduleScrollToResult = useCallback(() => {
    if (scrollTimerRef.current) {
      window.clearTimeout(scrollTimerRef.current);
    }
    scrollTimerRef.current = window.setTimeout(() => {
      resultSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 60);
  }, []);

  useEffect(() => () => {
    if (scrollTimerRef.current) {
      window.clearTimeout(scrollTimerRef.current);
    }
  }, []);

  const loadHistory = useCallback(async (resumeIdFilter) => {
    setHistoryLoading(true);
    setHistoryError('');
    try {
      const items = await listResumeAnalyses(resumeIdFilter || undefined);
      setAnalyses(items || []);
    } catch (err) {
      setHistoryError(extractApiError(err, 'Failed to load analysis history.').message);
    } finally {
      setHistoryLoading(false);
    }
  }, []);

  const loadAll = useCallback(async (filterOverride) => {
    const activeFilter = filterOverride !== undefined ? filterOverride : historyFilterRef.current;
    setLoading(true);
    setLoadError('');
    setStatsError('');
    setHistoryError('');

    const [resumeRes, statsRes, historyRes] = await Promise.allSettled([
      listResumes(),
      getResumeStats(),
      listResumeAnalyses(activeFilter || undefined),
    ]);

    const errors = [];

    if (resumeRes.status === 'fulfilled') {
      const items = resumeRes.value || [];
      setResumes(items);
      setSelectedResumeId((prev) => {
        if (prev && items.some((r) => String(r.id) === String(prev))) {
          return prev;
        }
        return items.length > 0 ? String(items[0].id) : '';
      });
    } else {
      errors.push(extractApiError(resumeRes.reason, 'Failed to load resumes.').message);
    }

    if (statsRes.status === 'fulfilled') {
      setStats(statsRes.value);
    } else {
      setStats(null);
      setStatsError(extractApiError(statsRes.reason, 'Failed to refresh resume statistics.').message);
    }

    if (historyRes.status === 'fulfilled') {
      setAnalyses(historyRes.value || []);
    } else {
      const msg = extractApiError(historyRes.reason, 'Failed to load analysis history.').message;
      setHistoryError(msg);
      errors.push(msg);
    }

    if (errors.length > 0) {
      setLoadError(errors[0]);
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    loadAll('');
  }, [loadAll]);

  const handleHistoryFilterChange = (nextFilter) => {
    historyFilterRef.current = nextFilter;
    setHistoryResumeFilter(nextFilter);
    loadHistory(nextFilter);
  };

  const validateAndPickFile = (file) => {
    setUploadError('');
    setUploadSuccess('');
    if (!file) {
      setSelectedFile(null);
      return;
    }

    const name = file.name || '';
    const isPdfExt = name.toLowerCase().endsWith('.pdf');
    if (!isPdfExt) {
      setSelectedFile(null);
      setUploadError('Only PDF files (.pdf) are supported.');
      return;
    }
    if (file.size === 0) {
      setSelectedFile(null);
      setUploadError('The selected file is empty.');
      return;
    }
    if (file.size > MAX_PDF_BYTES) {
      setSelectedFile(null);
      setUploadError('File exceeds the 5 MB limit. Please upload a smaller PDF.');
      return;
    }

    setSelectedFile(file);
  };

  const handleDrop = (event) => {
    event.preventDefault();
    event.stopPropagation();
    setDragActive(false);
    const file = event.dataTransfer?.files?.[0];
    validateAndPickFile(file);
  };

  const handleUploadSubmit = async (event) => {
    event.preventDefault();
    if (!selectedFile) {
      setUploadError('Please choose a PDF resume file to upload.');
      return;
    }

    setUploading(true);
    setUploadProgress(0);
    setUploadError('');
    setUploadSuccess('');

    try {
      const created = await uploadResume(selectedFile, resumeTitle, (progressEvent) => {
        if (progressEvent?.total) {
          const pct = Math.round((progressEvent.loaded * 100) / progressEvent.total);
          setUploadProgress(Math.min(100, Math.max(0, pct)));
        }
      });
      setUploadProgress(100);
      setSelectedFile(null);
      setResumeTitle('');
      if (fileInputRef.current) {
        fileInputRef.current.value = '';
      }
      setSelectedResumeId(String(created.id));
      setUploadSuccess(`Uploaded "${created.title || created.originalFilename}" and extracted text successfully.`);
      toast({ tone: 'success', title: 'Resume uploaded and parsed' });
      await loadAll();
    } catch (err) {
      const parsed = extractApiError(err, 'Failed to upload resume PDF.');
      setUploadError(parsed.message);
      toast({ tone: 'danger', title: 'Upload failed', description: parsed.message });
    } finally {
      setUploading(false);
    }
  };

  const handleSelectForAnalysis = (resumeId) => {
    setSelectedResumeId(String(resumeId));
    setActiveTab('workspace');
    setAnalyzeError('');
    analyzerSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  const handleDeleteConfirm = async () => {
    if (!resumeToDelete) return;
    setDeleting(true);
    try {
      const deletedId = resumeToDelete.id;
      await deleteResume(deletedId);
      toast({ tone: 'success', title: 'Resume deleted' });
      if (String(selectedResumeId) === String(deletedId)) {
        setSelectedResumeId('');
      }
      if (activeAnalysis && String(activeAnalysis.resumeId) === String(deletedId)) {
        setActiveAnalysis(null);
      }
      if (String(historyResumeFilter) === String(deletedId)) {
        historyFilterRef.current = '';
        setHistoryResumeFilter('');
        await loadAll('');
      } else {
        await loadAll();
      }
      setResumeToDelete(null);
    } catch (err) {
      const parsed = extractApiError(err, 'Failed to delete resume.');
      toast({ tone: 'danger', title: 'Delete failed', description: parsed.message });
    } finally {
      setDeleting(false);
    }
  };

  const validateAnalyzeForm = () => {
    const errors = {};
    if (!selectedResumeId) {
      errors.resumeId = 'Select an uploaded resume first.';
    }
    if (jobTitle.trim().length > 150) {
      errors.jobTitle = 'Job title must not exceed 150 characters.';
    }
    if (companyName.trim().length > 150) {
      errors.companyName = 'Company name must not exceed 150 characters.';
    }
    const jdTrimmed = jobDescription.trim();
    if (!jdTrimmed) {
      errors.jobDescription = 'Job description is required.';
    } else if (jdTrimmed.length < MIN_JD_LENGTH) {
      errors.jobDescription = `Enter at least ${MIN_JD_LENGTH} characters from the job description.`;
    } else if (jdTrimmed.length > MAX_JD_LENGTH) {
      errors.jobDescription = `Job description must not exceed ${MAX_JD_LENGTH} characters.`;
    }
    return errors;
  };

  const handleAnalyzeSubmit = async (event) => {
    event.preventDefault();
    setAnalyzeError('');
    const errors = validateAnalyzeForm();
    if (Object.keys(errors).length > 0) {
      setFormErrors(errors);
      return;
    }

    setFormErrors({});
    setAnalyzing(true);
    try {
      const detail = await analyzeResume(selectedResumeId, {
        jobTitle,
        companyName,
        jobDescription,
      });
      setActiveAnalysis(detail);
      toast({
        tone: 'success',
        title: 'Analysis completed',
        description: `${Math.round(detail.matchScore)}% deterministic skill overlap`,
      });
      await loadAll();
      scheduleScrollToResult();
    } catch (err) {
      const parsed = extractApiError(err, 'Failed to analyze resume.');
      setAnalyzeError(parsed.message);
      if (Object.keys(parsed.fieldErrorMap || {}).length > 0) {
        setFormErrors(parsed.fieldErrorMap);
      }
      toast({ tone: 'danger', title: 'Analysis failed', description: parsed.message });
    } finally {
      setAnalyzing(false);
    }
  };

  const handleOpenAnalysis = async (analysisId) => {
    setLoadingDetail(true);
    setActiveTab('workspace');
    try {
      const detail = await getResumeAnalysisById(analysisId);
      setActiveAnalysis(detail);
      scheduleScrollToResult();
    } catch (err) {
      const parsed = extractApiError(err, 'Failed to load analysis details.');
      toast({ tone: 'danger', title: 'Could not open analysis', description: parsed.message });
    } finally {
      setLoadingDetail(false);
    }
  };

  const resumeOptions = useMemo(
    () =>
      resumes.map((r) => ({
        value: String(r.id),
        label: r.title ? `${r.title} (${r.originalFilename})` : r.originalFilename,
      })),
    [resumes]
  );

  const historyFilterOptions = useMemo(
    () => [
      { value: '', label: 'All uploaded resumes' },
      ...resumes.map((r) => ({
        value: String(r.id),
        label: r.title || r.originalFilename,
      })),
    ],
    [resumes]
  );

  const tabs = [
    { id: 'workspace', label: 'Analyzer Workspace', icon: Sparkles },
    { id: 'history', label: 'Analysis History', icon: History, count: analyses.length },
  ];

  const latest = stats?.latestAnalysis || null;
  const averageDisplay =
    stats && stats.totalAnalyses > 0 ? `${Math.round(stats.averageMatchScore)}%` : '—';
  const latestDisplay = latest ? `${Math.round(latest.matchScore)}%` : '—';
  const latestSubtitle = latest
    ? [latest.jobTitle || 'Target role', latest.companyName || null].filter(Boolean).join(' · ')
    : 'No analyses yet';

  return (
    <div className="space-y-6 pb-8">
      {/* Page header */}
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">
            Resume Analyzer
          </h2>
          <p className="mt-1 text-sm text-ink-secondary">
            Upload PDF resumes and compare extracted skills against job descriptions using transparent, deterministic matching.
          </p>
        </div>

        <Button
          variant="secondary"
          size="sm"
          leftIcon={RefreshCw}
          onClick={() => loadAll()}
          disabled={loading}
        >
          Refresh
        </Button>
      </div>

      {/* Load error banner */}
      {loadError && !loading && (
        <Card className="border-danger/35 bg-danger/10">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 text-sm text-danger">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{loadError}</span>
            </div>
            <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={() => loadAll()}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* Stats refresh error notice */}
      {statsError && !loading && (
        <Card className="border-warning/35 bg-warning/10">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 text-xs text-warning">
              <AlertCircle aria-hidden="true" className="h-4 w-4 shrink-0" />
              <span>{statsError}</span>
            </div>
            <Button variant="secondary" size="sm" leftIcon={RefreshCw} onClick={() => loadAll()}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* KPI Row */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {loading ? (
          Array.from({ length: 4 }).map((_, idx) => (
            <Card key={idx} className="space-y-3 p-4">
              <Skeleton className="h-3 w-24" />
              <Skeleton className="h-7 w-14" />
              <Skeleton className="h-2.5 w-28" />
            </Card>
          ))
        ) : (
          <>
            <StatCard
              label="Uploaded Resumes"
              value={stats?.totalResumes ?? 0}
              subtitle="Stored securely as PDF"
              icon={FileText}
            />
            <StatCard
              label="Total Analyses"
              value={stats?.totalAnalyses ?? 0}
              subtitle="Saved JD comparisons"
              icon={BarChart3}
            />
            <StatCard
              label="Average Skill Match"
              value={averageDisplay}
              subtitle={
                stats?.totalAnalyses > 0
                  ? `Highest: ${Math.round(stats.highestMatchScore)}% overlap`
                  : 'Run an analysis to calculate'
              }
              icon={Sparkles}
            />
            <StatCard
              label="Latest Analysis"
              value={latestDisplay}
              subtitle={latestSubtitle}
              icon={Clock}
            />
          </>
        )}
      </div>

      {/* Tabs */}
      <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />

      {activeTab === 'workspace' ? (
        <div className="space-y-6">
          <div className="grid gap-6 lg:grid-cols-12">
            {/* Left column: Upload + Library */}
            <div className="space-y-6 lg:col-span-5">
              <Card>
                <CardHeader
                  title="Upload PDF Resume"
                  description="Text-based PDFs only, max 5 MB. Files are stored securely outside public assets."
                />
                <form onSubmit={handleUploadSubmit} className="space-y-4">
                  <Input
                    label="Resume Title (optional)"
                    placeholder="e.g. Backend SDE Resume v2"
                    value={resumeTitle}
                    onChange={(e) => setResumeTitle(e.target.value)}
                    maxLength={150}
                    disabled={uploading}
                  />

                  <div
                    role="button"
                    tabIndex={0}
                    onClick={() => fileInputRef.current?.click()}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        fileInputRef.current?.click();
                      }
                    }}
                    onDragOver={(e) => {
                      e.preventDefault();
                      setDragActive(true);
                    }}
                    onDragLeave={(e) => {
                      e.preventDefault();
                      setDragActive(false);
                    }}
                    onDrop={handleDrop}
                    className={cn(
                      'flex cursor-pointer flex-col items-center justify-center rounded-card border border-dashed px-4 py-6 text-center transition-colors duration-150',
                      dragActive
                        ? 'border-accent bg-accent/10'
                        : 'border-line-strong bg-elevated/40 hover:border-accent/60 hover:bg-elevated/70'
                    )}
                  >
                    <div className="mb-2.5 flex h-9 w-9 items-center justify-center rounded-full border border-line bg-card text-accent-text">
                      <Upload className="h-4 w-4" />
                    </div>
                    <p className="text-xs font-medium text-ink">
                      Drag and drop your PDF here, or click to browse
                    </p>
                    <p className="mt-1 text-[11px] text-ink-secondary">
                      Accepts .pdf · Up to 5 MB · No scanned image-only PDFs
                    </p>
                    <input
                      ref={fileInputRef}
                      type="file"
                      accept=".pdf,application/pdf"
                      className="hidden"
                      onClick={(e) => e.stopPropagation()}
                      onChange={(e) => validateAndPickFile(e.target.files?.[0])}
                      disabled={uploading}
                    />
                  </div>

                  {selectedFile && (
                    <div className="flex items-center justify-between gap-2 rounded-control border border-line bg-elevated px-3 py-2">
                      <div className="flex min-w-0 items-center gap-2">
                        <FileText className="h-4 w-4 shrink-0 text-accent-text" />
                        <div className="min-w-0">
                          <p className="truncate text-xs font-medium text-ink">
                            {selectedFile.name}
                          </p>
                          <p className="font-metric text-[11px] text-ink-secondary">
                            {formatFileSize(selectedFile.size)}
                          </p>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setSelectedFile(null);
                          if (fileInputRef.current) fileInputRef.current.value = '';
                        }}
                        disabled={uploading}
                        aria-label="Clear selected file"
                        className="rounded p-1 text-ink-secondary hover:bg-subtle hover:text-ink"
                      >
                        <X className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  )}

                  {uploading && (
                    <ProgressBar
                      value={uploadProgress}
                      max={100}
                      label="Uploading and parsing PDF..."
                      tone="accent"
                    />
                  )}

                  {uploadError && (
                    <div className="flex items-start gap-2 rounded-control border border-danger/35 bg-danger/10 px-3 py-2 text-xs text-danger">
                      <AlertCircle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                      <span>{uploadError}</span>
                    </div>
                  )}

                  {uploadSuccess && !uploadError && (
                    <div className="rounded-control border border-success/35 bg-success/10 px-3 py-2 text-xs text-success">
                      {uploadSuccess}
                    </div>
                  )}

                  <Button
                    type="submit"
                    className="w-full"
                    leftIcon={Upload}
                    loading={uploading}
                    disabled={!selectedFile || uploading}
                  >
                    Upload & Parse Resume
                  </Button>
                </form>
              </Card>

              <Card>
                <CardHeader
                  title="Resume Library"
                  description="Select a resume to run a JD comparison or remove older versions."
                  action={<Badge tone="neutral">{resumes.length}</Badge>}
                />

                {loading ? (
                  <div className="space-y-2.5">
                    {Array.from({ length: 3 }).map((_, idx) => (
                      <Skeleton key={idx} className="h-20 w-full" />
                    ))}
                  </div>
                ) : resumes.length === 0 ? (
                  <EmptyState
                    icon={FileText}
                    title="No resumes uploaded yet"
                    description="Upload your first PDF resume above to unlock skill-overlap analysis."
                  />
                ) : (
                  <div className="space-y-2.5">
                    {resumes.map((resume) => {
                      const statusMeta = getParseStatusMeta(resume.parseStatus);
                      const isSelected = String(selectedResumeId) === String(resume.id);
                      return (
                        <div
                          key={resume.id}
                          className={cn(
                            'rounded-control border p-3 transition-colors duration-150',
                            isSelected
                              ? 'border-accent/60 bg-accent/5'
                              : 'border-line bg-elevated/40 hover:border-line-strong'
                          )}
                        >
                          <div className="flex items-start justify-between gap-2">
                            <div className="min-w-0">
                              <p className="truncate text-sm font-medium text-ink">
                                {resume.title || resume.originalFilename}
                              </p>
                              {resume.title && (
                                <p className="truncate text-[11px] text-ink-secondary">
                                  {resume.originalFilename}
                                </p>
                              )}
                            </div>
                            <Badge tone={statusMeta.tone} dot>
                              {statusMeta.label}
                            </Badge>
                          </div>

                          <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 font-metric text-[11px] text-ink-secondary">
                            <span>{formatFileSize(resume.fileSizeBytes)}</span>
                            <span>{formatDateTime(resume.createdAt)}</span>
                            <span>
                              {resume.analysisCount}{' '}
                              {resume.analysisCount === 1 ? 'analysis' : 'analyses'}
                            </span>
                          </div>

                          <div className="mt-3 flex items-center gap-2">
                            <Button
                              variant={isSelected ? 'primary' : 'secondary'}
                              size="sm"
                              className="flex-1"
                              leftIcon={Sparkles}
                              onClick={() => handleSelectForAnalysis(resume.id)}
                            >
                              {isSelected ? 'Selected' : 'Analyze'}
                            </Button>
                            <Button
                              variant="ghost"
                              size="sm"
                              aria-label={`Delete ${resume.title || resume.originalFilename}`}
                              className="text-danger hover:bg-danger/10 hover:text-danger"
                              onClick={() => setResumeToDelete(resume)}
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </Button>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </Card>
            </div>

            {/* Right column: JD Analyzer */}
            <div ref={analyzerSectionRef} className="space-y-6 lg:col-span-7">
              <Card>
                <CardHeader
                  title="Job Description Analyzer"
                  description="Compare a stored resume against a target job description to surface matched and missing skills."
                />

                <form onSubmit={handleAnalyzeSubmit} className="space-y-4">
                  <Select
                    label="Select Resume"
                    value={selectedResumeId}
                    onChange={(e) => {
                      setSelectedResumeId(e.target.value);
                      setFormErrors((prev) => ({ ...prev, resumeId: undefined }));
                    }}
                    options={resumeOptions}
                    placeholder={
                      resumes.length === 0
                        ? 'Upload a resume first'
                        : 'Choose an uploaded resume'
                    }
                    error={formErrors.resumeId}
                    disabled={resumes.length === 0 || analyzing}
                  />

                  <div className="grid gap-4 sm:grid-cols-2">
                    <Input
                      label="Job Title (optional)"
                      placeholder="e.g. Java Backend Engineer"
                      value={jobTitle}
                      onChange={(e) => {
                        setJobTitle(e.target.value);
                        setFormErrors((prev) => ({ ...prev, jobTitle: undefined }));
                      }}
                      error={formErrors.jobTitle}
                      maxLength={150}
                      disabled={analyzing}
                    />
                    <Input
                      label="Company Name (optional)"
                      placeholder="e.g. Acme Corp"
                      value={companyName}
                      onChange={(e) => {
                        setCompanyName(e.target.value);
                        setFormErrors((prev) => ({ ...prev, companyName: undefined }));
                      }}
                      error={formErrors.companyName}
                      maxLength={150}
                      disabled={analyzing}
                    />
                  </div>

                  <Textarea
                    label="Job Description"
                    rows={8}
                    placeholder="Paste the technical requirements, required skills, and responsibilities from the job posting..."
                    value={jobDescription}
                    onChange={(e) => {
                      setJobDescription(e.target.value);
                      setFormErrors((prev) => ({ ...prev, jobDescription: undefined }));
                    }}
                    error={formErrors.jobDescription}
                    helperText={`${jobDescription.trim().length} / ${MAX_JD_LENGTH} characters (minimum ${MIN_JD_LENGTH})`}
                    disabled={analyzing}
                  />

                  <div className="flex items-start gap-2 rounded-control border border-line bg-elevated/50 px-3 py-2 text-[11px] leading-relaxed text-ink-secondary">
                    <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-secondary-text" />
                    <span>
                      Runs locally with a deterministic canonical skill dictionary (no external AI API keys required).
                      Scores indicate skill-keyword overlap only, not guaranteed ATS compatibility or selection odds.
                    </span>
                  </div>

                  {analyzeError && (
                    <div className="flex items-start gap-2 rounded-control border border-danger/35 bg-danger/10 px-3 py-2 text-xs text-danger">
                      <AlertCircle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                      <span>{analyzeError}</span>
                    </div>
                  )}

                  <Button
                    type="submit"
                    leftIcon={Sparkles}
                    loading={analyzing}
                    disabled={resumes.length === 0 || analyzing}
                  >
                    Analyze Resume
                  </Button>
                </form>
              </Card>

              <div ref={resultSectionRef}>
                {loadingDetail ? (
                  <Card className="space-y-4">
                    <Skeleton className="h-5 w-48" />
                    <Skeleton className="h-36 w-full" />
                    <Skeleton className="h-24 w-full" />
                  </Card>
                ) : activeAnalysis ? (
                  <AnalysisResultView analysis={activeAnalysis} />
                ) : (
                  <EmptyState
                    icon={BarChart3}
                    title="Analysis report will appear here"
                    description="Upload a resume, paste a job description, and run Analyze Resume to inspect skill overlap, gaps, strengths, and recommendations."
                  />
                )}
              </div>
            </div>
          </div>
        </div>
      ) : (
        /* History Tab */
        <Card>
          <CardHeader
            title="Analysis History"
            description="Review previously saved resume-to-JD comparisons."
            action={
              <div className="w-56">
                <Select
                  value={historyResumeFilter}
                  onChange={(e) => handleHistoryFilterChange(e.target.value)}
                  options={historyFilterOptions}
                  aria-label="Filter history by resume"
                />
              </div>
            }
          />

          {historyError && !historyLoading && (
            <div className="mb-4 flex flex-wrap items-center justify-between gap-3 rounded-control border border-danger/35 bg-danger/10 px-3 py-2 text-xs text-danger">
              <div className="flex items-center gap-2">
                <AlertCircle aria-hidden="true" className="h-3.5 w-3.5 shrink-0" />
                <span>{historyError}</span>
              </div>
              <Button
                variant="secondary"
                size="sm"
                leftIcon={RefreshCw}
                onClick={() => loadHistory(historyResumeFilter)}
              >
                Retry
              </Button>
            </div>
          )}

          {loading || historyLoading ? (
            <div className="space-y-2.5">
              {Array.from({ length: 4 }).map((_, idx) => (
                <Skeleton key={idx} className="h-14 w-full" />
              ))}
            </div>
          ) : analyses.length === 0 ? (
            <EmptyState
              icon={History}
              title="No saved analyses yet"
              description="Run a resume vs. job description analysis in the Workspace tab to build your history."
              action={
                <Button size="sm" onClick={() => setActiveTab('workspace')}>
                  Go to Analyzer Workspace
                </Button>
              }
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[680px] border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-line text-[11px] font-medium uppercase tracking-wide text-ink-secondary">
                    <th className="py-2.5 pr-4">Role & Company</th>
                    <th className="py-2.5 pr-4">Resume Used</th>
                    <th className="py-2.5 pr-4">Skill Match</th>
                    <th className="py-2.5 pr-4">Matched / Missing</th>
                    <th className="py-2.5 pr-4">Analyzed</th>
                    <th className="py-2.5 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-line">
                  {analyses.map((item) => {
                    const score = Number(item.matchScore ?? 0);
                    return (
                      <tr key={item.id} className="transition-colors hover:bg-elevated/40">
                        <td className="py-3 pr-4">
                          <p className="font-medium text-ink">
                            {item.jobTitle || 'Target Role'}
                          </p>
                          <p className="text-[11px] text-ink-secondary">
                            {item.companyName || 'Company not specified'}
                          </p>
                        </td>
                        <td className="py-3 pr-4">
                          <p className="max-w-[200px] truncate text-ink">
                            {item.resumeLabel || item.resumeFilename}
                          </p>
                        </td>
                        <td className="py-3 pr-4">
                          <Badge tone={getScoreTone(score)}>{Math.round(score)}%</Badge>
                        </td>
                        <td className="py-3 pr-4 font-metric text-ink-secondary">
                          <span className="text-success">{item.matchedCount}</span>
                          {' / '}
                          <span className="text-danger">{item.missingCount}</span>
                        </td>
                        <td className="py-3 pr-4 font-metric text-ink-secondary">
                          {formatDateTime(item.createdAt)}
                        </td>
                        <td className="py-3 text-right">
                          <Button
                            variant="secondary"
                            size="sm"
                            leftIcon={Eye}
                            onClick={() => handleOpenAnalysis(item.id)}
                          >
                            View details
                          </Button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      <ConfirmDialog
        open={Boolean(resumeToDelete)}
        onClose={() => !deleting && setResumeToDelete(null)}
        onConfirm={handleDeleteConfirm}
        title="Delete resume?"
        description={`This will permanently delete "${resumeToDelete?.title || resumeToDelete?.originalFilename || ''}", its stored PDF file, and all associated analysis history.`}
        confirmLabel="Delete resume"
        destructive
        loading={deleting}
      />
    </div>
  );
}
