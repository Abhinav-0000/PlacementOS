package com.placementos;

import com.placementos.dto.career.CareerEvidenceReport;
import com.placementos.dto.career.CareerReadinessResult;
import com.placementos.dto.career.RoadmapPlanResult;
import com.placementos.dto.career.SkillGapReport;
import com.placementos.entity.CareerRole;
import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.DsaRevision;
import com.placementos.entity.ProblemStatus;
import com.placementos.entity.ReadinessSnapshot;
import com.placementos.entity.RecallResult;
import com.placementos.entity.ResumeDocument;
import com.placementos.entity.ResumeParseStatus;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.User;
import com.placementos.entity.UserCareerProfile;
import com.placementos.entity.UserRoadmapItem;
import com.placementos.entity.UserSkillAssessment;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.ReadinessSnapshotRepository;
import com.placementos.repository.ResumeAnalysisRepository;
import com.placementos.repository.ResumeRepository;
import com.placementos.repository.SkillRepository;
import com.placementos.repository.UserCareerProfileRepository;
import com.placementos.repository.UserRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import com.placementos.repository.UserSkillAssessmentRepository;
import com.placementos.service.CareerEvidenceService;
import com.placementos.service.CareerReadinessService;
import com.placementos.service.RoadmapGeneratorService;
import com.placementos.service.SkillGapAnalyzerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CareerIntelligenceIntegrationTest {

    @Autowired
    private CareerEvidenceService evidenceService;

    @Autowired
    private SkillGapAnalyzerService gapAnalyzerService;

    @Autowired
    private RoadmapGeneratorService roadmapGeneratorService;

    @Autowired
    private CareerReadinessService readinessService;

    @Autowired
    private CareerRoleRepository roleRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserCareerProfileRepository profileRepository;

    @Autowired
    private UserSkillAssessmentRepository assessmentRepository;

    @Autowired
    private UserRoadmapItemRepository roadmapItemRepository;

    @Autowired
    private ReadinessSnapshotRepository snapshotRepository;

    @Autowired
    private DsaProblemRepository problemRepository;

    @Autowired
    private DsaRevisionRepository revisionRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ResumeAnalysisRepository resumeAnalysisRepository;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        snapshotRepository.deleteAll();
        roadmapItemRepository.deleteAll();
        assessmentRepository.deleteAll();
        profileRepository.deleteAll();
        revisionRepository.deleteAll();
        problemRepository.deleteAll();
        resumeAnalysisRepository.deleteAll();
        resumeRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void resumeKeywordMentionsNeverAwardProficiencyAndUsersStayIsolated() {
        User alice = userRepository.saveAndFlush(new User("Alice", "alice.intel@example.com", "pw-hash-1"));
        User bob = userRepository.saveAndFlush(new User("Bob", "bob.intel@example.com", "pw-hash-2"));

        // Alice uploads a resume claiming Kubernetes, Kafka, Spring Boot, and Java
        ResumeDocument resume = new ResumeDocument(alice, "alice.pdf", UUID.randomUUID() + ".pdf", 12000L);
        resume.setParseStatus(ResumeParseStatus.COMPLETED);
        resume.setExtractedText("Skills: Java, Spring Boot, Kubernetes, Kafka, MySQL, Docker");
        resumeRepository.saveAndFlush(resume);

        // Alice also solves 4 HARD DSA problems + 2 strong independent revisions
        for (int i = 1; i <= 4; i++) {
            DsaProblem p = problemRepository.saveAndFlush(new DsaProblem(
                    alice, "Hard Problem " + i, null, Difficulty.HARD, "Dynamic Programming", ProblemStatus.SOLVED, null, LocalDate.now()
            ));
            if (i <= 2) {
                revisionRepository.saveAndFlush(new DsaRevision(
                        alice, p, RecallResult.EASY, 5, 25, true, "Clean recall",
                        0, 7, "Good recall", Instant.now().minusSeconds(3600), Instant.now().plusSeconds(86400 * 7)
                ));
            }
        }

        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        CareerEvidenceReport aliceEvidence = evidenceService.buildEvidenceReport(alice.getId(), javaRole.getId(), javaRole.getDsaTargetPoints());
        CareerEvidenceReport bobEvidence = evidenceService.buildEvidenceReport(bob.getId(), javaRole.getId(), javaRole.getDsaTargetPoints());

        // Resume keyword alone MUST yield 0 verified score, 0 estimated level, NONE confidence
        var k8s = aliceEvidence.getSkillEvidence("kubernetes");
        assertThat(k8s.mentionedInResume()).isTrue();
        assertThat(k8s.verifiedEvidenceScore()).isZero();
        assertThat(k8s.verifiedEvidenceLevel()).isZero();
        assertThat(k8s.estimatedLevel()).isZero();
        assertThat(k8s.confidence()).isEqualTo(SkillConfidence.NONE);

        // Alice's DSA evidence deduplicates 4 hard problems (4 * 4.0 = 16.0 pts) + 2 independent revisions
        assertThat(aliceEvidence.dsaSolvedTotal()).isEqualTo(4);
        assertThat(aliceEvidence.dsaWeightedPoints()).isEqualTo(16.0);
        assertThat(aliceEvidence.totalRevisions()).isEqualTo(2);
        assertThat(aliceEvidence.independentRecallRate()).isEqualTo(100.0);
        assertThat(aliceEvidence.getSkillEvidence("dsa").verifiedEvidenceScore()).isGreaterThan(0.0);
        assertThat(aliceEvidence.getSkillEvidence("dsa").confidence()).isEqualTo(SkillConfidence.MEDIUM);

        // Bob must see ZERO bleed-over from Alice's problems, revisions, or resume
        assertThat(bobEvidence.dsaSolvedTotal()).isZero();
        assertThat(bobEvidence.totalRevisions()).isZero();
        assertThat(bobEvidence.hasParsedResume()).isFalse();
        assertThat(bobEvidence.getSkillEvidence("kubernetes").mentionedInResume()).isFalse();
        assertThat(bobEvidence.getSkillEvidence("dsa").verifiedEvidenceScore()).isZero();
    }

    @Test
    void roadmapRegenerationPreservesCompletedItemsAndOrdersPrerequisitesFirst() {
        User alice = userRepository.saveAndFlush(new User("Alice Roadmap", "alice.roadmap@example.com", "pw-hash"));
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        profileRepository.saveAndFlush(new UserCareerProfile(alice, javaRole, 12));

        // 1. Initial roadmap generation
        RoadmapPlanResult first = roadmapGeneratorService.generateAndPersist(alice.getId(), javaRole.getId());
        assertThat(first.weeklyStudyHours()).isEqualTo(12);
        assertThat(first.totalItems()).isGreaterThan(10);

        Map<String, Integer> stepBySlug = first.items().stream()
                .collect(Collectors.toMap(RoadmapPlanResult.PlannedRoadmapItem::skillSlug, RoadmapPlanResult.PlannedRoadmapItem::stepOrder));

        // Verify prerequisite ordering holds across real catalogue edges
        assertThat(stepBySlug.get("java")).isLessThan(stepBySlug.get("oop"));
        assertThat(stepBySlug.get("oop")).isLessThan(stepBySlug.get("spring-boot"));
        assertThat(stepBySlug.get("spring-boot")).isLessThan(stepBySlug.get("spring-security"));
        assertThat(stepBySlug.get("sql")).isLessThan(stepBySlug.get("dbms"));
        assertThat(stepBySlug.get("dbms")).isLessThan(stepBySlug.get("mysql"));

        // 2. Mark Java as COMPLETED with explicit timestamp
        Instant completedAt = Instant.parse("2026-12-20T09:00:00Z");
        UserRoadmapItem javaItem = roadmapItemRepository.findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(alice.getId(), javaRole.getId())
                .stream()
                .filter(i -> "java".equals(i.getSkill().getSlug()))
                .findFirst()
                .orElseThrow();
        javaItem.setStatus(RoadmapItemStatus.COMPLETED);
        javaItem.setCompletedAt(completedAt);
        roadmapItemRepository.saveAndFlush(javaItem);

        // Add self-assessment on OOP so it becomes mastered & skipped only if not previously saved
        Skill sql = skillRepository.findBySlug("sql").orElseThrow();
        assessmentRepository.saveAndFlush(new UserSkillAssessment(alice, sql, 3, "Comfortable with joins", Instant.now()));

        // 3. Regenerate roadmap -> Java COMPLETED status & timestamp MUST be preserved!
        RoadmapPlanResult second = roadmapGeneratorService.generateAndPersist(alice.getId(), javaRole.getId());
        RoadmapPlanResult.PlannedRoadmapItem javaAfter = second.items().stream()
                .filter(i -> "java".equals(i.skillSlug()))
                .findFirst()
                .orElseThrow();

        assertThat(javaAfter.status()).isEqualTo(RoadmapItemStatus.COMPLETED);
        assertThat(javaAfter.completedAt()).isEqualTo(completedAt);
        assertThat(second.completedCount()).isEqualTo(1);

        // Verify OOP is no longer blocked by Java because Java's roadmap item is COMPLETED
        RoadmapPlanResult.PlannedRoadmapItem oopAfter = second.items().stream()
                .filter(i -> "oop".equals(i.skillSlug()))
                .findFirst()
                .orElseThrow();
        assertThat(oopAfter.blockedBy()).doesNotContain("Java");

        // Sync assessments keeps self-assessment intact while populating effective level
        evidenceService.syncExistingAssessments(alice.getId(), javaRole.getDsaTargetPoints());
        UserSkillAssessment reloadedSql = assessmentRepository.findByUser_IdAndSkill_Id(alice.getId(), sql.getId()).orElseThrow();
        assertThat(reloadedSql.getSelfAssessedLevel()).isEqualTo(3);
        assertThat(reloadedSql.getConfidence()).isEqualTo(SkillConfidence.LOW);
        assertThat(reloadedSql.getEffectiveLevel()).isEqualTo(3);
    }

    @Test
    void readinessCalculationAndSnapshotPersistenceWorkForEmptyAndActiveUsers() {
        User newbie = userRepository.saveAndFlush(new User("Newbie", "newbie@example.com", "pw-hash"));
        CareerRole sde = roleRepository.findByCode("SDE").orElseThrow();

        SkillGapReport gap = gapAnalyzerService.analyzeForRole(newbie.getId(), sde.getId());
        assertThat(gap.totalRequirements()).isGreaterThan(10);
        assertThat(gap.strongCount()).isZero();

        CareerReadinessResult result = readinessService.calculateForRole(newbie.getId(), sde.getId());
        assertThat(result.overallScore()).isZero();
        assertThat(result.pillars()).hasSize(5);
        assertThat(result.dataCaveats()).isNotEmpty();

        ReadinessSnapshot saved = readinessService.saveSnapshot(newbie.getId(), sde.getId());
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getFormulaVersion()).isEqualTo("v1.0");
        assertThat(saved.getBreakdownJson()).contains("technicalSkills");

        List<ReadinessSnapshot> history =
                snapshotRepository.findAllByUserIdAndRoleIdWithRoleOrderByCalculatedAtAsc(newbie.getId(), sde.getId());
        assertThat(history).hasSize(1);
    }

    @Test
    void nonAlgorithmicTopicsDoNotInflateDsaScoreAndTopicEvidenceIsCappedAtBeginner() {
        User dev = userRepository.saveAndFlush(new User("Dev Topic", "dev.topic@example.com", "pw-hash"));
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();

        // 10 HARD React + SQL problems (40 pts each) -> must NOT inflate algorithmic DSA score
        // and topic-only evidence MUST cap at 54.0 (level 2/4 BEGINNER), never ADVANCED (4/4).
        for (int i = 1; i <= 10; i++) {
            problemRepository.saveAndFlush(new DsaProblem(
                    dev, "SQL Challenge " + i, null, Difficulty.HARD, "SQL", ProblemStatus.SOLVED, null, LocalDate.now()
            ));
            problemRepository.saveAndFlush(new DsaProblem(
                    dev, "React Widget " + i, null, Difficulty.HARD, "React", ProblemStatus.SOLVED, null, LocalDate.now()
            ));
        }

        // 1 Graph problem titled Disjoint Set Union -> MUST count as algorithmic DSA, NOT SQL
        DsaProblem dsu = problemRepository.saveAndFlush(new DsaProblem(
                dev, "Accounts Merge", null, Difficulty.MEDIUM, "Disjoint Set Union", ProblemStatus.SOLVED, null, LocalDate.now()
        ));
        revisionRepository.saveAndFlush(new DsaRevision(
                dev, dsu, RecallResult.GOOD, 4, 20, true, "Clean DSU",
                0, 4, "Good", Instant.now().minusSeconds(600), Instant.now().plusSeconds(86400 * 4)
        ));

        CareerEvidenceReport ev = evidenceService.buildEvidenceReport(dev.getId(), javaRole.getId(), javaRole.getDsaTargetPoints());

        // Only the single MEDIUM DSU problem (2.5 pts) counts toward algorithmic DSA
        assertThat(ev.dsaSolvedTotal()).isEqualTo(1);
        assertThat(ev.dsaWeightedPoints()).isEqualTo(2.5);
        assertThat(ev.getSkillEvidence("sql").linkedDsaSolvedCount()).isEqualTo(10);
        assertThat(ev.getSkillEvidence("sql").verifiedEvidenceScore()).isEqualTo(CareerEvidenceService.TOPIC_ONLY_MAX_EVIDENCE_SCORE);
        assertThat(ev.getSkillEvidence("sql").verifiedEvidenceLevel()).isEqualTo(2);
        assertThat(ev.getSkillEvidence("react").verifiedEvidenceLevel()).isEqualTo(2);

        CareerReadinessResult readiness = readinessService.calculateForRole(dev.getId(), javaRole.getId());
        assertThat(readiness.dsaScore()).isEqualTo(2.5);
    }

    @Test
    void revisionsOnRevertedNonSolvedProblemsDoNotInflateRetentionMetrics() {
        User dev = userRepository.saveAndFlush(new User("Dev Rev", "dev.rev@example.com", "pw-hash"));
        CareerRole sde = roleRepository.findByCode("SDE").orElseThrow();

        DsaProblem solved = problemRepository.saveAndFlush(new DsaProblem(
                dev, "Two Sum", null, Difficulty.EASY, "Arrays", ProblemStatus.SOLVED, null, LocalDate.now()
        ));
        DsaProblem reverted = problemRepository.saveAndFlush(new DsaProblem(
                dev, "LRU Cache", null, Difficulty.MEDIUM, "Linked List", ProblemStatus.ATTEMPTED, null, null
        ));

        revisionRepository.saveAndFlush(new DsaRevision(
                dev, solved, RecallResult.EASY, 5, 10, true, "Solid",
                0, 7, "Easy", Instant.now().minusSeconds(600), Instant.now().plusSeconds(86400 * 7)
        ));
        revisionRepository.saveAndFlush(new DsaRevision(
                dev, reverted, RecallResult.EASY, 5, 15, true, "Reverted later",
                0, 7, "Easy", Instant.now().minusSeconds(300), Instant.now().plusSeconds(86400 * 7)
        ));

        CareerEvidenceReport ev = evidenceService.buildEvidenceReport(dev.getId(), sde.getId(), sde.getDsaTargetPoints());
        assertThat(ev.dsaSolvedTotal()).isEqualTo(1);
        assertThat(ev.totalRevisions()).isEqualTo(1); // reverted problem's revision excluded
    }

    @Test
    void switchingCareerRolesDoesNotDuplicateOrErasePriorRoadmapProgress() {
        User dev = userRepository.saveAndFlush(new User("Dev Switch", "dev.switch@example.com", "pw-hash"));
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        CareerRole frontendRole = roleRepository.findByCode("FRONTEND").orElseThrow();

        RoadmapPlanResult javaFirst = roadmapGeneratorService.generateAndPersist(dev.getId(), javaRole.getId());
        UserRoadmapItem javaItem = roadmapItemRepository
                .findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(dev.getId(), javaRole.getId())
                .stream()
                .filter(i -> "java".equals(i.getSkill().getSlug()))
                .findFirst()
                .orElseThrow();
        Instant doneAt = Instant.parse("2026-12-25T12:00:00Z");
        javaItem.setStatus(RoadmapItemStatus.COMPLETED);
        javaItem.setCompletedAt(doneAt);
        roadmapItemRepository.saveAndFlush(javaItem);

        // Switch & generate Frontend roadmap
        RoadmapPlanResult frontendPlan = roadmapGeneratorService.generateAndPersist(dev.getId(), frontendRole.getId());
        assertThat(frontendPlan.totalItems()).isGreaterThan(5);

        // Regenerate Java Backend roadmap -> zero duplicates & COMPLETED status preserved
        RoadmapPlanResult javaSecond = roadmapGeneratorService.generateAndPersist(dev.getId(), javaRole.getId());
        assertThat(javaSecond.totalItems()).isEqualTo(javaFirst.totalItems());
        assertThat(javaSecond.completedCount()).isEqualTo(1);
        RoadmapPlanResult.PlannedRoadmapItem reloadedJava = javaSecond.items().stream()
                .filter(i -> "java".equals(i.skillSlug()))
                .findFirst()
                .orElseThrow();
        assertThat(reloadedJava.status()).isEqualTo(RoadmapItemStatus.COMPLETED);
        assertThat(reloadedJava.completedAt()).isEqualTo(doneAt);

        // Distinct counts per role (no cross-role leakage)
        assertThat(roadmapItemRepository.countByUser_IdAndRole_Id(dev.getId(), javaRole.getId()))
                .isEqualTo(javaFirst.totalItems());
        assertThat(roadmapItemRepository.countByUser_IdAndRole_Id(dev.getId(), frontendRole.getId()))
                .isEqualTo(frontendPlan.totalItems());
    }
}
