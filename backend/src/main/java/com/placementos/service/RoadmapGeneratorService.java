package com.placementos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerEvidenceReport.SkillEvidence;
import com.placementos.dto.career.RoadmapPlanResult;
import com.placementos.dto.career.RoadmapPlanResult.PlannedRoadmapItem;
import com.placementos.entity.CareerRole;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.RoadmapPhase;
import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.SkillPrerequisite;
import com.placementos.entity.SkillPriorityTier;
import com.placementos.entity.User;
import com.placementos.entity.UserCareerProfile;
import com.placementos.entity.UserRoadmapItem;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.RoleSkillRequirementRepository;
import com.placementos.repository.SkillPrerequisiteRepository;
import com.placementos.repository.UserCareerProfileRepository;
import com.placementos.repository.UserRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Generates deterministic, prerequisite-ordered learning roadmaps using Kahn's topological sort
 * with a priority queue that places core skills (and their transitive prerequisites) before bonus skills.
 *
 * Historical progress safety:
 * - Existing COMPLETED, IN_PROGRESS, and SKIPPED roadmap items are preserved on regeneration.
 * - Skills already mastered with no prior roadmap item are omitted and listed as skippedMasteredSkills.
 * - Cycles in prerequisite edges fail fast with an explicit IllegalStateException.
 */
@Service
public class RoadmapGeneratorService {

    public static final int DEFAULT_WEEKLY_STUDY_HOURS = 10;
    private static final int DEFAULT_PREREQUISITE_TARGET_LEVEL = 2;

    private static final Logger log = LoggerFactory.getLogger(RoadmapGeneratorService.class);

    private final CareerRoleRepository roleRepository;
    private final RoleSkillRequirementRepository requirementRepository;
    private final SkillPrerequisiteRepository prerequisiteRepository;
    private final UserCareerProfileRepository careerProfileRepository;
    private final UserRoadmapItemRepository roadmapItemRepository;
    private final UserRepository userRepository;
    private final CareerEvidenceService evidenceService;
    private final ObjectMapper objectMapper;

    public RoadmapGeneratorService(
            CareerRoleRepository roleRepository,
            RoleSkillRequirementRepository requirementRepository,
            SkillPrerequisiteRepository prerequisiteRepository,
            UserCareerProfileRepository careerProfileRepository,
            UserRoadmapItemRepository roadmapItemRepository,
            UserRepository userRepository,
            CareerEvidenceService evidenceService,
            ObjectMapper objectMapper
    ) {
        this.roleRepository = roleRepository;
        this.requirementRepository = requirementRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.careerProfileRepository = careerProfileRepository;
        this.roadmapItemRepository = roadmapItemRepository;
        this.userRepository = userRepository;
        this.evidenceService = evidenceService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RoadmapPlanResult generateAndPersist(Long userId, Long roleId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        CareerRole role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Career role not found"));

        List<RoleSkillRequirement> requirements = requirementRepository.findAllByRoleIdWithSkill(role.getId());
        List<SkillPrerequisite> allEdges = prerequisiteRepository.findAllWithSkills();

        int weeklyHours = careerProfileRepository.findByUser_Id(userId)
                .map(UserCareerProfile::getWeeklyStudyHours)
                .orElse(DEFAULT_WEEKLY_STUDY_HOURS);

        // Single roadmap query reused for both existing-status preservation and evidence flag
        List<UserRoadmapItem> existingItems =
                roadmapItemRepository.findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(userId, role.getId());
        Map<Long, UserRoadmapItem> existingBySkillId = new HashMap<>();
        Set<String> completedSlugs = new HashSet<>();
        for (UserRoadmapItem item : existingItems) {
            existingBySkillId.put(item.getSkill().getId(), item);
            if (item.getStatus() == RoadmapItemStatus.COMPLETED) {
                completedSlugs.add(item.getSkill().getSlug());
            }
        }

        CareerEvidenceReport evidence = evidenceService.buildEvidenceReport(userId, role.getDsaTargetPoints(), completedSlugs);

        RoadmapPlanResult plan = planRoadmap(role, requirements, allEdges, evidence, existingBySkillId, weeklyHours);

        Map<Long, Skill> skillsById = new HashMap<>();
        for (RoleSkillRequirement req : requirements) {
            skillsById.put(req.getSkill().getId(), req.getSkill());
        }
        for (SkillPrerequisite edge : allEdges) {
            skillsById.put(edge.getSkill().getId(), edge.getSkill());
            skillsById.put(edge.getPrerequisiteSkill().getId(), edge.getPrerequisiteSkill());
        }

        List<UserRoadmapItem> toSave = new ArrayList<>();
        List<PlannedRoadmapItem> persistedView = new ArrayList<>(plan.items().size());

        for (PlannedRoadmapItem planned : plan.items()) {
            UserRoadmapItem entity = existingBySkillId.get(planned.skillId());
            String blockedJson = toJsonSafe(planned.blockedBy());
            String reason = truncate(planned.reason(), 500);

            if (entity == null) {
                Skill skill = skillsById.get(planned.skillId());
                entity = new UserRoadmapItem(
                        user,
                        role,
                        skill,
                        planned.stepOrder(),
                        planned.phaseLabel(),
                        planned.targetLevel(),
                        planned.currentEstimatedLevel(),
                        planned.gapScore(),
                        planned.blocked(),
                        blockedJson,
                        reason,
                        planned.estimatedHours()
                );
                entity.setStatus(planned.status());
                entity.setCompletedAt(planned.completedAt());
            } else {
                // Preserve existing historical status & completedAt timestamp strictly
                entity.setStepOrder(planned.stepOrder());
                entity.setPhaseLabel(planned.phaseLabel());
                entity.setTargetLevel(planned.targetLevel());
                entity.setEffectiveLevelSnapshot(planned.currentEstimatedLevel());
                entity.setGapScore(planned.gapScore());
                entity.setBlocked(planned.blocked());
                entity.setBlockedByJson(blockedJson);
                entity.setReason(reason);
                entity.setEstimatedHours(planned.estimatedHours());
            }
            toSave.add(entity);
        }

        List<UserRoadmapItem> saved = roadmapItemRepository.saveAllAndFlush(toSave);
        Map<Long, UserRoadmapItem> savedBySkillId = new HashMap<>();
        for (UserRoadmapItem s : saved) {
            savedBySkillId.put(s.getSkill().getId(), s);
        }

        for (PlannedRoadmapItem planned : plan.items()) {
            UserRoadmapItem s = savedBySkillId.get(planned.skillId());
            persistedView.add(new PlannedRoadmapItem(
                    s != null ? s.getId() : planned.id(),
                    planned.skillId(),
                    planned.skillSlug(),
                    planned.skillName(),
                    planned.category(),
                    planned.priorityTier(),
                    planned.stepOrder(),
                    planned.phaseLabel(),
                    s != null ? s.getStatus() : planned.status(),
                    planned.targetLevel(),
                    planned.currentEstimatedLevel(),
                    planned.gapScore(),
                    planned.confidence(),
                    planned.blocked(),
                    planned.prerequisites(),
                    planned.blockedBy(),
                    planned.reason(),
                    planned.estimatedHours(),
                    s != null ? s.getCompletedAt() : planned.completedAt()
            ));
        }

        return new RoadmapPlanResult(
                plan.roleId(),
                plan.roleCode(),
                plan.roleName(),
                plan.weeklyStudyHours(),
                persistedView.size(),
                plan.completedCount(),
                plan.inProgressCount(),
                plan.remainingCount(),
                plan.totalEstimatedHoursRemaining(),
                plan.estimatedWeeksRemaining(),
                List.copyOf(persistedView),
                plan.skippedMasteredSkills()
        );
    }

    /**
     * Pure deterministic planning algorithm (directly unit-testable without Spring context).
     */
    public RoadmapPlanResult planRoadmap(
            CareerRole role,
            List<RoleSkillRequirement> requirements,
            List<SkillPrerequisite> allEdges,
            CareerEvidenceReport evidence,
            Map<Long, UserRoadmapItem> existingBySkillId,
            int weeklyStudyHours
    ) {
        int safeWeeklyHours = Math.max(1, weeklyStudyHours);

        // Index prerequisites by skillId: skillId -> list of prerequisite Skills
        Map<Long, List<Skill>> prereqsBySkillId = new HashMap<>();
        Map<Long, Skill> skillLookup = new HashMap<>();
        for (RoleSkillRequirement req : requirements) {
            skillLookup.put(req.getSkill().getId(), req.getSkill());
        }
        for (SkillPrerequisite edge : allEdges) {
            Skill skill = edge.getSkill();
            Skill prereq = edge.getPrerequisiteSkill();
            skillLookup.put(skill.getId(), skill);
            skillLookup.put(prereq.getId(), prereq);
            prereqsBySkillId.computeIfAbsent(skill.getId(), k -> new ArrayList<>()).add(prereq);
        }

        // Index role requirements by skillId
        Map<Long, RoleSkillRequirement> reqBySkillId = new LinkedHashMap<>();
        for (RoleSkillRequirement req : requirements) {
            reqBySkillId.put(req.getSkill().getId(), req);
        }

        // Expand transitively from all role requirements (and any preserved historical items)
        Set<Long> includedIds = new HashSet<>(reqBySkillId.keySet());
        if (existingBySkillId != null) {
            includedIds.addAll(existingBySkillId.keySet());
        }

        Deque<Long> expandQueue = new ArrayDeque<>(includedIds);
        while (!expandQueue.isEmpty()) {
            Long currentId = expandQueue.poll();
            for (Skill prereq : prereqsBySkillId.getOrDefault(currentId, List.of())) {
                if (includedIds.add(prereq.getId())) {
                    expandQueue.add(prereq.getId());
                }
            }
        }

        // Build mutable node descriptors
        Map<Long, RoadmapNode> nodes = new HashMap<>();
        for (Long skillId : includedIds) {
            Skill skill = skillLookup.get(skillId);
            if (skill == null) {
                continue;
            }
            RoleSkillRequirement req = reqBySkillId.get(skillId);
            SkillEvidence ev = evidence.getSkillEvidence(skill.getSlug());
            UserRoadmapItem existing = existingBySkillId != null ? existingBySkillId.get(skillId) : null;

            int targetLevel = req != null ? req.getRequiredLevel() : DEFAULT_PREREQUISITE_TARGET_LEVEL;
            SkillPriorityTier tier = req != null ? req.getPriorityTier() : SkillPriorityTier.CORE;
            double weight = req != null ? req.getWeight() : 4.0;
            boolean isTransitiveFoundation = (req == null);

            int currentLevel = ev.estimatedLevel();
            int gap = Math.max(0, targetLevel - currentLevel);
            double rawPriority = SkillGapAnalyzerService.computePriorityScore(weight, tier, gap, targetLevel);
            int estimatedHours = SkillGapAnalyzerService.estimateRemainingHours(skill.getEstimatedHours(), gap, targetLevel);

            RoadmapItemStatus status = existing != null ? existing.getStatus() : RoadmapItemStatus.NOT_STARTED;
            Instant completedAt = existing != null ? existing.getCompletedAt() : null;

            nodes.put(skillId, new RoadmapNode(
                    skill,
                    existing != null ? existing.getId() : null,
                    req,
                    tier,
                    isTransitiveFoundation,
                    targetLevel,
                    currentLevel,
                    gap,
                    ev.confidence(),
                    ev.mentionedInResume(),
                    ev.verifiedEvidenceScore(),
                    ev.selfAssessedLevel(),
                    rawPriority,
                    rawPriority,
                    tierRank(tier, isTransitiveFoundation),
                    estimatedHours,
                    status,
                    completedAt,
                    existing != null
            ));
        }

        // Build subgraph adjacency (prerequisite -> dependent) and in-degree map
        Map<Long, List<Long>> dependents = new HashMap<>();
        Map<Long, Integer> inDegree = new HashMap<>();
        for (Long id : nodes.keySet()) {
            dependents.put(id, new ArrayList<>());
            inDegree.put(id, 0);
        }

        for (Long skillId : nodes.keySet()) {
            for (Skill prereq : prereqsBySkillId.getOrDefault(skillId, List.of())) {
                if (nodes.containsKey(prereq.getId())) {
                    dependents.get(prereq.getId()).add(skillId);
                    inDegree.put(skillId, inDegree.get(skillId) + 1);
                }
            }
        }

        // Propagate priority backward from dependents to prerequisites so foundations of CORE skills come early
        List<Long> reverseOrder = computeTopologicalOrderOrThrow(nodes, dependents, inDegree);
        for (int i = reverseOrder.size() - 1; i >= 0; i--) {
            Long id = reverseOrder.get(i);
            RoadmapNode node = nodes.get(id);
            for (Long depId : dependents.get(id)) {
                RoadmapNode dep = nodes.get(depId);
                if (dep.effectiveTierRank < node.effectiveTierRank) {
                    node.effectiveTierRank = dep.effectiveTierRank;
                }
                double inherited = dep.effectivePriority * 0.90;
                if (inherited > node.effectivePriority) {
                    node.effectivePriority = inherited;
                }
            }
        }

        // Priority-ordered Kahn's topological sort
        Map<Long, Integer> workingInDegree = new HashMap<>(inDegree);
        PriorityQueue<RoadmapNode> pq = new PriorityQueue<>(
                Comparator.comparingInt((RoadmapNode n) -> n.effectiveTierRank)
                        .thenComparing(Comparator.comparingDouble((RoadmapNode n) -> n.effectivePriority).reversed())
                        .thenComparingInt(n -> n.estimatedHours)
                        .thenComparing(n -> n.skill.getName(), String.CASE_INSENSITIVE_ORDER)
        );

        for (Map.Entry<Long, Integer> entry : workingInDegree.entrySet()) {
            if (entry.getValue() == 0) {
                pq.add(nodes.get(entry.getKey()));
            }
        }

        List<RoadmapNode> orderedNodes = new ArrayList<>(nodes.size());
        while (!pq.isEmpty()) {
            RoadmapNode current = pq.poll();
            orderedNodes.add(current);
            for (Long nextId : dependents.get(current.skill.getId())) {
                int nextDeg = workingInDegree.get(nextId) - 1;
                workingInDegree.put(nextId, nextDeg);
                if (nextDeg == 0) {
                    pq.add(nodes.get(nextId));
                }
            }
        }

        // Determine mastery & emit ordered items (skip newly mastered skills; preserve existing history!)
        List<PlannedRoadmapItem> items = new ArrayList<>();
        List<String> skippedMastered = new ArrayList<>();
        int stepOrder = 1;
        int completedCount = 0;
        int inProgressCount = 0;
        int remainingCount = 0;
        int totalRemainingHours = 0;

        for (RoadmapNode node : orderedNodes) {
            boolean mastered = node.currentLevel >= node.targetLevel;
            if (mastered && !node.hadExistingRow) {
                skippedMastered.add(node.skill.getName());
                continue;
            }

            List<String> prereqNames = new ArrayList<>();
            List<String> blockedBy = new ArrayList<>();
            List<String> skippedPrereqs = new ArrayList<>();
            for (Skill prereq : prereqsBySkillId.getOrDefault(node.skill.getId(), List.of())) {
                RoadmapNode pNode = nodes.get(prereq.getId());
                if (pNode == null) {
                    continue;
                }
                prereqNames.add(pNode.skill.getName());
                // Intentional choice: only mastered or COMPLETED prerequisites satisfy blocking.
                // SKIPPED prerequisites preserve the user's choice while keeping downstream items flagged.
                boolean prereqSatisfied = pNode.currentLevel >= pNode.targetLevel
                        || pNode.status == RoadmapItemStatus.COMPLETED;
                if (!prereqSatisfied && node.status != RoadmapItemStatus.COMPLETED) {
                    blockedBy.add(pNode.skill.getName());
                    if (pNode.status == RoadmapItemStatus.SKIPPED) {
                        skippedPrereqs.add(pNode.skill.getName());
                    }
                }
            }
            prereqNames.sort(String.CASE_INSENSITIVE_ORDER);
            blockedBy.sort(String.CASE_INSENSITIVE_ORDER);
            skippedPrereqs.sort(String.CASE_INSENSITIVE_ORDER);

            RoadmapPhase phase = determinePhase(node);
            String reason = buildReason(node, role.getName(), blockedBy, skippedPrereqs);
            int hours = node.status == RoadmapItemStatus.COMPLETED || node.status == RoadmapItemStatus.SKIPPED
                    ? 0
                    : node.estimatedHours;

            if (node.status == RoadmapItemStatus.COMPLETED) {
                completedCount++;
            } else if (node.status == RoadmapItemStatus.IN_PROGRESS) {
                inProgressCount++;
                remainingCount++;
                totalRemainingHours += hours;
            } else if (node.status != RoadmapItemStatus.SKIPPED) {
                remainingCount++;
                totalRemainingHours += hours;
            }

            items.add(new PlannedRoadmapItem(
                    node.existingId,
                    node.skill.getId(),
                    node.skill.getSlug(),
                    node.skill.getName(),
                    node.skill.getCategory(),
                    node.tier,
                    stepOrder++,
                    phase,
                    node.status,
                    node.targetLevel,
                    node.currentLevel,
                    round2(node.effectivePriority),
                    node.confidence,
                    !blockedBy.isEmpty(),
                    List.copyOf(prereqNames),
                    List.copyOf(blockedBy),
                    reason,
                    hours,
                    node.completedAt
            ));
        }

        int estimatedWeeks = totalRemainingHours == 0
                ? 0
                : (int) Math.ceil((double) totalRemainingHours / safeWeeklyHours);

        skippedMastered.sort(String.CASE_INSENSITIVE_ORDER);

        return new RoadmapPlanResult(
                role.getId(),
                role.getCode(),
                role.getName(),
                safeWeeklyHours,
                items.size(),
                completedCount,
                inProgressCount,
                remainingCount,
                totalRemainingHours,
                estimatedWeeks,
                List.copyOf(items),
                List.copyOf(skippedMastered)
        );
    }

    private List<Long> computeTopologicalOrderOrThrow(
            Map<Long, RoadmapNode> nodes,
            Map<Long, List<Long>> dependents,
            Map<Long, Integer> inDegree
    ) {
        Map<Long, Integer> copy = new HashMap<>(inDegree);
        Deque<Long> queue = new ArrayDeque<>();
        for (Map.Entry<Long, Integer> entry : copy.entrySet()) {
            if (entry.getValue() == 0) {
                queue.add(entry.getKey());
            }
        }
        List<Long> order = new ArrayList<>(nodes.size());
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            order.add(id);
            for (Long dep : dependents.get(id)) {
                int updated = copy.get(dep) - 1;
                copy.put(dep, updated);
                if (updated == 0) {
                    queue.add(dep);
                }
            }
        }
        if (order.size() != nodes.size()) {
            List<String> cyclic = new ArrayList<>();
            for (Map.Entry<Long, Integer> entry : copy.entrySet()) {
                if (entry.getValue() > 0) {
                    cyclic.add(nodes.get(entry.getKey()).skill.getName());
                }
            }
            cyclic.sort(String.CASE_INSENSITIVE_ORDER);
            throw new IllegalStateException(
                    "Circular dependency detected in skill prerequisites involving: " + String.join(", ", cyclic)
            );
        }
        return order;
    }

    private int tierRank(SkillPriorityTier tier, boolean isTransitiveFoundation) {
        if (isTransitiveFoundation) {
            return 0;
        }
        return switch (tier) {
            case CORE -> 0;
            case IMPORTANT -> 1;
            case BONUS -> 2;
        };
    }

    private RoadmapPhase determinePhase(RoadmapNode node) {
        if (node.isTransitiveFoundation
                || (node.tier == SkillPriorityTier.CORE
                && (node.skill.getCategory() == SkillCategory.LANGUAGE || node.skill.getCategory() == SkillCategory.CORE_CS))) {
            return RoadmapPhase.FOUNDATION;
        }
        return switch (node.tier) {
            case CORE -> RoadmapPhase.CORE;
            case IMPORTANT -> RoadmapPhase.SPECIALIZATION;
            case BONUS -> RoadmapPhase.POLISH;
        };
    }

    private String buildReason(RoadmapNode node, String roleName, List<String> blockedBy, List<String> skippedPrereqs) {
        StringBuilder sb = new StringBuilder();
        if (node.status == RoadmapItemStatus.COMPLETED) {
            sb.append("Completed — historical progress preserved.");
        } else if (node.status == RoadmapItemStatus.SKIPPED) {
            sb.append("Skipped by user — historical choice preserved.");
        } else if (node.isTransitiveFoundation) {
            sb.append("Prerequisite foundation supporting required ").append(roleName).append(" skills.");
        } else {
            sb.append(node.tier).append(" skill for ").append(roleName)
                    .append(" (current: ").append(node.currentLevel)
                    .append("/4, target: ").append(node.targetLevel).append("/4");
            if (node.gap > 0) {
                sb.append(", gap: ").append(node.gap);
            }
            sb.append(").");
        }

        if (node.mentionedInResume && node.verifiedEvidenceScore == 0.0 && node.selfAssessedLevel == 0) {
            sb.append(" Listed in resume without verified evidence.");
        } else if (node.selfAssessedLevel > 0 && node.verifiedEvidenceScore == 0.0) {
            sb.append(" Current level is unverified self-assessment.");
        }

        if (!blockedBy.isEmpty()) {
            sb.append(" Complete prerequisite(s) first: ").append(String.join(", ", blockedBy)).append(".");
        }
        if (!skippedPrereqs.isEmpty()) {
            sb.append(" Note: prerequisite(s) skipped — verify readiness manually: ")
                    .append(String.join(", ", skippedPrereqs)).append(".");
        }
        return sb.toString();
    }

    private String toJsonSafe(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values == null ? List.of() : values);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize blockedBy prerequisites list: {}", ex.getMessage());
            return "[]";
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String truncate(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }

    private static final class RoadmapNode {
        final Skill skill;
        final Long existingId;
        final RoleSkillRequirement requirement;
        final SkillPriorityTier tier;
        final boolean isTransitiveFoundation;
        final int targetLevel;
        final int currentLevel;
        final int gap;
        final SkillConfidence confidence;
        final boolean mentionedInResume;
        final double verifiedEvidenceScore;
        final int selfAssessedLevel;
        final double basePriority;
        double effectivePriority;
        int effectiveTierRank;
        final int estimatedHours;
        final RoadmapItemStatus status;
        final Instant completedAt;
        final boolean hadExistingRow;

        RoadmapNode(
                Skill skill,
                Long existingId,
                RoleSkillRequirement requirement,
                SkillPriorityTier tier,
                boolean isTransitiveFoundation,
                int targetLevel,
                int currentLevel,
                int gap,
                SkillConfidence confidence,
                boolean mentionedInResume,
                double verifiedEvidenceScore,
                int selfAssessedLevel,
                double basePriority,
                double effectivePriority,
                int effectiveTierRank,
                int estimatedHours,
                RoadmapItemStatus status,
                Instant completedAt,
                boolean hadExistingRow
        ) {
            this.skill = skill;
            this.existingId = existingId;
            this.requirement = requirement;
            this.tier = tier;
            this.isTransitiveFoundation = isTransitiveFoundation;
            this.targetLevel = targetLevel;
            this.currentLevel = currentLevel;
            this.gap = gap;
            this.confidence = confidence;
            this.mentionedInResume = mentionedInResume;
            this.verifiedEvidenceScore = verifiedEvidenceScore;
            this.selfAssessedLevel = selfAssessedLevel;
            this.basePriority = basePriority;
            this.effectivePriority = effectivePriority;
            this.effectiveTierRank = effectiveTierRank;
            this.estimatedHours = estimatedHours;
            this.status = status;
            this.completedAt = completedAt;
            this.hadExistingRow = hadExistingRow;
        }
    }
}
