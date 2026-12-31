package com.placementos;

import com.placementos.config.CareerCatalogDefinitions;
import com.placementos.config.CareerCatalogSeeder;
import com.placementos.entity.CareerRole;
import com.placementos.entity.ReadinessSnapshot;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.RoadmapPhase;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillConfidence;
import com.placementos.entity.SkillPrerequisite;
import com.placementos.entity.User;
import com.placementos.entity.UserCareerProfile;
import com.placementos.entity.UserRoadmapItem;
import com.placementos.entity.UserSkillAssessment;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.ReadinessSnapshotRepository;
import com.placementos.repository.RoleSkillRequirementRepository;
import com.placementos.repository.SkillPrerequisiteRepository;
import com.placementos.repository.SkillRepository;
import com.placementos.repository.UserCareerProfileRepository;
import com.placementos.repository.UserRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import com.placementos.repository.UserSkillAssessmentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class CareerFoundationIntegrationTest {

    @Autowired
    private CareerCatalogSeeder seeder;

    @Autowired
    private CareerRoleRepository roleRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private SkillPrerequisiteRepository prerequisiteRepository;

    @Autowired
    private RoleSkillRequirementRepository requirementRepository;

    @Autowired
    private UserCareerProfileRepository careerProfileRepository;

    @Autowired
    private UserSkillAssessmentRepository assessmentRepository;

    @Autowired
    private UserRoadmapItemRepository roadmapItemRepository;

    @Autowired
    private ReadinessSnapshotRepository snapshotRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    @AfterEach
    void cleanUserOwnedData() {
        snapshotRepository.deleteAll();
        roadmapItemRepository.deleteAll();
        assessmentRepository.deleteAll();
        careerProfileRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void seederPopulatesCatalogueAndIsIdempotentAcrossRepeatedRuns() {
        long rolesBefore = roleRepository.count();
        long skillsBefore = skillRepository.count();
        long prereqsBefore = prerequisiteRepository.count();
        long reqsBefore = requirementRepository.count();

        assertThat(rolesBefore).isEqualTo(CareerCatalogDefinitions.ROLES.size());
        assertThat(skillsBefore).isEqualTo(CareerCatalogDefinitions.SKILLS.size());
        assertThat(prereqsBefore).isEqualTo(CareerCatalogDefinitions.PREREQUISITES.size());
        assertThat(reqsBefore).isEqualTo(CareerCatalogDefinitions.ROLE_REQUIREMENTS.size());

        // Second execution must create zero duplicate rows
        seeder.seedCatalogue();

        assertThat(roleRepository.count()).isEqualTo(rolesBefore);
        assertThat(skillRepository.count()).isEqualTo(skillsBefore);
        assertThat(prerequisiteRepository.count()).isEqualTo(prereqsBefore);
        assertThat(requirementRepository.count()).isEqualTo(reqsBefore);

        // Verify grouped role-requirement count projection works
        List<RoleSkillRequirementRepository.RoleSkillCount> counts = requirementRepository.countGroupedByRoleId();
        assertThat(counts).hasSize(5);
    }

    @Test
    void persistsUserOwnedCareerEntitiesWithUniqueConstraintsAndOwnershipIsolation() {
        User alice = userRepository.saveAndFlush(new User("Alice Dev", "alice.career@example.com", "hashed-pw-1"));
        User bob = userRepository.saveAndFlush(new User("Bob Dev", "bob.career@example.com", "hashed-pw-2"));

        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        CareerRole frontendRole = roleRepository.findByCode("FRONTEND").orElseThrow();
        Skill javaSkill = skillRepository.findBySlug("java").orElseThrow();
        Skill springSkill = skillRepository.findBySlug("spring-boot").orElseThrow();

        // 1:1 UserCareerProfile
        careerProfileRepository.saveAndFlush(new UserCareerProfile(alice, javaRole, 12));
        assertThat(careerProfileRepository.findByUserIdWithRole(alice.getId()))
                .isPresent()
                .get()
                .extracting(p -> p.getTargetRole().getCode())
                .isEqualTo("JAVA_BACKEND");

        assertThatThrownBy(() -> careerProfileRepository.saveAndFlush(new UserCareerProfile(alice, frontendRole, 8)))
                .isInstanceOf(DataIntegrityViolationException.class);

        // UserSkillAssessment unique (user_id, skill_id)
        UserSkillAssessment assessment = new UserSkillAssessment(alice, javaSkill, 3, "Solid collections", Instant.now());
        assessment.setEvidenceScore(62.5);
        assessment.setEvidenceLevel(3);
        assessment.setEffectiveLevel(3);
        assessment.setConfidence(SkillConfidence.MEDIUM);
        assessmentRepository.saveAndFlush(assessment);

        assertThat(assessmentRepository.findAllByUserIdWithSkill(alice.getId())).hasSize(1);
        assertThat(assessmentRepository.findAllByUserIdWithSkill(bob.getId())).isEmpty();

        assertThatThrownBy(() -> assessmentRepository.saveAndFlush(
                new UserSkillAssessment(alice, javaSkill, 2, "Duplicate", Instant.now())
        )).isInstanceOf(DataIntegrityViolationException.class);

        // UserRoadmapItem unique (user_id, role_id, skill_id) + ownership query
        UserRoadmapItem item = new UserRoadmapItem(
                alice,
                javaRole,
                springSkill,
                1,
                RoadmapPhase.CORE,
                4,
                1,
                3.0,
                true,
                "[\"Java\",\"OOP\"]",
                "Core backend framework",
                26
        );
        item.setStatus(RoadmapItemStatus.IN_PROGRESS);
        UserRoadmapItem savedItem = roadmapItemRepository.saveAndFlush(item);

        assertThat(roadmapItemRepository.findByIdAndUser_Id(savedItem.getId(), alice.getId())).isPresent();
        assertThat(roadmapItemRepository.findByIdAndUser_Id(savedItem.getId(), bob.getId())).isEmpty();
        assertThat(roadmapItemRepository.findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(alice.getId(), javaRole.getId()))
                .hasSize(1);

        assertThatThrownBy(() -> roadmapItemRepository.saveAndFlush(new UserRoadmapItem(
                alice, javaRole, springSkill, 2, RoadmapPhase.CORE, 4, 1, 3.0, false, null, "Duplicate", 26
        ))).isInstanceOf(DataIntegrityViolationException.class);

        // ReadinessSnapshot persistence & ordering
        ReadinessSnapshot s1 = new ReadinessSnapshot(
                alice, javaRole, 52.0, 55.0, 48.0, 40.0, 60.0, 50.0,
                "{\"formula\":\"v1.0\"}", "[\"Kafka\"]", "v1.0", Instant.parse("2026-12-01T10:00:00Z")
        );
        ReadinessSnapshot s2 = new ReadinessSnapshot(
                alice, javaRole, 61.5, 65.0, 55.0, 50.0, 70.0, 60.0,
                "{\"formula\":\"v1.0\"}", "[]", "v1.0", Instant.parse("2026-12-15T10:00:00Z")
        );
        snapshotRepository.saveAllAndFlush(List.of(s1, s2));

        List<ReadinessSnapshot> snapshots =
                snapshotRepository.findAllByUserIdAndRoleIdWithRoleOrderByCalculatedAtAsc(alice.getId(), javaRole.getId());
        assertThat(snapshots).hasSize(2);
        assertThat(snapshots.get(0).getOverallScore()).isEqualTo(52.0);
        assertThat(snapshots.get(1).getOverallScore()).isEqualTo(61.5);
    }

    @Test
    void rejectsSelfLoopSkillPrerequisite() {
        Skill javaSkill = skillRepository.findBySlug("java").orElseThrow();
        assertThatThrownBy(() -> new SkillPrerequisite(javaSkill, javaSkill))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("itself");
    }

    @Test
    void prerequisiteGraphLoadsWithSkillsForRoleWithoutLazyErrors() {
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        var requirements = requirementRepository.findAllByRoleIdWithSkill(javaRole.getId());
        assertThat(requirements).isNotEmpty();

        List<Long> skillIds = requirements.stream().map(r -> r.getSkill().getId()).toList();
        var edges = prerequisiteRepository.findAllBySkillIdsWithSkills(skillIds);
        assertThat(edges).isNotEmpty();
        assertThat(edges.get(0).getPrerequisiteSkill().getName()).isNotBlank();
    }
}
