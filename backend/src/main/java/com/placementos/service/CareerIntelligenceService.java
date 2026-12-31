package com.placementos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerEvidenceReport.SkillEvidence;
import com.placementos.dto.career.CareerEvidenceResponse;
import com.placementos.dto.career.CareerProfileResponse;
import com.placementos.dto.career.CareerReadinessResult;
import com.placementos.dto.career.CareerRoleDetailResponse;
import com.placementos.dto.career.CareerRoleResponse;
import com.placementos.dto.career.ReadinessSnapshotResponse;
import com.placementos.dto.career.RoadmapPlanResult;
import com.placementos.dto.career.RoadmapPlanResult.PlannedRoadmapItem;
import com.placementos.dto.career.RoleSkillResponse;
import com.placementos.dto.career.SkillAssessmentItemRequest;
import com.placementos.dto.career.SkillAssessmentResponse;
import com.placementos.dto.career.SkillGapReport;
import com.placementos.dto.career.UpdateCareerProfileRequest;
import com.placementos.dto.career.UpsertSkillAssessmentsRequest;
import com.placementos.entity.CareerRole;
import com.placementos.entity.ProficiencyLevel;
import com.placementos.entity.ReadinessSnapshot;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillPrerequisite;
import com.placementos.entity.SkillPriorityTier;
import com.placementos.entity.User;
import com.placementos.entity.UserCareerProfile;
import com.placementos.entity.UserRoadmapItem;
import com.placementos.entity.UserSkillAssessment;
import com.placementos.exception.ApiException;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.ReadinessSnapshotRepository;
import com.placementos.repository.RoleSkillRequirementRepository;
import com.placementos.repository.SkillPrerequisiteRepository;
import com.placementos.repository.SkillRepository;
import com.placementos.repository.UserCareerProfileRepository;
import com.placementos.repository.UserRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import com.placementos.repository.UserSkillAssessmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Orchestration facade exposing Phase 7A catalogue data and Phase 7B.1 intelligence
 * services through clean DTO-only methods for REST controllers.
 * Does NOT duplicate or alter Phase 7B.1 scoring formulas.
 */
@Service
public class CareerIntelligenceService {

    private static final Logger log = LoggerFactory.getLogger(CareerIntelligenceService.class);
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};
    private static final TypeReference<List<CareerReadinessResult.PillarBreakdown>> PILLAR_LIST_TYPE = new TypeReference<>() {};
    private static final int DEFAULT_PREREQUISITE_TARGET_LEVEL = 2;
    private static final String ROADMAP_UNIQUE_CONSTRAINT = "uk_user_roadmap_user_role_skill";
    private static final Pattern UNSAFE_TEXT_CHARS =
            Pattern.compile("[\\p{Cntrl}\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]");

    private final CareerRoleRepository roleRepository;
    private final SkillRepository skillRepository;
    private final RoleSkillRequirementRepository requirementRepository;
    private final SkillPrerequisiteRepository prerequisiteRepository;
    private final UserCareerProfileRepository profileRepository;
    private final UserSkillAssessmentRepository assessmentRepository;
    private final UserRoadmapItemRepository roadmapItemRepository;
    private final ReadinessSnapshotRepository snapshotRepository;
    private final UserRepository userRepository;
    private final CareerEvidenceService evidenceService;
    private final SkillGapAnalyzerService gapAnalyzerService;
    private final RoadmapGeneratorService roadmapGeneratorService;
    private final CareerReadinessService readinessService;
    private final ObjectMapper objectMapper;

    public CareerIntelligenceService(
            CareerRoleRepository roleRepository,
            SkillRepository skillRepository,
            RoleSkillRequirementRepository requirementRepository,
            SkillPrerequisiteRepository prerequisiteRepository,
            UserCareerProfileRepository profileRepository,
            UserSkillAssessmentRepository assessmentRepository,
            UserRoadmapItemRepository roadmapItemRepository,
            ReadinessSnapshotRepository snapshotRepository,
            UserRepository userRepository,
            CareerEvidenceService evidenceService,
            SkillGapAnalyzerService gapAnalyzerService,
            RoadmapGeneratorService roadmapGeneratorService,
            CareerReadinessService readinessService,
            ObjectMapper objectMapper
    ) {
        this.roleRepository = roleRepository;
        this.skillRepository = skillRepository;
        this.requirementRepository = requirementRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.profileRepository = profileRepository;
        this.assessmentRepository = assessmentRepository;
        this.roadmapItemRepository = roadmapItemRepository;
        this.snapshotRepository = snapshotRepository;
        this.userRepository = userRepository;
        this.evidenceService = evidenceService;
        this.gapAnalyzerService = gapAnalyzerService;
        this.roadmapGeneratorService = roadmapGeneratorService;
        this.readinessService = readinessService;
        this.objectMapper = objectMapper;
    }

    // -------------------------------------------------------------------------
    // Public Catalogue Operations (read-only reference data)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CareerRoleResponse> listRoles() {
        List<CareerRole> roles = roleRepository.findAllByOrderByDisplayOrderAscNameAsc();
        Map<Long, Long> skillCounts = new HashMap<>();
        for (RoleSkillRequirementRepository.RoleSkillCount row : requirementRepository.countGroupedByRoleId()) {
            skillCounts.put(row.getRoleId(), row.getTotal());
        }
        Map<Long, Long> coreCounts = new HashMap<>();
        for (RoleSkillRequirementRepository.RoleSkillCount row
                : requirementRepository.countRequiredByPriorityTierGroupedByRoleId(SkillPriorityTier.CORE)) {
            coreCounts.put(row.getRoleId(), row.getTotal());
        }

        List<CareerRoleResponse> responses = new ArrayList<>(roles.size());
        for (CareerRole role : roles) {
            responses.add(new CareerRoleResponse(
                    role.getId(),
                    role.getCode(),
                    role.getName(),
                    role.getTagline(),
                    role.getDescription(),
                    role.getDsaTargetPoints(),
                    role.getDisplayOrder(),
                    skillCounts.getOrDefault(role.getId(), 0L),
                    coreCounts.getOrDefault(role.getId(), 0L)
            ));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public CareerRoleDetailResponse getRoleDetail(Long roleId) {
        CareerRole role = findRoleOrThrow(roleId);
        List<RoleSkillResponse> skills = buildRoleSkills(role);
        return new CareerRoleDetailResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.getTagline(),
                role.getDescription(),
                role.getDsaTargetPoints(),
                role.getDisplayOrder(),
                skills
        );
    }

    @Transactional(readOnly = true)
    public List<RoleSkillResponse> getRoleSkills(Long roleId) {
        CareerRole role = findRoleOrThrow(roleId);
        return buildRoleSkills(role);
    }

    // -------------------------------------------------------------------------
    // Authenticated User Operations (strictly scoped to principal userId)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public CareerProfileResponse getProfile(Long userId) {
        UserCareerProfile profile = profileRepository.findByUserIdWithRole(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "PROFILE_NOT_FOUND",
                        "No target career profile configured yet. Select a target role first."
                ));
        return toProfileResponse(profile);
    }

    /**
     * Creates or updates the user's career profile.
     * When {@code request.weeklyStudyHours()} is {@code null}, new profiles default to
     * {@link RoadmapGeneratorService#DEFAULT_WEEKLY_STUDY_HOURS} (10), whereas existing profiles
     * retain their previously saved value.
     */
    @Transactional
    public CareerProfileResponse upsertProfile(Long userId, UpdateCareerProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        CareerRole role = findRoleOrThrow(request.roleId());
        int weeklyHours = request.weeklyStudyHours() != null
                ? request.weeklyStudyHours()
                : RoadmapGeneratorService.DEFAULT_WEEKLY_STUDY_HOURS;

        UserCareerProfile profile = profileRepository.findByUser_Id(userId).orElse(null);
        if (profile == null) {
            profile = new UserCareerProfile(user, role, weeklyHours);
        } else {
            profile.setTargetRole(role);
            if (request.weeklyStudyHours() != null) {
                profile.setWeeklyStudyHours(weeklyHours);
            }
        }
        UserCareerProfile saved = profileRepository.saveAndFlush(profile);
        return toProfileResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SkillAssessmentResponse> listAssessments(Long userId) {
        int dsaTarget = resolveDsaTargetOrDefault(userId);
        CareerEvidenceReport evidence = evidenceService.buildEvidenceReport(userId, dsaTarget);
        List<UserSkillAssessment> rows = assessmentRepository.findAllByUserIdWithSkill(userId);

        List<SkillAssessmentResponse> responses = new ArrayList<>(rows.size());
        for (UserSkillAssessment row : rows) {
            Skill skill = row.getSkill();
            SkillEvidence ev = evidence.getSkillEvidence(skill.getSlug());
            responses.add(toAssessmentResponse(row, skill, ev));
        }
        return responses;
    }

    @Transactional
    public List<SkillAssessmentResponse> upsertAssessments(Long userId, UpsertSkillAssessmentsRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        // Reject duplicate skill IDs inside a single batch instead of silently overwriting
        Map<Long, SkillAssessmentItemRequest> bySkillId = new LinkedHashMap<>();
        Set<Long> duplicateIds = new LinkedHashSet<>();
        for (SkillAssessmentItemRequest item : request.items()) {
            if (bySkillId.putIfAbsent(item.skillId(), item) != null) {
                duplicateIds.add(item.skillId());
            }
        }
        if (!duplicateIds.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "DUPLICATE_SKILL_ID",
                    "Duplicate skill IDs are not allowed in the same request: " + duplicateIds
            );
        }

        // Batch-load requested skills and verify every ID exists in the catalogue
        Map<Long, Skill> skillsById = new HashMap<>();
        for (Skill skill : skillRepository.findAllById(bySkillId.keySet())) {
            skillsById.put(skill.getId(), skill);
        }
        for (Long requestedId : bySkillId.keySet()) {
            if (!skillsById.containsKey(requestedId)) {
                throw new ResourceNotFoundException("Skill not found: " + requestedId);
            }
        }

        // Batch-load existing assessments for this user to avoid N+1 lookups
        Map<Long, UserSkillAssessment> existingBySkillId = new HashMap<>();
        for (UserSkillAssessment existing : assessmentRepository.findAllByUserIdWithSkill(userId)) {
            existingBySkillId.put(existing.getSkill().getId(), existing);
        }

        Instant now = Instant.now();
        List<UserSkillAssessment> toSave = new ArrayList<>(bySkillId.size());
        for (SkillAssessmentItemRequest item : bySkillId.values()) {
            Skill skill = skillsById.get(item.skillId());
            String sanitizedNotes = sanitizeNotes(item.notes());

            UserSkillAssessment entity = existingBySkillId.get(skill.getId());
            if (entity == null) {
                entity = new UserSkillAssessment(user, skill, item.selfAssessedLevel(), sanitizedNotes, now);
            } else {
                entity.setSelfAssessedLevel(item.selfAssessedLevel());
                entity.setNotes(sanitizedNotes);
                entity.setAssessedAt(now);
            }
            toSave.add(entity);
        }

        assessmentRepository.saveAllAndFlush(toSave);

        // Synchronize cached evidence/confidence/effectiveLevel using Phase 7B.1 service
        int dsaTarget = resolveDsaTargetOrDefault(userId);
        evidenceService.syncExistingAssessments(userId, dsaTarget);

        return listAssessments(userId);
    }

    @Transactional(readOnly = true)
    public CareerEvidenceResponse getEvidence(Long userId, Long roleId) {
        CareerRole role = resolveTargetRole(userId, roleId);
        CareerEvidenceReport report =
                evidenceService.buildEvidenceReport(userId, role.getId(), role.getDsaTargetPoints());
        return CareerEvidenceResponse.from(report);
    }

    @Transactional(readOnly = true)
    public SkillGapReport getSkillGap(Long userId, Long roleId) {
        CareerRole role = resolveTargetRole(userId, roleId);
        return gapAnalyzerService.analyzeForRole(userId, role.getId());
    }

    @Transactional(readOnly = true)
    public RoadmapPlanResult getRoadmap(Long userId, Long roleId) {
        CareerRole role = resolveTargetRole(userId, roleId);
        int weeklyHours = profileRepository.findByUser_Id(userId)
                .map(UserCareerProfile::getWeeklyStudyHours)
                .orElse(RoadmapGeneratorService.DEFAULT_WEEKLY_STUDY_HOURS);

        List<UserRoadmapItem> rows =
                roadmapItemRepository.findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(userId, role.getId());
        if (rows.isEmpty()) {
            return new RoadmapPlanResult(
                    role.getId(),
                    role.getCode(),
                    role.getName(),
                    weeklyHours,
                    0, 0, 0, 0, 0, 0,
                    List.of(),
                    List.of()
            );
        }

        List<Long> skillIds = rows.stream().map(i -> i.getSkill().getId()).toList();
        Map<Long, List<Skill>> prereqsBySkillId = new HashMap<>();
        for (SkillPrerequisite edge : prerequisiteRepository.findAllBySkillIdsWithSkills(skillIds)) {
            prereqsBySkillId
                    .computeIfAbsent(edge.getSkill().getId(), k -> new ArrayList<>())
                    .add(edge.getPrerequisiteSkill());
        }

        Map<Long, UserRoadmapItem> rowBySkillId = new HashMap<>(rows.size());
        for (UserRoadmapItem row : rows) {
            rowBySkillId.put(row.getSkill().getId(), row);
        }

        Map<Long, RoleSkillRequirement> reqBySkillId = new HashMap<>();
        for (RoleSkillRequirement req : requirementRepository.findAllByRoleIdWithSkill(role.getId())) {
            reqBySkillId.put(req.getSkill().getId(), req);
        }

        CareerEvidenceReport evidence = evidenceService.buildEvidenceReport(userId, role.getId(), role.getDsaTargetPoints());

        int completedCount = 0;
        int inProgressCount = 0;
        int remainingCount = 0;
        int remainingHours = 0;
        List<PlannedRoadmapItem> items = new ArrayList<>(rows.size());

        for (UserRoadmapItem row : rows) {
            Skill skill = row.getSkill();
            SkillEvidence ev = evidence.getSkillEvidence(skill.getSlug());
            RoleSkillRequirement req = reqBySkillId.get(skill.getId());
            SkillPriorityTier tier = req != null ? req.getPriorityTier() : SkillPriorityTier.CORE;

            if (row.getStatus() == RoadmapItemStatus.COMPLETED) {
                completedCount++;
            } else if (row.getStatus() == RoadmapItemStatus.IN_PROGRESS) {
                inProgressCount++;
                remainingCount++;
                remainingHours += row.getEstimatedHours();
            } else if (row.getStatus() != RoadmapItemStatus.SKIPPED) {
                remainingCount++;
                remainingHours += row.getEstimatedHours();
            }

            List<Skill> prereqs = prereqsBySkillId.getOrDefault(skill.getId(), List.of());
            List<String> prereqNames = prereqs.stream()
                    .map(Skill::getName)
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
            List<String> blockedBy = computeLiveBlockedBy(row, prereqs, rowBySkillId, reqBySkillId, evidence);

            items.add(new PlannedRoadmapItem(
                    row.getId(),
                    skill.getId(),
                    skill.getSlug(),
                    skill.getName(),
                    skill.getCategory(),
                    tier,
                    row.getStepOrder(),
                    row.getPhaseLabel(),
                    row.getStatus(),
                    row.getTargetLevel(),
                    row.getEffectiveLevelSnapshot(),
                    row.getGapScore(),
                    ev.confidence(),
                    !blockedBy.isEmpty(),
                    prereqNames,
                    blockedBy,
                    row.getReason(),
                    row.getEstimatedHours(),
                    row.getCompletedAt()
            ));
        }

        int estimatedWeeks = remainingHours == 0
                ? 0
                : (int) Math.ceil((double) remainingHours / Math.max(1, weeklyHours));

        return new RoadmapPlanResult(
                role.getId(),
                role.getCode(),
                role.getName(),
                weeklyHours,
                items.size(),
                completedCount,
                inProgressCount,
                remainingCount,
                remainingHours,
                estimatedWeeks,
                items,
                List.of()
        );
    }

    /**
     * Intentionally NOT annotated with {@code @Transactional}:
     * commit-time {@link DataIntegrityViolationException}s thrown by
     * {@link RoadmapGeneratorService#generateAndPersist(Long, Long)} must propagate outside the
     * transaction proxy so genuine {@code uk_user_roadmap_user_role_skill} uniqueness conflicts
     * can be caught and translated cleanly to HTTP 409 ROADMAP_CONFLICT.
     * Adding {@code @Transactional} here would merge transactions and defer the flush/commit past
     * this try/catch block.
     */
    public RoadmapPlanResult generateRoadmap(Long userId, Long roleId) {
        CareerRole role = resolveTargetRole(userId, roleId);
        try {
            return roadmapGeneratorService.generateAndPersist(userId, role.getId());
        } catch (DataIntegrityViolationException ex) {
            if (isRoadmapUniqueConflict(ex)) {
                log.warn("Concurrent roadmap generation conflict for userId={} roleId={}", userId, role.getId());
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "ROADMAP_CONFLICT",
                        "Roadmap generation conflicted with a concurrent update. Please try again."
                );
            }
            log.error("Non-conflict data integrity violation during roadmap generation for userId={} roleId={}: {}",
                    userId, role.getId(), ex.getMostSpecificCause().getMessage(), ex);
            throw new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "INTERNAL_ERROR",
                    "An unexpected error occurred"
            );
        }
    }

    @Transactional
    public PlannedRoadmapItem updateRoadmapItemStatus(Long userId, Long itemId, RoadmapItemStatus nextStatus) {
        UserRoadmapItem item = roadmapItemRepository.findByIdAndUser_Id(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap item not found"));

        RoadmapItemStatus currentStatus = item.getStatus();
        validateStatusTransition(currentStatus, nextStatus);

        if (currentStatus != nextStatus) {
            item.setStatus(nextStatus);
            if (nextStatus == RoadmapItemStatus.COMPLETED) {
                item.setCompletedAt(Instant.now());
            } else {
                // Ensure completedAt is always null when reopening or moving to any non-COMPLETED state
                item.setCompletedAt(null);
            }
            item = roadmapItemRepository.saveAndFlush(item);
        }

        Skill skill = item.getSkill();
        CareerRole role = item.getRole();
        Map<Long, RoleSkillRequirement> reqBySkillId = new HashMap<>();
        for (RoleSkillRequirement req : requirementRepository.findAllByRoleIdWithSkill(role.getId())) {
            reqBySkillId.put(req.getSkill().getId(), req);
        }
        RoleSkillRequirement req = reqBySkillId.get(skill.getId());
        SkillPriorityTier tier = req != null ? req.getPriorityTier() : SkillPriorityTier.CORE;

        List<Skill> prereqs = prerequisiteRepository.findAllBySkillIdsWithSkills(List.of(skill.getId())).stream()
                .map(SkillPrerequisite::getPrerequisiteSkill)
                .toList();
        List<String> prereqNames = prereqs.stream()
                .map(Skill::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        Map<Long, UserRoadmapItem> rowBySkillId = new HashMap<>();
        for (UserRoadmapItem r : roadmapItemRepository
                .findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(userId, role.getId())) {
            rowBySkillId.put(r.getSkill().getId(), r);
        }

        CareerEvidenceReport evidence = evidenceService.buildEvidenceReport(userId, role.getId(), role.getDsaTargetPoints());
        SkillEvidence ev = evidence.getSkillEvidence(skill.getSlug());
        List<String> blockedBy = computeLiveBlockedBy(item, prereqs, rowBySkillId, reqBySkillId, evidence);

        return new PlannedRoadmapItem(
                item.getId(),
                skill.getId(),
                skill.getSlug(),
                skill.getName(),
                skill.getCategory(),
                tier,
                item.getStepOrder(),
                item.getPhaseLabel(),
                item.getStatus(),
                item.getTargetLevel(),
                item.getEffectiveLevelSnapshot(),
                item.getGapScore(),
                ev.confidence(),
                !blockedBy.isEmpty(),
                prereqNames,
                blockedBy,
                item.getReason(),
                item.getEstimatedHours(),
                item.getCompletedAt()
        );
    }

    @Transactional(readOnly = true)
    public CareerReadinessResult getReadiness(Long userId, Long roleId) {
        CareerRole role = resolveTargetRole(userId, roleId);
        return readinessService.calculateForRole(userId, role.getId());
    }

    @Transactional(readOnly = true)
    public List<CareerReadinessResult> compareReadinessAcrossRoles(Long userId) {
        List<CareerRole> roles = roleRepository.findAllByOrderByDisplayOrderAscNameAsc();
        List<CareerReadinessResult> results = new ArrayList<>(roles.size());
        for (CareerRole role : roles) {
            results.add(readinessService.calculateForRole(userId, role.getId()));
        }
        return results;
    }

    @Transactional
    public ReadinessSnapshotResponse saveReadinessSnapshot(Long userId, Long roleId) {
        CareerRole role = resolveTargetRole(userId, roleId);
        ReadinessSnapshot saved = readinessService.saveSnapshot(userId, role.getId());
        return toSnapshotResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ReadinessSnapshotResponse> listReadinessSnapshots(Long userId, Long roleId) {
        List<ReadinessSnapshot> snapshots;
        if (roleId != null) {
            CareerRole role = findRoleOrThrow(roleId);
            snapshots = snapshotRepository.findAllByUserIdAndRoleIdWithRoleOrderByCalculatedAtDesc(userId, role.getId());
        } else {
            snapshots = snapshotRepository.findAllByUserIdWithRoleOrderByCalculatedAtDesc(userId);
        }
        return snapshots.stream().map(this::toSnapshotResponse).toList();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Validates roadmap item status transitions.
     * Reopening {@code COMPLETED} items (to {@code NOT_STARTED}, {@code IN_PROGRESS}, or
     * {@code SKIPPED}) is intentionally permitted so users can correct mistakes or revisit skills;
     * {@code completedAt} is cleared whenever leaving {@code COMPLETED}.
     * Direct {@code SKIPPED -> COMPLETED} is rejected to preserve deliberate progress tracking.
     */
    static void validateStatusTransition(RoadmapItemStatus current, RoadmapItemStatus next) {
        if (current == next) {
            return;
        }
        if (current == RoadmapItemStatus.SKIPPED && next == RoadmapItemStatus.COMPLETED) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_STATUS_TRANSITION",
                    "Cannot mark a SKIPPED roadmap item directly as COMPLETED. Move it to NOT_STARTED or IN_PROGRESS first."
            );
        }
    }

    /**
     * Classifies whether a {@link DataIntegrityViolationException} represents a genuine duplicate
     * roadmap item conflict ({@code uk_user_roadmap_user_role_skill}) rather than an unrelated
     * FK, NOT NULL, CHECK, truncation, or other table's unique violation.
     */
    static boolean isRoadmapUniqueConflict(DataIntegrityViolationException ex) {
        boolean uniqueIndicatorFound = false;
        Throwable cause = ex;
        while (cause != null) {
            String msg = cause.getMessage() == null ? "" : cause.getMessage().toLowerCase(Locale.ROOT);
            if (msg.contains(ROADMAP_UNIQUE_CONSTRAINT)) {
                return true;
            }
            if (cause instanceof SQLException sqlEx) {
                int errorCode = sqlEx.getErrorCode();
                String sqlState = sqlEx.getSQLState();
                // Reject non-uniqueness MySQL/SQL errors explicitly (NOT NULL, FK, CHECK, truncation)
                if (errorCode == 1048 || errorCode == 1364 || errorCode == 1406
                        || errorCode == 1451 || errorCode == 1452 || errorCode == 3819) {
                    return false;
                }
                if (errorCode == 1062 || "23505".equals(sqlState)) {
                    if (msg.contains("uk_") && !msg.contains(ROADMAP_UNIQUE_CONSTRAINT)) {
                        return false;
                    }
                    uniqueIndicatorFound = true;
                } else if ("23000".equals(sqlState)
                        && (msg.contains("duplicate entry") || msg.contains("unique index") || msg.contains("unique constraint"))) {
                    if (msg.contains("uk_") && !msg.contains(ROADMAP_UNIQUE_CONSTRAINT)) {
                        return false;
                    }
                    uniqueIndicatorFound = true;
                }
            }
            if (msg.contains("foreign key") || msg.contains("referential integrity")
                    || msg.contains("not null") || msg.contains("cannot be null")
                    || msg.contains("null not allowed") || msg.contains("check constraint")) {
                return false;
            }
            cause = cause.getCause();
        }
        return uniqueIndicatorFound;
    }

    /**
     * Computes live blocking prerequisites matching {@link RoadmapGeneratorService}'s rule:
     * - A {@code COMPLETED} item is never reported as blocked.
     * - Only mastered ({@code estimatedLevel >= targetLevel}) or {@code COMPLETED} prerequisites
     *   satisfy blocking. {@code SKIPPED} prerequisites remain listed so users verify readiness manually.
     */
    private List<String> computeLiveBlockedBy(
            UserRoadmapItem item,
            List<Skill> prereqs,
            Map<Long, UserRoadmapItem> rowBySkillId,
            Map<Long, RoleSkillRequirement> reqBySkillId,
            CareerEvidenceReport evidence
    ) {
        if (item.getStatus() == RoadmapItemStatus.COMPLETED || prereqs.isEmpty()) {
            return List.of();
        }
        List<String> blockedBy = new ArrayList<>();
        for (Skill prereq : prereqs) {
            UserRoadmapItem prereqRow = rowBySkillId.get(prereq.getId());
            if (prereqRow != null && prereqRow.getStatus() == RoadmapItemStatus.COMPLETED) {
                continue;
            }
            int prereqTargetLevel;
            if (prereqRow != null) {
                prereqTargetLevel = prereqRow.getTargetLevel();
            } else {
                RoleSkillRequirement prereqReq = reqBySkillId.get(prereq.getId());
                prereqTargetLevel = prereqReq != null
                        ? prereqReq.getRequiredLevel()
                        : DEFAULT_PREREQUISITE_TARGET_LEVEL;
            }
            SkillEvidence prereqEv = evidence.getSkillEvidence(prereq.getSlug());
            if (prereqEv.estimatedLevel() < prereqTargetLevel) {
                blockedBy.add(prereq.getName());
            }
        }
        blockedBy.sort(String.CASE_INSENSITIVE_ORDER);
        return List.copyOf(blockedBy);
    }

    private List<RoleSkillResponse> buildRoleSkills(CareerRole role) {
        List<RoleSkillRequirement> reqs = requirementRepository.findAllByRoleIdWithSkill(role.getId());
        if (reqs.isEmpty()) {
            return List.of();
        }
        List<Long> skillIds = reqs.stream().map(r -> r.getSkill().getId()).toList();
        Map<Long, List<String>> prereqsBySkillId = new HashMap<>();
        for (SkillPrerequisite edge : prerequisiteRepository.findAllBySkillIdsWithSkills(skillIds)) {
            prereqsBySkillId
                    .computeIfAbsent(edge.getSkill().getId(), k -> new ArrayList<>())
                    .add(edge.getPrerequisiteSkill().getName());
        }
        prereqsBySkillId.values().forEach(list -> list.sort(String.CASE_INSENSITIVE_ORDER));

        return reqs.stream().map(req -> {
            Skill skill = req.getSkill();
            return new RoleSkillResponse(
                    skill.getId(),
                    skill.getSlug(),
                    skill.getName(),
                    skill.getCategory(),
                    skill.getDescription(),
                    skill.getEstimatedHours(),
                    skill.getResourceHint(),
                    skill.isCoreCs(),
                    req.getRequiredLevel(),
                    ProficiencyLevel.fromCode(req.getRequiredLevel()).getLabel(),
                    req.getWeight(),
                    req.getPriorityTier(),
                    req.isRequired(),
                    prereqsBySkillId.getOrDefault(skill.getId(), List.of())
            );
        }).toList();
    }

    private CareerRole findRoleOrThrow(Long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Career role not found"));
    }

    private CareerRole resolveTargetRole(Long userId, Long explicitRoleId) {
        if (explicitRoleId != null) {
            return findRoleOrThrow(explicitRoleId);
        }
        UserCareerProfile profile = profileRepository.findByUserIdWithRole(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "PROFILE_NOT_FOUND",
                        "No target career role selected yet. Select a target role or pass roleId."
                ));
        return profile.getTargetRole();
    }

    private int resolveDsaTargetOrDefault(Long userId) {
        return profileRepository.findByUserIdWithRole(userId)
                .map(p -> p.getTargetRole().getDsaTargetPoints())
                .orElse((int) CareerEvidenceService.DEFAULT_DSA_BENCHMARK_POINTS);
    }

    private CareerProfileResponse toProfileResponse(UserCareerProfile profile) {
        CareerRole role = profile.getTargetRole();
        return new CareerProfileResponse(
                profile.getId(),
                role.getId(),
                role.getCode(),
                role.getName(),
                profile.getWeeklyStudyHours(),
                profile.getUpdatedAt()
        );
    }

    private SkillAssessmentResponse toAssessmentResponse(UserSkillAssessment row, Skill skill, SkillEvidence ev) {
        return new SkillAssessmentResponse(
                row.getId(),
                skill.getId(),
                skill.getSlug(),
                skill.getName(),
                skill.getCategory(),
                row.getSelfAssessedLevel(),
                ev.verifiedEvidenceScore(),
                ev.verifiedEvidenceLevel(),
                ev.estimatedLevel(),
                ev.confidence(),
                ev.mentionedInResume(),
                row.getNotes(),
                ev.sources(),
                ev.explanation(),
                row.getAssessedAt(),
                row.getUpdatedAt()
        );
    }

    private ReadinessSnapshotResponse toSnapshotResponse(ReadinessSnapshot snapshot) {
        CareerRole role = snapshot.getRole();
        return new ReadinessSnapshotResponse(
                snapshot.getId(),
                role.getId(),
                role.getCode(),
                role.getName(),
                snapshot.getOverallScore(),
                snapshot.getSkillCoverageScore(),
                snapshot.getDsaScore(),
                snapshot.getRevisionScore(),
                snapshot.getResumeScore(),
                snapshot.getRoadmapScore(),
                readPillarList(snapshot.getBreakdownJson()),
                readStringList(snapshot.getGapsJson()),
                snapshot.getFormulaVersion(),
                snapshot.getCalculatedAt()
        );
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, STRING_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to deserialize JSON string list: {}", ex.getMessage());
            return List.of();
        }
    }

    private List<CareerReadinessResult.PillarBreakdown> readPillarList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, PILLAR_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to deserialize readiness pillar JSON: {}", ex.getMessage());
            return List.of();
        }
    }

    private String sanitizeNotes(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = UNSAFE_TEXT_CHARS.matcher(raw).replaceAll("").trim();
        return cleaned.isEmpty() ? null : (cleaned.length() > 500 ? cleaned.substring(0, 500) : cleaned);
    }
}
