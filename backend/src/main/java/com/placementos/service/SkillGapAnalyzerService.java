package com.placementos.service;

import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerEvidenceReport.SkillEvidence;
import com.placementos.dto.career.SkillGapReport;
import com.placementos.dto.career.SkillGapReport.GapClassification;
import com.placementos.dto.career.SkillGapReport.SkillGapItem;
import com.placementos.entity.CareerRole;
import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillPriorityTier;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.RoleSkillRequirementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Compares a user's deterministic skill evidence profile against a target role's requirements.
 */
@Service
public class SkillGapAnalyzerService {

    private final CareerRoleRepository roleRepository;
    private final RoleSkillRequirementRepository requirementRepository;
    private final CareerEvidenceService evidenceService;

    public SkillGapAnalyzerService(
            CareerRoleRepository roleRepository,
            RoleSkillRequirementRepository requirementRepository,
            CareerEvidenceService evidenceService
    ) {
        this.roleRepository = roleRepository;
        this.requirementRepository = requirementRepository;
        this.evidenceService = evidenceService;
    }

    @Transactional(readOnly = true)
    public SkillGapReport analyzeForRole(Long userId, Long roleId) {
        CareerRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Career role not found"));
        List<RoleSkillRequirement> requirements = requirementRepository.findAllByRoleIdWithSkill(role.getId());
        CareerEvidenceReport evidence = evidenceService.buildEvidenceReport(userId, role.getId(), role.getDsaTargetPoints());
        return computeGapReport(role, requirements, evidence);
    }

    /**
     * Pure deterministic calculation entry point (also used directly by unit tests).
     */
    public SkillGapReport computeGapReport(
            CareerRole role,
            List<RoleSkillRequirement> requirements,
            CareerEvidenceReport evidence
    ) {
        List<SkillGapItem> all = new ArrayList<>(requirements.size());
        List<SkillGapItem> strong = new ArrayList<>();
        List<SkillGapItem> needsImprovement = new ArrayList<>();
        List<SkillGapItem> missing = new ArrayList<>();
        List<SkillGapItem> bonus = new ArrayList<>();
        int totalHoursRemaining = 0;

        for (RoleSkillRequirement req : requirements) {
            Skill skill = req.getSkill();
            SkillEvidence ev = evidence.getSkillEvidence(skill.getSlug());

            int requiredLevel = req.getRequiredLevel();
            int currentLevel = ev.estimatedLevel();
            int gap = Math.max(0, requiredLevel - currentLevel);

            GapClassification classification = classify(req.getPriorityTier(), currentLevel, requiredLevel);
            double priorityScore = computePriorityScore(req.getWeight(), req.getPriorityTier(), gap, requiredLevel);
            int effortHours = estimateRemainingHours(skill.getEstimatedHours(), gap, requiredLevel);

            if (gap > 0) {
                totalHoursRemaining += effortHours;
            }

            String explanation = buildItemExplanation(
                    skill.getName(),
                    requiredLevel,
                    currentLevel,
                    gap,
                    classification,
                    req.getPriorityTier(),
                    ev
            );

            SkillGapItem item = new SkillGapItem(
                    skill.getId(),
                    skill.getSlug(),
                    skill.getName(),
                    skill.getCategory(),
                    req.getPriorityTier(),
                    req.isRequired(),
                    requiredLevel,
                    ev.selfAssessedLevel(),
                    ev.verifiedEvidenceLevel(),
                    ev.verifiedEvidenceScore(),
                    currentLevel,
                    gap,
                    ev.confidence(),
                    ev.mentionedInResume(),
                    classification,
                    req.getWeight(),
                    round2(priorityScore),
                    effortHours,
                    explanation
            );

            all.add(item);
            switch (classification) {
                case STRONG -> strong.add(item);
                case NEEDS_IMPROVEMENT -> needsImprovement.add(item);
                case MISSING -> missing.add(item);
                case BONUS -> bonus.add(item);
            }
        }

        Comparator<SkillGapItem> priorityOrder = Comparator
                .comparingDouble(SkillGapItem::priorityScore).reversed()
                .thenComparing(SkillGapItem::skillName, String.CASE_INSENSITIVE_ORDER);

        all.sort(priorityOrder);
        needsImprovement.sort(priorityOrder);
        missing.sort(priorityOrder);
        bonus.sort(priorityOrder);
        strong.sort(Comparator.comparing(SkillGapItem::skillName, String.CASE_INSENSITIVE_ORDER));

        return new SkillGapReport(
                role.getId(),
                role.getCode(),
                role.getName(),
                all.size(),
                strong.size(),
                needsImprovement.size(),
                missing.size(),
                bonus.size(),
                totalHoursRemaining,
                List.copyOf(all),
                List.copyOf(strong),
                List.copyOf(needsImprovement),
                List.copyOf(missing),
                List.copyOf(bonus)
        );
    }

    public static GapClassification classify(SkillPriorityTier tier, int currentLevel, int requiredLevel) {
        if (currentLevel >= requiredLevel) {
            return GapClassification.STRONG;
        }
        if (tier == SkillPriorityTier.BONUS) {
            return GapClassification.BONUS;
        }
        if (currentLevel == 0) {
            return GapClassification.MISSING;
        }
        return GapClassification.NEEDS_IMPROVEMENT;
    }

    public static double computePriorityScore(double weight, SkillPriorityTier tier, int gap, int requiredLevel) {
        if (gap <= 0 || requiredLevel <= 0) {
            return 0.0;
        }
        double tierMultiplier = switch (tier) {
            case CORE -> 1.6;
            case IMPORTANT -> 1.2;
            case BONUS -> 0.7;
        };
        return weight * tierMultiplier * ((double) gap / requiredLevel);
    }

    public static int estimateRemainingHours(int baseEstimatedHours, int gap, int requiredLevel) {
        if (gap <= 0 || requiredLevel <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(baseEstimatedHours * ((double) gap / requiredLevel)));
    }

    private String buildItemExplanation(
            String skillName,
            int requiredLevel,
            int currentLevel,
            int gap,
            GapClassification classification,
            SkillPriorityTier tier,
            SkillEvidence ev
    ) {
        String prefix = switch (classification) {
            case STRONG -> String.format("%s meets the target (%d/%d).", skillName, currentLevel, requiredLevel);
            case BONUS -> String.format("Optional bonus skill (%s tier): %d/%d (gap %d).", tier, currentLevel, requiredLevel, gap);
            case MISSING -> String.format("Missing %s skill: currently 0/%d, target %d/4.", tier, requiredLevel, requiredLevel);
            case NEEDS_IMPROVEMENT -> String.format("Needs improvement (%s tier): currently %d/%d, gap of %d level(s).", tier, currentLevel, requiredLevel, gap);
        };
        if (ev.mentionedInResume() && ev.verifiedEvidenceScore() == 0.0 && ev.selfAssessedLevel() == 0) {
            return prefix + " Appears on your resume, but no verified evidence or self-assessment is recorded.";
        }
        if (ev.selfAssessedLevel() > 0 && ev.verifiedEvidenceScore() == 0.0) {
            return prefix + " Based on unverified self-assessment (LOW confidence).";
        }
        return prefix;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
