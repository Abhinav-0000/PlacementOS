package com.placementos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.resume.AnalyzeResumeRequest;
import com.placementos.dto.resume.ResumeAnalysisDetailResponse;
import com.placementos.dto.resume.ResumeAnalysisSummaryResponse;
import com.placementos.dto.resume.ResumeResponse;
import com.placementos.dto.resume.ResumeStatsResponse;
import com.placementos.entity.ResumeAnalysis;
import com.placementos.entity.ResumeDocument;
import com.placementos.entity.ResumeParseStatus;
import com.placementos.entity.User;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.ResumeAnalysisRepository;
import com.placementos.repository.ResumeRepository;
import com.placementos.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

@Service
public class ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};
    private static final Pattern UNSAFE_TITLE_CHARS =
            Pattern.compile("[\\p{Cntrl}\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]");

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository analysisRepository;
    private final UserRepository userRepository;
    private final ResumeStorageService storageService;
    private final PdfTextExtractorService pdfTextExtractor;
    private final SkillMatchingEngine skillMatchingEngine;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public ResumeService(
            ResumeRepository resumeRepository,
            ResumeAnalysisRepository analysisRepository,
            UserRepository userRepository,
            ResumeStorageService storageService,
            PdfTextExtractorService pdfTextExtractor,
            SkillMatchingEngine skillMatchingEngine,
            ObjectMapper objectMapper,
            TransactionTemplate transactionTemplate
    ) {
        this.resumeRepository = resumeRepository;
        this.analysisRepository = analysisRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.pdfTextExtractor = pdfTextExtractor;
        this.skillMatchingEngine = skillMatchingEngine;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Intentionally NOT @Transactional at the outer method boundary so CPU-intensive PDF
     * validation/extraction and disk writes do not hold a JDBC connection open.
     * File cleanup is registered via TransactionSynchronization.afterCompletion so both
     * in-method failures and commit-time rollbacks remove the uploaded PDF without masking
     * the original database exception.
     */
    public ResumeResponse uploadResume(Long userId, MultipartFile file, String title) {
        // 1. Validate size, extension, MIME type, and actual %PDF- magic bytes outside DB transaction
        byte[] bytes = storageService.readAndValidatePdf(file);
        String sanitizedFilename = storageService.sanitizeFilename(file.getOriginalFilename());
        String sanitizedTitle = sanitizeTitle(title);

        // 2. Extract and validate readable text via PDFBox outside DB transaction
        String extractedText = pdfTextExtractor.extractText(bytes);

        // 3. Persist file securely using a UUID filename outside public frontend directories
        String storageKey = storageService.savePdf(bytes);

        // 4. Short DB transaction strictly for persistence + rollback-safe file cleanup
        AtomicBoolean rollbackCleanupRegistered = new AtomicBoolean(false);
        try {
            return transactionTemplate.execute(status -> {
                if (TransactionSynchronizationManager.isSynchronizationActive()) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int completionStatus) {
                            if (completionStatus != TransactionSynchronization.STATUS_COMMITTED) {
                                deleteFileSafely(storageKey, null);
                            }
                        }
                    });
                    rollbackCleanupRegistered.set(true);
                }

                User owner = userRepository.findById(userId)
                        .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

                ResumeDocument document = new ResumeDocument(owner, sanitizedFilename, storageKey, (long) bytes.length);
                if (sanitizedTitle != null) {
                    document.setTitle(sanitizedTitle);
                }
                document.setExtractedText(extractedText);
                document.setParseStatus(ResumeParseStatus.COMPLETED);

                ResumeDocument saved = resumeRepository.saveAndFlush(document);
                return ResumeResponse.from(saved, 0L);
            });
        } catch (RuntimeException | Error ex) {
            if (!rollbackCleanupRegistered.get()) {
                deleteFileSafely(storageKey, ex);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<ResumeResponse> listResumes(Long userId) {
        List<ResumeDocument> resumes = resumeRepository.findAllByUser_IdOrderByCreatedAtDesc(userId);
        if (resumes.isEmpty()) {
            return List.of();
        }

        // Single grouped COUNT query avoids N+1 database round-trips
        Map<Long, Long> countsByResume = new HashMap<>();
        for (ResumeAnalysisRepository.ResumeAnalysisCount row : analysisRepository.countGroupedByResumeId(userId)) {
            countsByResume.put(row.getResumeId(), row.getTotal());
        }

        return resumes.stream()
                .map(resume -> ResumeResponse.from(resume, countsByResume.getOrDefault(resume.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeResponse getResume(Long userId, Long resumeId) {
        ResumeDocument resume = findOwnedResume(userId, resumeId);
        long count = analysisRepository.countByResume_IdAndUser_Id(resume.getId(), userId);
        return ResumeResponse.from(resume, count);
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        ResumeDocument resume = findOwnedResumeForUpdate(userId, resumeId);
        String storageKey = resume.getStorageKey();

        analysisRepository.deleteAllByResume_IdAndUser_Id(resumeId, userId);
        resumeRepository.delete(resume);

        // Delete physical PDF only after DB commit succeeds so rollbacks never lose a live file
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteFileSafely(storageKey, null);
                }
            });
        } else {
            deleteFileSafely(storageKey, null);
        }
    }

    @Transactional
    public ResumeAnalysisDetailResponse analyzeResume(Long userId, Long resumeId, AnalyzeResumeRequest request) {
        ResumeDocument resume = findOwnedResumeForUpdate(userId, resumeId);

        SkillMatchingEngine.AnalysisResult result = skillMatchingEngine.analyze(
                resume.getExtractedText(),
                request.jobDescription()
        );

        String jobTitle = trimOrNull(request.jobTitle());
        String companyName = trimOrNull(request.companyName());

        ResumeAnalysis analysis = new ResumeAnalysis(
                resume.getUser(),
                resume,
                jobTitle,
                companyName,
                request.jobDescription().trim(),
                result.matchScore(),
                toJson(result.matchedSkills()),
                toJson(result.missingSkills()),
                toJson(result.recommendations())
        );
        analysis.setResumeSkills(toJson(result.resumeSkills()));
        analysis.setJobSkills(toJson(result.jobSkills()));
        analysis.setStrengths(toJson(result.strengths()));
        analysis.setProjectHighlights(toJson(result.projectHighlights()));
        analysis.setEducationHighlights(toJson(result.educationHighlights()));
        analysis.setExperienceHighlights(toJson(result.experienceHighlights()));
        analysis.setScoreExplanation(truncate(result.explanation(), 700));

        ResumeAnalysis saved = analysisRepository.save(analysis);
        return toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ResumeAnalysisSummaryResponse> listAnalyses(Long userId, Long resumeId) {
        List<ResumeAnalysis> analyses;
        if (resumeId != null) {
            // Confirm resume ownership before returning filtered history
            findOwnedResume(userId, resumeId);
            analyses = analysisRepository.findAllByUserIdAndResumeIdWithResumeOrderByCreatedAtDesc(userId, resumeId);
        } else {
            analyses = analysisRepository.findAllByUserIdWithResumeOrderByCreatedAtDesc(userId);
        }

        return analyses.stream()
                .map(a -> new ResumeAnalysisSummaryResponse(
                        a.getId(),
                        a.getResume().getId(),
                        displayLabel(a.getResume()),
                        a.getResume().getOriginalFilename(),
                        a.getJobTitle(),
                        a.getCompanyName(),
                        a.getMatchScore(),
                        fromJson(a.getMatchedSkills()).size(),
                        fromJson(a.getMissingSkills()).size(),
                        a.getCreatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeAnalysisDetailResponse getAnalysisDetail(Long userId, Long analysisId) {
        ResumeAnalysis analysis = analysisRepository.findByIdAndUserIdWithResume(analysisId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume analysis not found"));
        return toDetailResponse(analysis);
    }

    @Transactional(readOnly = true)
    public ResumeStatsResponse getStats(Long userId) {
        long totalResumes = resumeRepository.countByUser_Id(userId);
        ResumeAnalysisRepository.ResumeAnalysisAggregate agg = analysisRepository.getAggregateStats(userId);

        long totalAnalyses = agg == null ? 0L : agg.getTotalAnalyses();
        double average = totalAnalyses == 0 || agg.getAverageMatchScore() == null
                ? 0.0
                : Math.round(agg.getAverageMatchScore() * 10.0) / 10.0;
        double highest = totalAnalyses == 0 || agg.getHighestMatchScore() == null
                ? 0.0
                : Math.round(agg.getHighestMatchScore() * 10.0) / 10.0;

        ResumeStatsResponse.LatestAnalysisItem latest = null;
        if (totalAnalyses > 0) {
            Optional<ResumeAnalysis> latestOpt = analysisRepository.findFirstByUser_IdOrderByCreatedAtDescIdDesc(userId);
            if (latestOpt.isPresent()) {
                ResumeAnalysis a = latestOpt.get();
                latest = new ResumeStatsResponse.LatestAnalysisItem(
                        a.getId(),
                        a.getResume().getId(),
                        a.getJobTitle(),
                        a.getCompanyName(),
                        a.getMatchScore(),
                        a.getCreatedAt()
                );
            }
        }

        return new ResumeStatsResponse(totalResumes, totalAnalyses, average, highest, latest);
    }

    private ResumeDocument findOwnedResume(Long userId, Long resumeId) {
        return resumeRepository.findByIdAndUser_Id(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
    }

    private ResumeDocument findOwnedResumeForUpdate(Long userId, Long resumeId) {
        return resumeRepository.findByIdAndUserIdForUpdate(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
    }

    private void deleteFileSafely(String storageKey, Throwable original) {
        try {
            storageService.deleteQuietly(storageKey);
        } catch (RuntimeException cleanupEx) {
            if (original != null) {
                original.addSuppressed(cleanupEx);
            }
            log.warn("Post-transaction PDF cleanup failed [storageKey={}]: {}", storageKey, cleanupEx.getMessage());
        }
    }

    private ResumeAnalysisDetailResponse toDetailResponse(ResumeAnalysis analysis) {
        return new ResumeAnalysisDetailResponse(
                analysis.getId(),
                analysis.getResume().getId(),
                displayLabel(analysis.getResume()),
                analysis.getResume().getOriginalFilename(),
                analysis.getJobTitle(),
                analysis.getCompanyName(),
                analysis.getJobDescription(),
                analysis.getMatchScore(),
                fromJson(analysis.getMatchedSkills()),
                fromJson(analysis.getMissingSkills()),
                fromJson(analysis.getResumeSkills()),
                fromJson(analysis.getJobSkills()),
                fromJson(analysis.getStrengths()),
                fromJson(analysis.getRecommendations()),
                fromJson(analysis.getProjectHighlights()),
                fromJson(analysis.getEducationHighlights()),
                fromJson(analysis.getExperienceHighlights()),
                analysis.getScoreExplanation(),
                SkillMatchingEngine.SCORE_DISCLAIMER,
                analysis.getCreatedAt()
        );
    }

    private String displayLabel(ResumeDocument resume) {
        if (resume.getTitle() != null && !resume.getTitle().isBlank()) {
            return resume.getTitle();
        }
        return resume.getOriginalFilename();
    }

    private String sanitizeTitle(String rawTitle) {
        if (rawTitle == null) {
            return null;
        }
        String cleaned = UNSAFE_TITLE_CHARS.matcher(rawTitle).replaceAll("").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        return truncate(cleaned, 150);
    }

    private String toJson(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values == null ? List.of() : values);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize analysis payload", ex);
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, STRING_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to deserialize persisted resume analysis JSON list: {}", ex.getMessage());
            return List.of();
        }
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String truncate(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
