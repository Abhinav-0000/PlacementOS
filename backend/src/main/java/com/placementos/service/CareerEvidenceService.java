package com.placementos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerEvidenceReport.SkillEvidence;
import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.DsaRevision;
import com.placementos.entity.ProblemStatus;
import com.placementos.entity.ResumeDocument;
import com.placementos.entity.ResumeParseStatus;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.UserRoadmapItem;
import com.placementos.entity.UserSkillAssessment;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.ResumeAnalysisRepository;
import com.placementos.repository.ResumeRepository;
import com.placementos.repository.SkillRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import com.placementos.repository.UserSkillAssessmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Deterministic, read-only evidence aggregation engine across existing PlacementOS modules.
 *
 * Anti-inflation rules:
 * - Resume keyword mentions NEVER award verified proficiency points or non-NONE confidence.
 * - Each solved DSA problem is deduplicated by problem ID (counted at most once).
 * - Clearly non-algorithmic topics (e.g., SQL, DBMS, React, System Design, Design Patterns, OOP)
 *   are excluded from algorithmic DSA volume/readiness scoring.
 * - Topic-only DSA evidence uses word-boundary matching, a higher benchmark (30 pts), and is capped
 *   at 54.0 (level 2/4 BEGINNER) until practical project/interview/assessment evidence exists.
 * - Revisions only count when linked to problems currently in SOLVED status and modulate retention
 *   quality rather than adding duplicate problem counts.
 * - Completed roadmap items are reported as learning progress, never fed back into verified evidence.
 * - Self-assessed levels remain strictly separated from verified evidence levels.
 */
@Service
public class CareerEvidenceService {

    public static final double DEFAULT_DSA_BENCHMARK_POINTS = 100.0;
    public static final double EASY_POINTS = 1.0;
    public static final double MEDIUM_POINTS = 2.5;
    public static final double HARD_POINTS = 4.0;
    public static final double TOPIC_SKILL_BENCHMARK_POINTS = 30.0;
    public static final double TOPIC_ONLY_MAX_EVIDENCE_SCORE = 54.0; // Caps at level 2/4 (BEGINNER)

    private static final Logger log = LoggerFactory.getLogger(CareerEvidenceService.class);

    // Topics clearly outside algorithmic DSA practice — tracked under their own skill slug only
    private static final Set<String> NON_ALGORITHMIC_TOPIC_SLUGS = Set.of(
            "sql",
            "dbms",
            "react",
            "system-design",
            "design-patterns",
            "oop"
    );

    // Word-boundary canonical keyword mappings (no ambiguous fragments like "cte", "acid", "lld", "joins")
    private static final List<TopicMapping> TOPIC_MAPPINGS = List.of(
            topicMapping("sql", "sql", "sql joins", "window function", "window functions", "common table expression", "common table expressions"),
            topicMapping("dbms", "dbms", "database normalization", "normalization", "database indexing", "acid properties", "acid transaction", "acid transactions"),
            topicMapping("multithreading", "concurrency", "multithreading", "thread pool", "threads", "deadlock", "mutex"),
            topicMapping("oop", "oop", "oops", "object-oriented programming", "object-oriented", "solid principles", "polymorphism"),
            topicMapping("system-design", "system design", "low-level design", "high-level design", "rate limiter", "load balancer"),
            topicMapping("design-patterns", "design patterns", "design pattern", "factory pattern", "singleton pattern", "strategy pattern"),
            topicMapping("java", "java", "java collections", "java stream", "java streams", "jvm"),
            topicMapping("python", "python"),
            topicMapping("javascript", "javascript", "closures", "promises", "event loop"),
            topicMapping("react", "react", "reactjs", "react.js")
    );

    private final SkillRepository skillRepository;
    private final UserSkillAssessmentRepository assessmentRepository;
    private final DsaProblemRepository dsaProblemRepository;
    private final DsaRevisionRepository dsaRevisionRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final UserRoadmapItemRepository roadmapItemRepository;
    private final SkillMatchingEngine skillMatchingEngine;
    private final ObjectMapper objectMapper;

    public CareerEvidenceService(
            SkillRepository skillRepository,
            UserSkillAssessmentRepository assessmentRepository,
            DsaProblemRepository dsaProblemRepository,
            DsaRevisionRepository dsaRevisionRepository,
            ResumeRepository resumeRepository,
            ResumeAnalysisRepository resumeAnalysisRepository,
            UserRoadmapItemRepository roadmapItemRepository,
            SkillMatchingEngine skillMatchingEngine,
            ObjectMapper objectMapper
    ) {
        this.skillRepository = skillRepository;
        this.assessmentRepository = assessmentRepository;
        this.dsaProblemRepository = dsaProblemRepository;
        this.dsaRevisionRepository = dsaRevisionRepository;
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.roadmapItemRepository = roadmapItemRepository;
        this.skillMatchingEngine = skillMatchingEngine;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public CareerEvidenceReport buildEvidenceReport(Long userId, int dsaTargetPoints) {
        return buildEvidenceReport(userId, dsaTargetPoints, Set.of());
    }

    @Transactional(readOnly = true)
    public CareerEvidenceReport buildEvidenceReport(Long userId, int dsaTargetPoints, Set<String> completedRoadmapSlugs) {
        double effectiveDsaTarget = dsaTargetPoints > 0 ? dsaTargetPoints : DEFAULT_DSA_BENCHMARK_POINTS;
        Set<String> safeCompletedSlugs = completedRoadmapSlugs == null ? Set.of() : completedRoadmapSlugs;

        List<Skill> allSkills = skillRepository.findAllByOrderByCategoryAscNameAsc();
        Map<String, Skill> skillsByLowerName = new HashMap<>();
        for (Skill s : allSkills) {
            skillsByLowerName.put(s.getName().toLowerCase(Locale.ROOT), s);
        }

        // 1. Self-assessments (strictly scoped to authenticated userId)
        Map<String, UserSkillAssessment> assessmentsBySlug = new HashMap<>();
        for (UserSkillAssessment assessment : assessmentRepository.findAllByUserIdWithSkill(userId)) {
            assessmentsBySlug.put(assessment.getSkill().getSlug(), assessment);
        }

        // 2. Deduplicated solved DSA problems (each problem ID counted at most once)
        List<DsaProblem> allProblems = dsaProblemRepository.findAllByUserIdOrderByUpdatedAtDesc(userId);
        Set<Long> solvedProblemIds = new HashSet<>();
        Set<Long> algorithmicSolvedProblemIds = new HashSet<>();
        int easySolved = 0;
        int mediumSolved = 0;
        int hardSolved = 0;
        double totalDsaPoints = 0.0;

        Map<String, Double> topicPointsBySlug = new HashMap<>();
        Map<String, Integer> topicSolvedCountBySlug = new HashMap<>();
        Map<Long, String> directTopicSlugByProblemId = new HashMap<>();

        for (DsaProblem problem : allProblems) {
            if (problem.getStatus() != ProblemStatus.SOLVED || !solvedProblemIds.add(problem.getId())) {
                continue;
            }
            double pts = pointsForDifficulty(problem.getDifficulty());
            String matchedSlug = resolveDirectTopicSkillSlug(problem.getTopic());
            if (matchedSlug != null) {
                directTopicSlugByProblemId.put(problem.getId(), matchedSlug);
                topicPointsBySlug.merge(matchedSlug, pts, Double::sum);
                topicSolvedCountBySlug.merge(matchedSlug, 1, Integer::sum);
            }

            // Exclude clearly non-algorithmic topics (e.g., SQL, React, DBMS, System Design) from DSA score
            if (matchedSlug != null && NON_ALGORITHMIC_TOPIC_SLUGS.contains(matchedSlug)) {
                continue;
            }

            algorithmicSolvedProblemIds.add(problem.getId());
            totalDsaPoints += pts;
            switch (problem.getDifficulty()) {
                case EASY -> easySolved++;
                case MEDIUM -> mediumSolved++;
                case HARD -> hardSolved++;
            }
        }
        int totalSolved = easySolved + mediumSolved + hardSolved;

        // 3. Revision retention metrics — only count revisions for problems currently SOLVED
        List<DsaRevision> revisions = dsaRevisionRepository.findAllByUserIdWithProblemOrderByReviewedAtDesc(userId);
        int totalRevisions = 0;
        int independentRevisions = 0;
        long confidenceSum = 0;

        Map<String, int[]> topicRevisionStats = new HashMap<>(); // [total, independent, confidenceSum]
        for (DsaRevision rev : revisions) {
            Long problemId = rev.getProblem().getId();
            if (!solvedProblemIds.contains(problemId)) {
                continue;
            }

            if (algorithmicSolvedProblemIds.contains(problemId)) {
                totalRevisions++;
                if (rev.isSolvedIndependently()) {
                    independentRevisions++;
                }
                confidenceSum += rev.getConfidence();
            }

            String mappedSlug = directTopicSlugByProblemId.get(problemId);
            if (mappedSlug != null) {
                int[] bucket = topicRevisionStats.computeIfAbsent(mappedSlug, k -> new int[3]);
                bucket[0]++;
                if (rev.isSolvedIndependently()) {
                    bucket[1]++;
                }
                bucket[2] += rev.getConfidence();
            }
        }

        double independentRecallRate = totalRevisions == 0
                ? 0.0
                : (double) independentRevisions / totalRevisions;
        double avgRevisionConfidence = totalRevisions == 0
                ? 0.0
                : (double) confidenceSum / totalRevisions;

        // 4. Resume signal — inspect ONLY the latest COMPLETED resume (prevents multi-upload inflation).
        //    Keyword mentions DO NOT award verified proficiency points or non-NONE confidence.
        List<ResumeDocument> resumes = resumeRepository.findAllByUser_IdOrderByCreatedAtDesc(userId);
        ResumeDocument latestParsedResume = resumes.stream()
                .filter(r -> r.getParseStatus() == ResumeParseStatus.COMPLETED
                        && r.getExtractedText() != null
                        && !r.getExtractedText().isBlank())
                .findFirst()
                .orElse(null);

        boolean hasParsedResume = latestParsedResume != null;
        Set<String> resumeMentionedSlugs = new HashSet<>();
        if (latestParsedResume != null) {
            for (String extractedName : skillMatchingEngine.extractSkills(latestParsedResume.getExtractedText())) {
                Skill matched = skillsByLowerName.get(extractedName.toLowerCase(Locale.ROOT));
                if (matched != null) {
                    resumeMentionedSlugs.add(matched.getSlug());
                }
            }
        }

        ResumeAnalysisRepository.ResumeAnalysisAggregate resumeAgg = resumeAnalysisRepository.getAggregateStats(userId);
        int resumeAnalysesCount = resumeAgg == null ? 0 : (int) resumeAgg.getTotalAnalyses();
        double avgResumeJdMatch = (resumeAnalysesCount == 0 || resumeAgg.getAverageMatchScore() == null)
                ? 0.0
                : round1(resumeAgg.getAverageMatchScore());

        // 5. Assemble deduplicated SkillEvidence per canonical skill
        Map<String, SkillEvidence> bySlug = new LinkedHashMap<>();
        for (Skill skill : allSkills) {
            String slug = skill.getSlug();
            UserSkillAssessment assessment = assessmentsBySlug.get(slug);
            int selfLevel = assessment == null ? 0 : assessment.getSelfAssessedLevel();
            String notes = assessment == null ? null : assessment.getNotes();
            boolean mentionedInResume = resumeMentionedSlugs.contains(slug);
            boolean roadmapDone = safeCompletedSlugs.contains(slug);

            double evidenceScore = 0.0;
            int linkedDsaCount = 0;
            int linkedRevCount = 0;
            double linkedIndependentRate = 0.0;
            boolean cappedByTopicOnly = false;
            List<String> sources = new ArrayList<>();

            if ("dsa".equals(slug)) {
                linkedDsaCount = totalSolved;
                linkedRevCount = totalRevisions;
                linkedIndependentRate = independentRecallRate;
                if (totalSolved > 0) {
                    double volumeScore = Math.min(100.0, (totalDsaPoints / effectiveDsaTarget) * 100.0);
                    evidenceScore = applyRetentionFactor(volumeScore, totalRevisions, independentRecallRate, avgRevisionConfidence);
                    sources.add("DSA_TRACKER (" + totalSolved + " algorithmic solved, " + round1(totalDsaPoints) + " weighted pts)");
                    if (totalRevisions > 0) {
                        sources.add("ADAPTIVE_REVISION (" + totalRevisions + " reviews, " + Math.round(independentRecallRate * 100) + "% independent)");
                    }
                }
            } else if (topicPointsBySlug.containsKey(slug)) {
                double topicPts = topicPointsBySlug.get(slug);
                linkedDsaCount = topicSolvedCountBySlug.getOrDefault(slug, 0);
                int[] revStats = topicRevisionStats.getOrDefault(slug, new int[3]);
                linkedRevCount = revStats[0];
                linkedIndependentRate = revStats[0] == 0 ? 0.0 : (double) revStats[1] / revStats[0];
                double topicAvgConf = revStats[0] == 0 ? 0.0 : (double) revStats[2] / revStats[0];

                double volumeScore = Math.min(100.0, (topicPts / TOPIC_SKILL_BENCHMARK_POINTS) * 100.0);
                double rawTopicScore = applyRetentionFactor(volumeScore, linkedRevCount, linkedIndependentRate, topicAvgConf);
                // Cap DSA-topic-only evidence at BEGINNER (level 2/4) until practical project/assessment proof exists
                if (rawTopicScore > TOPIC_ONLY_MAX_EVIDENCE_SCORE) {
                    evidenceScore = TOPIC_ONLY_MAX_EVIDENCE_SCORE;
                    cappedByTopicOnly = true;
                } else {
                    evidenceScore = rawTopicScore;
                }
                sources.add("DSA_TOPIC (" + linkedDsaCount + " solved, " + round1(topicPts) + " pts"
                        + (cappedByTopicOnly ? ", capped at 54.0 / level 2 pending practical evidence" : "") + ")");
                if (linkedRevCount > 0) {
                    sources.add("ADAPTIVE_REVISION (" + linkedRevCount + " reviews)");
                }
            }

            if (selfLevel > 0) {
                sources.add("SELF_ASSESSMENT (level " + selfLevel + "/4)");
            }
            if (mentionedInResume) {
                sources.add("RESUME_MENTION (unverified keyword only — 0 proficiency points)");
            }

            evidenceScore = round1(Math.max(0.0, Math.min(100.0, evidenceScore)));
            int evidenceLevel = scoreToLevel(evidenceScore);
            int estimatedLevel = computeEstimatedLevel(selfLevel, evidenceScore, evidenceLevel);
            SkillConfidence confidence = computeConfidence(
                    selfLevel,
                    evidenceScore,
                    linkedDsaCount,
                    linkedRevCount,
                    linkedIndependentRate
            );

            String explanation = buildExplanation(
                    selfLevel,
                    evidenceScore,
                    evidenceLevel,
                    estimatedLevel,
                    confidence,
                    mentionedInResume,
                    linkedDsaCount,
                    linkedRevCount,
                    cappedByTopicOnly
            );

            bySlug.put(slug, new SkillEvidence(
                    slug,
                    selfLevel,
                    evidenceScore,
                    evidenceLevel,
                    estimatedLevel,
                    confidence,
                    mentionedInResume,
                    roadmapDone,
                    linkedDsaCount,
                    linkedRevCount,
                    notes,
                    List.copyOf(sources),
                    explanation
            ));
        }

        return new CareerEvidenceReport(
                userId,
                totalSolved,
                easySolved,
                mediumSolved,
                hardSolved,
                round1(totalDsaPoints),
                totalRevisions,
                round1(independentRecallRate * 100.0),
                round1(avgRevisionConfidence),
                hasParsedResume,
                resumeAnalysesCount,
                avgResumeJdMatch,
                bySlug
        );
    }

    /**
     * Role-aware overload that marks skills whose roadmap items are COMPLETED
     * (purely informational — never awards verified evidence points).
     */
    @Transactional(readOnly = true)
    public CareerEvidenceReport buildEvidenceReport(Long userId, Long roleId, int dsaTargetPoints) {
        if (roleId == null) {
            return buildEvidenceReport(userId, dsaTargetPoints, Set.of());
        }
        Set<String> completedSlugs = new HashSet<>();
        for (UserRoadmapItem item : roadmapItemRepository.findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(userId, roleId)) {
            if (item.getStatus() == RoadmapItemStatus.COMPLETED) {
                completedSlugs.add(item.getSkill().getSlug());
            }
        }
        return buildEvidenceReport(userId, dsaTargetPoints, completedSlugs);
    }

    /**
     * Synchronizes cached evidence columns on existing user_skill_assessments rows
     * without overwriting user-entered self_assessed_level or notes.
     */
    @Transactional
    public void syncExistingAssessments(Long userId, int dsaTargetPoints) {
        CareerEvidenceReport report = buildEvidenceReport(userId, dsaTargetPoints);
        List<UserSkillAssessment> existing = assessmentRepository.findAllByUserIdWithSkill(userId);
        for (UserSkillAssessment assessment : existing) {
            SkillEvidence ev = report.getSkillEvidence(assessment.getSkill().getSlug());
            assessment.setEvidenceScore(ev.verifiedEvidenceScore());
            assessment.setEvidenceLevel(ev.verifiedEvidenceLevel());
            assessment.setEffectiveLevel(ev.estimatedLevel());
            assessment.setConfidence(ev.confidence());
            assessment.setEvidenceSummaryJson(toJsonSafe(ev.sources()));
        }
        assessmentRepository.saveAll(existing);
    }

    public static double pointsForDifficulty(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> EASY_POINTS;
            case MEDIUM -> MEDIUM_POINTS;
            case HARD -> HARD_POINTS;
        };
    }

    public static int scoreToLevel(double verifiedEvidenceScore) {
        if (verifiedEvidenceScore >= 80.0) return 4;
        if (verifiedEvidenceScore >= 55.0) return 3;
        if (verifiedEvidenceScore >= 30.0) return 2;
        if (verifiedEvidenceScore >= 10.0) return 1;
        return 0;
    }

    static double applyRetentionFactor(
            double volumeScore,
            int revisionCount,
            double independentRate,
            double avgConfidence
    ) {
        if (revisionCount <= 0) {
            // Unverified retention receives a conservative 20% discount
            return volumeScore * 0.80;
        }
        double confidenceNorm = Math.max(0.0, Math.min(1.0, avgConfidence / 5.0));
        double retentionScore = (independentRate * 0.70) + (confidenceNorm * 0.30);
        return volumeScore * (0.65 + 0.35 * retentionScore);
    }

    static int computeEstimatedLevel(int selfAssessedLevel, double verifiedEvidenceScore, int verifiedEvidenceLevel) {
        if (verifiedEvidenceScore > 0.0) {
            if (selfAssessedLevel <= 0) {
                return verifiedEvidenceLevel;
            }
            return Math.min(4, (int) Math.round(verifiedEvidenceLevel * 0.65 + selfAssessedLevel * 0.35));
        }
        // Without verified evidence, return the user's self-assessment (confidence stays LOW)
        // Resume keyword mentions alone NEVER raise estimatedLevel above 0.
        return Math.max(0, Math.min(4, selfAssessedLevel));
    }

    public static SkillConfidence computeConfidence(
            int selfAssessedLevel,
            double verifiedEvidenceScore,
            int dsaSolvedCount,
            int revisionCount,
            double independentRate
    ) {
        if (verifiedEvidenceScore > 0.0) {
            if (revisionCount >= 2 && independentRate >= 0.60 && (verifiedEvidenceScore >= 55.0 || dsaSolvedCount >= 5)) {
                return SkillConfidence.HIGH;
            }
            if (verifiedEvidenceScore >= 20.0 || dsaSolvedCount >= 3 || revisionCount >= 1) {
                return SkillConfidence.MEDIUM;
            }
            return SkillConfidence.LOW;
        }
        if (selfAssessedLevel > 0) {
            return SkillConfidence.LOW;
        }
        // Resume-only mentions have zero verified proficiency and therefore NONE confidence
        return SkillConfidence.NONE;
    }

    public static String resolveDirectTopicSkillSlug(String topic) {
        if (topic == null || topic.isBlank()) {
            return null;
        }
        String normalized = topic.trim();
        for (TopicMapping mapping : TOPIC_MAPPINGS) {
            for (Pattern pattern : mapping.patterns()) {
                if (pattern.matcher(normalized).find()) {
                    return mapping.skillSlug();
                }
            }
        }
        return null;
    }

    private String buildExplanation(
            int selfLevel,
            double evidenceScore,
            int evidenceLevel,
            int estimatedLevel,
            SkillConfidence confidence,
            boolean mentionedInResume,
            int dsaCount,
            int revCount,
            boolean cappedByTopicOnly
    ) {
        if (evidenceScore > 0.0) {
            String base = String.format(
                    "Verified evidence score %.1f/100 (level %d/4) from %d solved problem(s)%s.",
                    evidenceScore,
                    evidenceLevel,
                    dsaCount,
                    revCount > 0 ? " and " + revCount + " revision(s)" : " (no revisions yet — 20% retention discount)"
            );
            if (cappedByTopicOnly) {
                base += " Capped at level 2/4 (BEGINNER) until practical project or assessment evidence is recorded.";
            }
            if (selfLevel > 0) {
                return base + String.format(
                        " Blended 65%% evidence + 35%% self-assessment (%d/4) → estimated %d/4 (%s confidence).",
                        selfLevel, estimatedLevel, confidence
                );
            }
            return base + String.format(" Estimated %d/4 (%s confidence).", estimatedLevel, confidence);
        }
        if (selfLevel > 0) {
            return String.format(
                    "Self-assessed %d/4 with no verified evidence yet (%s confidence; discounted in readiness score).",
                    selfLevel, confidence
            );
        }
        if (mentionedInResume) {
            return "Mentioned in your latest parsed resume only. Resume keywords alone do not award proficiency points (NONE confidence).";
        }
        return "No self-assessment or verified evidence recorded yet.";
    }

    private static TopicMapping topicMapping(String skillSlug, String... phrases) {
        List<Pattern> patterns = new ArrayList<>(phrases.length);
        for (String phrase : phrases) {
            String regex = "(?<![a-zA-Z0-9])" + Pattern.quote(phrase) + "(?![a-zA-Z0-9])";
            patterns.add(Pattern.compile(regex, Pattern.CASE_INSENSITIVE));
        }
        return new TopicMapping(skillSlug, List.copyOf(patterns));
    }

    private String toJsonSafe(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize evidence summary list: {}", ex.getMessage());
            return "[]";
        }
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private record TopicMapping(String skillSlug, List<Pattern> patterns) {
    }
}
