package com.placementos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerReadinessResult;
import com.placementos.dto.career.CareerReadinessResult.PillarBreakdown;
import com.placementos.dto.career.SkillGapReport;
import com.placementos.dto.career.SkillGapReport.GapClassification;
import com.placementos.dto.career.SkillGapReport.SkillGapItem;
import com.placementos.entity.CareerRole;
import com.placementos.entity.ReadinessSnapshot;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.SkillPriorityTier;
import com.placementos.entity.User;
import com.placementos.entity.UserRoadmapItem;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.ReadinessSnapshotRepository;
import com.placementos.repository.RoleSkillRequirementRepository;
import com.placementos.repository.UserRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Deterministic, explainable career-readiness calculator (formula v1.0).
 *
 * Role-specific pillar weights (each row sums to exactly 100%):
 * - JAVA_BACKEND : Technical 45%, Core Coverage 20%, DSA 20%, Revision 10%, Resume 5%
 * - FRONTEND     : Technical 50%, Core Coverage 20%, DSA 10%, Revision 5%,  Resume 15%
 * - FULL_STACK   : Technical 45%, Core Coverage 20%, DSA 15%, Revision 10%, Resume 10%
 * - SDE          : Technical 30%, Core Coverage 15%, DSA 35%, Revision 15%, Resume 5%
 * - DATA_ANALYST : Technical 50%, Core Coverage 25%, DSA 5%,  Revision 5%,  Resume 15%
 *
 * Mock Interviews and Portfolio Projects are intentionally excluded from v1.0 until
 * those modules are implemented (avoiding synthetic placeholder scores).
 */
@Service
public class CareerReadinessService {

    public static final String FORMULA_VERSION = "v1.0";

    private static final RoleWeights DEFAULT_WEIGHTS = new RoleWeights(45, 20, 15, 10, 10);
    private static final Map<String, RoleWeights> WEIGHTS_BY_ROLE = Map.of(
            "JAVA_BACKEND", new RoleWeights(45, 20, 20, 10, 5),
            "FRONTEND", new RoleWeights(50, 20, 10, 5, 15),
            "FULL_STACK", new RoleWeights(45, 20, 15, 10, 10),
            "SDE", new RoleWeights(30, 15, 35, 15, 5),
            "DATA_ANALYST", new RoleWeights(50, 25, 5, 5, 15)
    );

    private static final List<String> V1_CAVEATS = List.of(
            "Formula v1.0 uses only implemented real signals: role skill assessments/evidence, DSA Tracker, Adaptive Revisions, and Resume Analyzer.",
            "Mock Interviews and Portfolio Projects are not yet included in v1.0 and will be added in a future formula version.",
            "Self-assessed skills without verified evidence are discounted (0.65× confidence factor) in both Technical Skill Score and Core Skill Coverage so unverified claims cannot inflate readiness to 100%.",
            "Resume keyword mentions alone contribute 0 skill proficiency points and NONE confidence.",
            "Non-algorithmic topics (SQL, DBMS, React, System Design, Design Patterns, OOP) are excluded from the DSA Practice pillar; general language/CS DSA topics (e.g., Java, Python, Concurrency) may contribute to both DSA and their mapped topic skill.",
            "Displayed pillar weighted contributions are individually rounded to 1 decimal place and may differ from overallScore by ±0.1."
    );

    private final CareerRoleRepository roleRepository;
    private final RoleSkillRequirementRepository requirementRepository;
    private final UserRoadmapItemRepository roadmapItemRepository;
    private final ReadinessSnapshotRepository snapshotRepository;
    private final UserRepository userRepository;
    private final CareerEvidenceService evidenceService;
    private final SkillGapAnalyzerService gapAnalyzerService;
    private final ObjectMapper objectMapper;

    public CareerReadinessService(
            CareerRoleRepository roleRepository,
            RoleSkillRequirementRepository requirementRepository,
            UserRoadmapItemRepository roadmapItemRepository,
            ReadinessSnapshotRepository snapshotRepository,
            UserRepository userRepository,
            CareerEvidenceService evidenceService,
            SkillGapAnalyzerService gapAnalyzerService,
            ObjectMapper objectMapper
    ) {
        this.roleRepository = roleRepository;
        this.requirementRepository = requirementRepository;
        this.roadmapItemRepository = roadmapItemRepository;
        this.snapshotRepository = snapshotRepository;
        this.userRepository = userRepository;
        this.evidenceService = evidenceService;
        this.gapAnalyzerService = gapAnalyzerService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public CareerReadinessResult calculateForRole(Long userId, Long roleId) {
        CareerRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Career role not found"));
        List<RoleSkillRequirement> requirements = requirementRepository.findAllByRoleIdWithSkill(role.getId());
        CareerEvidenceReport evidence = evidenceService.buildEvidenceReport(userId, role.getId(), role.getDsaTargetPoints());
        SkillGapReport gapReport = gapAnalyzerService.computeGapReport(role, requirements, evidence);

        List<UserRoadmapItem> roadmapItems =
                roadmapItemRepository.findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(userId, role.getId());
        double roadmapCompletionScore = computeRoadmapCompletionScore(roadmapItems);

        return calculateReadiness(role, gapReport, evidence, roadmapCompletionScore, Instant.now());
    }

    @Transactional
    public ReadinessSnapshot saveSnapshot(Long userId, Long roleId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        CareerRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Career role not found"));

        CareerReadinessResult result = calculateForRole(userId, roleId);

        String breakdownJson = toJson(result.pillars());
        String gapsJson = toJson(result.importantMissingSkills());

        ReadinessSnapshot snapshot = new ReadinessSnapshot(
                user,
                role,
                result.overallScore(),
                result.technicalSkillScore(),
                result.dsaScore(),
                result.revisionScore(),
                result.resumeScore(),
                result.roadmapCompletionScore(),
                breakdownJson,
                gapsJson,
                result.formulaVersion(),
                result.calculatedAt()
        );
        return snapshotRepository.save(snapshot);
    }

    /**
     * Pure deterministic readiness calculation (unit-testable without Spring context).
     */
    public CareerReadinessResult calculateReadiness(
            CareerRole role,
            SkillGapReport gapReport,
            CareerEvidenceReport evidence,
            double roadmapCompletionScore,
            Instant calculatedAt
    ) {
        RoleWeights weights = weightsForRole(role.getCode());

        double technicalSkillScore = computeTechnicalSkillScore(gapReport.allItems());
        double coreSkillCoverage = computeCoreSkillCoverage(gapReport.allItems());
        double dsaScore = computeDsaScore(evidence.dsaWeightedPoints(), role.getDsaTargetPoints());
        double revisionScore = computeRevisionScore(
                evidence.totalRevisions(),
                evidence.independentRecallRate(),
                evidence.averageRevisionConfidence()
        );
        double resumeScore = computeResumeScore(
                evidence.hasParsedResume(),
                evidence.resumeAnalysesCount(),
                evidence.averageResumeJdMatchScore()
        );

        double overall = clamp100(
                (technicalSkillScore * weights.technical() / 100.0)
                        + (coreSkillCoverage * weights.coreCoverage() / 100.0)
                        + (dsaScore * weights.dsa() / 100.0)
                        + (revisionScore * weights.revision() / 100.0)
                        + (resumeScore * weights.resume() / 100.0)
        );

        List<PillarBreakdown> pillars = List.of(
                pillar("technicalSkills", "Technical Skill Score", weights.technical(), technicalSkillScore,
                        "Weighted mastery across role skills (CORE 1.0×, IMPORTANT 0.85×, BONUS 0.5×) scaled by evidence confidence."),
                pillar("coreCoverage", "Core Skill Coverage", weights.coreCoverage(), coreSkillCoverage,
                        "Share of required CORE skills meeting target proficiency (0.5 credit when 1 level below), scaled by evidence confidence."),
                pillar("dsaPractice", "DSA Practice", weights.dsa(), dsaScore,
                        String.format("%.1f / %d weighted algorithmic solved points (Easy=1, Medium=2.5, Hard=4).",
                                evidence.dsaWeightedPoints(), role.getDsaTargetPoints())),
                pillar("revisionRetention", "Revision Retention", weights.revision(), revisionScore,
                        evidence.totalRevisions() == 0
                                ? "No revisions completed yet."
                                : String.format("%.1f%% independent recall (70%% weight) + %.1f/5 avg confidence (30%% weight) over %d reviews.",
                                evidence.independentRecallRate(), evidence.averageRevisionConfidence(), evidence.totalRevisions())),
                pillar("resumeReadiness", "Resume Readiness", weights.resume(), resumeScore,
                        !evidence.hasParsedResume()
                                ? "No parsed resume uploaded yet."
                                : String.format("40 base pts for parsed PDF + 60%% of %.1f%% avg JD overlap (%d analyses).",
                                evidence.averageResumeJdMatchScore(), evidence.resumeAnalysesCount()))
        );

        List<String> importantMissing = gapReport.allItems().stream()
                .filter(i -> i.classification() == GapClassification.MISSING
                        || i.classification() == GapClassification.NEEDS_IMPROVEMENT)
                .filter(i -> i.priorityTier() == SkillPriorityTier.CORE || i.priorityTier() == SkillPriorityTier.IMPORTANT)
                .sorted(Comparator.comparingDouble(SkillGapItem::priorityScore).reversed())
                .limit(6)
                .map(SkillGapItem::skillName)
                .toList();

        List<String> strongest = gapReport.strongSkills().stream()
                .sorted(Comparator.comparingInt((SkillGapItem i) -> confidenceRank(i.confidence())).reversed()
                        .thenComparing(Comparator.comparingDouble(SkillGapItem::weight).reversed()))
                .limit(5)
                .map(SkillGapItem::skillName)
                .toList();

        List<String> recommendations = buildRecommendations(
                role.getName(),
                technicalSkillScore,
                coreSkillCoverage,
                dsaScore,
                revisionScore,
                resumeScore,
                evidence,
                importantMissing
        );

        return new CareerReadinessResult(
                role.getId(),
                role.getCode(),
                role.getName(),
                FORMULA_VERSION,
                round1(overall),
                round1(technicalSkillScore),
                round1(coreSkillCoverage),
                round1(dsaScore),
                round1(revisionScore),
                round1(resumeScore),
                round1(clamp100(roadmapCompletionScore)),
                pillars,
                importantMissing,
                strongest,
                recommendations,
                V1_CAVEATS,
                calculatedAt
        );
    }

    public static RoleWeights weightsForRole(String roleCode) {
        return WEIGHTS_BY_ROLE.getOrDefault(roleCode, DEFAULT_WEIGHTS);
    }

    public static double confidenceFactor(SkillConfidence confidence) {
        return switch (confidence) {
            case HIGH -> 1.00;
            case MEDIUM -> 0.90;
            case LOW -> 0.65;
            case NONE -> 0.00;
        };
    }

    static double computeTechnicalSkillScore(List<SkillGapItem> items) {
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (SkillGapItem item : items) {
            double tierWeight = switch (item.priorityTier()) {
                case CORE -> 1.00;
                case IMPORTANT -> 0.85;
                case BONUS -> 0.50;
            };
            double adjustedWeight = item.weight() * tierWeight;
            double levelRatio = item.requiredLevel() <= 0
                    ? 0.0
                    : Math.min(1.0, (double) item.currentEstimatedLevel() / item.requiredLevel());
            double effectiveScore = levelRatio * confidenceFactor(item.confidence()) * 100.0;

            weightedSum += effectiveScore * adjustedWeight;
            totalWeight += adjustedWeight;
        }

        return totalWeight <= 0.0 ? 0.0 : clamp100(weightedSum / totalWeight);
    }

    static double computeCoreSkillCoverage(List<SkillGapItem> items) {
        List<SkillGapItem> core = items.stream()
                .filter(i -> i.priorityTier() == SkillPriorityTier.CORE && i.required())
                .toList();
        if (core.isEmpty()) {
            return 0.0;
        }
        double credits = 0.0;
        for (SkillGapItem item : core) {
            double baseCredit;
            if (item.currentEstimatedLevel() >= item.requiredLevel()) {
                baseCredit = 1.0;
            } else if (item.currentEstimatedLevel() == item.requiredLevel() - 1) {
                baseCredit = 0.5;
            } else {
                baseCredit = 0.0;
            }
            credits += baseCredit * confidenceFactor(item.confidence());
        }
        return clamp100((credits / core.size()) * 100.0);
    }

    static double computeDsaScore(double weightedSolvedPoints, int dsaTargetPoints) {
        if (dsaTargetPoints <= 0 || weightedSolvedPoints <= 0.0) {
            return 0.0;
        }
        return clamp100((weightedSolvedPoints / dsaTargetPoints) * 100.0);
    }

    static double computeRevisionScore(int totalRevisions, double independentRecallRatePct, double avgConfidence) {
        if (totalRevisions <= 0) {
            return 0.0;
        }
        double recallPart = Math.max(0.0, Math.min(100.0, independentRecallRatePct)) * 0.70;
        double confidencePart = (Math.max(0.0, Math.min(5.0, avgConfidence)) / 5.0) * 30.0;
        return clamp100(recallPart + confidencePart);
    }

    static double computeResumeScore(boolean hasParsedResume, int analysesCount, double avgJdMatchScore) {
        if (!hasParsedResume) {
            return 0.0;
        }
        if (analysesCount <= 0) {
            return 40.0;
        }
        return clamp100(40.0 + (Math.max(0.0, Math.min(100.0, avgJdMatchScore)) * 0.60));
    }

    static double computeRoadmapCompletionScore(List<UserRoadmapItem> items) {
        if (items == null || items.isEmpty()) {
            return 0.0;
        }
        long eligible = items.stream()
                .filter(i -> i.getStatus() != RoadmapItemStatus.SKIPPED)
                .count();
        if (eligible == 0) {
            return 0.0;
        }
        long completed = items.stream()
                .filter(i -> i.getStatus() == RoadmapItemStatus.COMPLETED)
                .count();
        return clamp100((completed * 100.0) / eligible);
    }

    private List<String> buildRecommendations(
            String roleName,
            double technicalSkillScore,
            double coreSkillCoverage,
            double dsaScore,
            double revisionScore,
            double resumeScore,
            CareerEvidenceReport evidence,
            List<String> importantMissing
    ) {
        List<String> recs = new ArrayList<>();

        if (!importantMissing.isEmpty()) {
            int limit = Math.min(4, importantMissing.size());
            recs.add("Prioritize closing your top " + roleName + " skill gaps: "
                    + String.join(", ", importantMissing.subList(0, limit)) + ".");
        }
        if (coreSkillCoverage < 60.0) {
            recs.add("Core skill coverage is below 60% — follow the Foundation and Core roadmap phases before Bonus topics.");
        }
        if (technicalSkillScore < 50.0) {
            recs.add("Complete self-assessments for your practical skills and back them up with problem-solving or future project evidence to lift confidence.");
        }
        if (dsaScore < 50.0) {
            recs.add("Increase consistent DSA practice focusing on Medium problems to move toward your role's benchmark.");
        }
        if (evidence.totalRevisions() == 0 && evidence.dsaSolvedTotal() > 0) {
            recs.add("Review your solved DSA problems in Adaptive Revisions to verify independent recall and unlock the full retention score.");
        } else if (revisionScore < 55.0 && evidence.totalRevisions() > 0) {
            recs.add("Strengthen independent recall during revisions (currently " + evidence.independentRecallRate() + "%).");
        }
        if (!evidence.hasParsedResume()) {
            recs.add("Upload a text-based PDF resume in Resume Analyzer to unlock the Resume Readiness pillar.");
        } else if (evidence.resumeAnalysesCount() == 0) {
            recs.add("Run your uploaded resume against a target " + roleName + " job description to benchmark keyword overlap.");
        } else if (resumeScore < 70.0) {
            recs.add("Tailor project bullets toward missing technical requirements found in your target job descriptions.");
        }
        if (recs.isEmpty()) {
            recs.add("Strong v1.0 readiness across tracked pillars. Keep revising solved problems and applying consistently.");
        }
        return recs;
    }

    private PillarBreakdown pillar(String key, String label, double weightPercent, double score, String explanation) {
        double roundedScore = round1(clamp100(score));
        double contribution = round1(roundedScore * weightPercent / 100.0);
        return new PillarBreakdown(key, label, weightPercent, roundedScore, contribution, explanation);
    }

    private int confidenceRank(SkillConfidence confidence) {
        return switch (confidence) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
            case NONE -> 0;
        };
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize readiness snapshot JSON", ex);
        }
    }

    private static double clamp100(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    public record RoleWeights(
            double technical,
            double coreCoverage,
            double dsa,
            double revision,
            double resume
    ) {
        public double sum() {
            return technical + coreCoverage + dsa + revision + resume;
        }
    }
}
