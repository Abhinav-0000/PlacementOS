package com.placementos;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerEvidenceReport.SkillEvidence;
import com.placementos.dto.career.CareerReadinessResult;
import com.placementos.dto.career.RoadmapPlanResult;
import com.placementos.dto.career.SkillGapReport;
import com.placementos.dto.career.SkillGapReport.GapClassification;
import com.placementos.entity.CareerRole;
import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.SkillPrerequisite;
import com.placementos.entity.SkillPriorityTier;
import com.placementos.service.CareerEvidenceService;
import com.placementos.service.CareerReadinessService;
import com.placementos.service.RoadmapGeneratorService;
import com.placementos.service.SkillGapAnalyzerService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CareerIntelligenceUnitTest {

    private final SkillGapAnalyzerService gapService = new SkillGapAnalyzerService(null, null, null);
    private final RoadmapGeneratorService roadmapService = new RoadmapGeneratorService(
            null, null, null, null, null, null, null, new ObjectMapper()
    );
    private final CareerReadinessService readinessService = new CareerReadinessService(
            null, null, null, null, null, null, null, new ObjectMapper()
    );

    @Test
    void allRoleWeightConfigurationsSumToExactly100() {
        for (String code : List.of("JAVA_BACKEND", "FRONTEND", "FULL_STACK", "SDE", "DATA_ANALYST")) {
            CareerReadinessService.RoleWeights weights = CareerReadinessService.weightsForRole(code);
            assertThat(weights.sum())
                    .as("Weights for role %s must sum to 100", code)
                    .isEqualTo(100.0);
        }
    }

    @Test
    void gapAnalyzerClassifiesStrongNeedsImprovementMissingAndBonusCorrectly() {
        CareerRole role = role(1L, "JAVA_BACKEND", "Java Backend Developer", 100);
        Skill java = skill(1L, "java", "Java", SkillCategory.LANGUAGE, 30);
        Skill spring = skill(2L, "spring-boot", "Spring Boot", SkillCategory.BACKEND, 26);
        Skill sql = skill(3L, "sql", "SQL", SkillCategory.LANGUAGE, 20);
        Skill kafka = skill(4L, "kafka", "Kafka", SkillCategory.BACKEND, 16);

        List<RoleSkillRequirement> reqs = List.of(
                new RoleSkillRequirement(role, java, 3, 14.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, spring, 4, 14.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, sql, 3, 8.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, kafka, 2, 4.0, SkillPriorityTier.BONUS, false)
        );

        Map<String, SkillEvidence> map = new HashMap<>();
        map.put("java", evidence("java", 3, 75.0, 3, 3, SkillConfidence.HIGH, false));
        map.put("spring-boot", evidence("spring-boot", 2, 0.0, 0, 2, SkillConfidence.LOW, false));
        map.put("sql", evidence("sql", 0, 0.0, 0, 0, SkillConfidence.LOW, true)); // resume mention only
        map.put("kafka", evidence("kafka", 0, 0.0, 0, 0, SkillConfidence.NONE, false));

        CareerEvidenceReport report = emptyReport(1L, map);
        SkillGapReport gap = gapService.computeGapReport(role, reqs, report);

        assertThat(gap.strongCount()).isEqualTo(1);
        assertThat(gap.strongSkills()).extracting(SkillGapReport.SkillGapItem::skillSlug).containsExactly("java");
        assertThat(gap.needsImprovementCount()).isEqualTo(1);
        assertThat(gap.needsImprovementSkills()).extracting(SkillGapReport.SkillGapItem::skillSlug).containsExactly("spring-boot");
        assertThat(gap.missingCount()).isEqualTo(1);
        assertThat(gap.missingSkills()).extracting(SkillGapReport.SkillGapItem::skillSlug).containsExactly("sql");
        assertThat(gap.bonusCount()).isEqualTo(1);
        assertThat(gap.bonusSkills()).extracting(SkillGapReport.SkillGapItem::skillSlug).containsExactly("kafka");

        SkillGapReport.SkillGapItem sqlItem = gap.missingSkills().get(0);
        assertThat(sqlItem.mentionedInResume()).isTrue();
        assertThat(sqlItem.currentEstimatedLevel()).isZero();
        assertThat(sqlItem.explanation()).contains("no verified evidence");
    }

    @Test
    void roadmapRespectsPrerequisiteOrderPrioritizesCoreAndSkipsMasteredSkills() {
        CareerRole role = role(1L, "JAVA_BACKEND", "Java Backend Developer", 100);
        Skill java = skill(1L, "java", "Java", SkillCategory.LANGUAGE, 30);
        Skill oop = skill(2L, "oop", "Object-Oriented Programming", SkillCategory.CORE_CS, 16);
        Skill spring = skill(3L, "spring-boot", "Spring Boot", SkillCategory.BACKEND, 26);
        Skill security = skill(4L, "spring-security", "Spring Security", SkillCategory.BACKEND, 16);
        Skill kafka = skill(5L, "kafka", "Kafka", SkillCategory.BACKEND, 16);

        List<RoleSkillRequirement> reqs = List.of(
                new RoleSkillRequirement(role, java, 3, 14.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, oop, 3, 8.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, spring, 4, 14.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, security, 3, 8.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, kafka, 2, 3.0, SkillPriorityTier.BONUS, false)
        );

        List<SkillPrerequisite> edges = List.of(
                new SkillPrerequisite(oop, java),
                new SkillPrerequisite(spring, oop),
                new SkillPrerequisite(security, spring),
                new SkillPrerequisite(kafka, spring)
        );

        // Java is already mastered at level 4 -> should be skipped and satisfy OOP's prerequisite
        Map<String, SkillEvidence> map = Map.of(
                "java", evidence("java", 4, 85.0, 4, 4, SkillConfidence.HIGH, false)
        );
        RoadmapPlanResult plan = roadmapService.planRoadmap(role, reqs, edges, emptyReport(1L, map), Map.of(), 10);

        assertThat(plan.skippedMasteredSkills()).containsExactly("Java");
        List<String> order = plan.items().stream().map(RoadmapPlanResult.PlannedRoadmapItem::skillSlug).toList();
        assertThat(order).containsExactly("oop", "spring-boot", "spring-security", "kafka");

        // OOP is unblocked because Java is mastered; Spring Boot is blocked by OOP
        assertThat(plan.items().get(0).blocked()).isFalse();
        assertThat(plan.items().get(1).blocked()).isTrue();
        assertThat(plan.items().get(1).blockedBy()).containsExactly("Object-Oriented Programming");
        assertThat(plan.estimatedWeeksRemaining()).isEqualTo((int) Math.ceil(plan.totalEstimatedHoursRemaining() / 10.0));
    }

    @Test
    void roadmapRejectsCircularDependenciesFailFast() {
        CareerRole role = role(1L, "TEST_ROLE", "Test Role", 100);
        Skill a = skill(10L, "skill-a", "Skill A", SkillCategory.CORE_CS, 10);
        Skill b = skill(11L, "skill-b", "Skill B", SkillCategory.CORE_CS, 10);
        Skill c = skill(12L, "skill-c", "Skill C", SkillCategory.CORE_CS, 10);

        List<RoleSkillRequirement> reqs = List.of(
                new RoleSkillRequirement(role, a, 2, 10.0, SkillPriorityTier.CORE, true)
        );
        List<SkillPrerequisite> cycle = List.of(
                new SkillPrerequisite(a, b),
                new SkillPrerequisite(b, c),
                new SkillPrerequisite(c, a)
        );

        assertThatThrownBy(() -> roadmapService.planRoadmap(role, reqs, cycle, emptyReport(1L, Map.of()), Map.of(), 10))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Circular dependency detected");
    }

    @Test
    void readinessDiscountsUnverifiedSelfAssessmentsAndHandlesEmptyData() {
        CareerRole role = role(1L, "SDE", "Software Development Engineer", 150);
        Skill dsa = skill(1L, "dsa", "Data Structures & Algorithms", SkillCategory.CORE_CS, 60);
        List<RoleSkillRequirement> reqs = List.of(
                new RoleSkillRequirement(role, dsa, 4, 24.0, SkillPriorityTier.CORE, true)
        );

        // Empty user
        CareerEvidenceReport emptyEv = emptyReport(1L, Map.of());
        SkillGapReport emptyGap = gapService.computeGapReport(role, reqs, emptyEv);
        CareerReadinessResult emptyReadiness = readinessService.calculateReadiness(
                role, emptyGap, emptyEv, 0.0, Instant.parse("2026-12-31T00:00:00Z")
        );
        assertThat(emptyReadiness.overallScore()).isZero();
        assertThat(emptyReadiness.formulaVersion()).isEqualTo("v1.0");
        assertThat(emptyReadiness.recommendations()).isNotEmpty();

        // Self-declared 4/4 (LOW confidence) must score LOWER than verified 4/4 (HIGH confidence)
        Map<String, SkillEvidence> selfOnlyMap = Map.of(
                "dsa", evidence("dsa", 4, 0.0, 0, 4, SkillConfidence.LOW, false)
        );
        Map<String, SkillEvidence> verifiedMap = Map.of(
                "dsa", evidence("dsa", 4, 90.0, 4, 4, SkillConfidence.HIGH, false)
        );

        CareerReadinessResult selfResult = readinessService.calculateReadiness(
                role, gapService.computeGapReport(role, reqs, emptyReport(1L, selfOnlyMap)),
                emptyReport(1L, selfOnlyMap), 0.0, Instant.now()
        );
        CareerReadinessResult verifiedResult = readinessService.calculateReadiness(
                role, gapService.computeGapReport(role, reqs, emptyReport(1L, verifiedMap)),
                emptyReport(1L, verifiedMap), 0.0, Instant.now()
        );

        assertThat(selfResult.technicalSkillScore()).isEqualTo(65.0);
        assertThat(verifiedResult.technicalSkillScore()).isEqualTo(100.0);
        assertThat(selfResult.coreSkillCoverage()).isEqualTo(65.0);
        assertThat(verifiedResult.coreSkillCoverage()).isEqualTo(100.0);
        assertThat(selfResult.overallScore()).isLessThan(verifiedResult.overallScore());

        // NONE confidence MUST produce 0 contribution even if estimatedLevel were non-zero
        Map<String, SkillEvidence> noneConfMap = Map.of(
                "dsa", evidence("dsa", 0, 0.0, 0, 4, SkillConfidence.NONE, true)
        );
        CareerReadinessResult noneResult = readinessService.calculateReadiness(
                role, gapService.computeGapReport(role, reqs, emptyReport(1L, noneConfMap)),
                emptyReport(1L, noneConfMap), 0.0, Instant.now()
        );
        assertThat(noneResult.technicalSkillScore()).isZero();
        assertThat(noneResult.coreSkillCoverage()).isZero();
    }

    @Test
    void topicMappingUsesWordBoundariesAndAvoidsFalsePositives() {
        // Must NOT false-match ambiguous substrings
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Disjoint Set Union")).isNull();
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Software Architecture")).isNull();
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Detected Patterns")).isNull();
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Reactive Programming")).isNull();
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Placid Lakes Puzzle")).isNull();
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Arrays and Strings")).isNull();

        // Must accurately match explicit unambiguous topics
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("SQL")).isEqualTo("sql");
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("SQL Joins")).isEqualTo("sql");
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Window Functions")).isEqualTo("sql");
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("ACID Properties")).isEqualTo("dbms");
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("ReactJS Hooks")).isEqualTo("react");
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("System Design")).isEqualTo("system-design");
        assertThat(CareerEvidenceService.resolveDirectTopicSkillSlug("Low-Level Design")).isEqualTo("system-design");
    }

    @Test
    void skippedPrerequisitePreservesChoiceAndKeepsDownstreamFlagged() {
        CareerRole role = role(1L, "JAVA_BACKEND", "Java Backend Developer", 100);
        Skill java = skill(1L, "java", "Java", SkillCategory.LANGUAGE, 30);
        Skill spring = skill(2L, "spring-boot", "Spring Boot", SkillCategory.BACKEND, 26);

        List<RoleSkillRequirement> reqs = List.of(
                new RoleSkillRequirement(role, java, 3, 14.0, SkillPriorityTier.CORE, true),
                new RoleSkillRequirement(role, spring, 4, 14.0, SkillPriorityTier.CORE, true)
        );
        List<SkillPrerequisite> edges = List.of(new SkillPrerequisite(spring, java));

        com.placementos.entity.UserRoadmapItem skippedJava = new com.placementos.entity.UserRoadmapItem(
                null, role, java, 1, com.placementos.entity.RoadmapPhase.FOUNDATION, 3, 0, 10.0, false, null, "old", 30
        );
        skippedJava.setStatus(com.placementos.entity.RoadmapItemStatus.SKIPPED);

        RoadmapPlanResult plan = roadmapService.planRoadmap(
                role, reqs, edges, emptyReport(1L, Map.of()), Map.of(1L, skippedJava), 10
        );

        RoadmapPlanResult.PlannedRoadmapItem javaItem = plan.items().stream()
                .filter(i -> "java".equals(i.skillSlug())).findFirst().orElseThrow();
        RoadmapPlanResult.PlannedRoadmapItem springItem = plan.items().stream()
                .filter(i -> "spring-boot".equals(i.skillSlug())).findFirst().orElseThrow();

        assertThat(javaItem.status()).isEqualTo(com.placementos.entity.RoadmapItemStatus.SKIPPED);
        assertThat(springItem.blocked()).isTrue();
        assertThat(springItem.blockedBy()).containsExactly("Java");
        assertThat(springItem.reason()).contains("skipped — verify readiness manually");
    }

    @Test
    void skillGapClassificationCoversEdgeCases() {
        assertThat(SkillGapAnalyzerService.classify(SkillPriorityTier.CORE, 3, 3)).isEqualTo(GapClassification.STRONG);
        assertThat(SkillGapAnalyzerService.classify(SkillPriorityTier.BONUS, 2, 2)).isEqualTo(GapClassification.STRONG);
        assertThat(SkillGapAnalyzerService.classify(SkillPriorityTier.BONUS, 0, 2)).isEqualTo(GapClassification.BONUS);
        assertThat(SkillGapAnalyzerService.classify(SkillPriorityTier.CORE, 0, 3)).isEqualTo(GapClassification.MISSING);
        assertThat(SkillGapAnalyzerService.classify(SkillPriorityTier.IMPORTANT, 1, 3)).isEqualTo(GapClassification.NEEDS_IMPROVEMENT);
    }

    private CareerRole role(Long id, String code, String name, int dsaTarget) {
        CareerRole r = new CareerRole(code, name, "tagline", "description", dsaTarget, 1);
        ReflectionTestUtils.setField(r, "id", id);
        return r;
    }

    private Skill skill(Long id, String slug, String name, SkillCategory category, int hours) {
        Skill s = new Skill(slug, name, category, "desc", hours, null, category == SkillCategory.CORE_CS);
        ReflectionTestUtils.setField(s, "id", id);
        return s;
    }

    private SkillEvidence evidence(
            String slug, int self, double score, int evLevel, int estLevel, SkillConfidence conf, boolean resumeMention
    ) {
        return new SkillEvidence(slug, self, score, evLevel, estLevel, conf, resumeMention, false, 0, 0, null, List.of(), "test");
    }

    private CareerEvidenceReport emptyReport(Long userId, Map<String, SkillEvidence> skills) {
        return new CareerEvidenceReport(userId, 0, 0, 0, 0, 0.0, 0, 0.0, 0.0, false, 0, 0.0, skills);
    }
}
