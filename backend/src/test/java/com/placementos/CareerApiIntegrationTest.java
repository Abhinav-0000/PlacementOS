package com.placementos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.common.ApiErrorResponse;
import com.placementos.dto.auth.RegisterRequest;
import com.placementos.dto.career.CreateReadinessSnapshotRequest;
import com.placementos.dto.career.GenerateRoadmapRequest;
import com.placementos.dto.career.SkillAssessmentItemRequest;
import com.placementos.dto.career.UpdateCareerProfileRequest;
import com.placementos.dto.career.UpdateRoadmapItemStatusRequest;
import com.placementos.dto.career.UpsertSkillAssessmentsRequest;
import com.placementos.entity.CareerRole;
import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.ProblemStatus;
import com.placementos.entity.ReadinessSnapshot;
import com.placementos.entity.RoadmapItemStatus;
import com.placementos.entity.Skill;
import com.placementos.entity.User;
import com.placementos.exception.GlobalExceptionHandler;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.ReadinessSnapshotRepository;
import com.placementos.repository.SkillRepository;
import com.placementos.repository.UserCareerProfileRepository;
import com.placementos.repository.UserRepository;
import com.placementos.repository.UserRoadmapItemRepository;
import com.placementos.repository.UserSkillAssessmentRepository;
import com.placementos.service.RoadmapGeneratorService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CareerApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CareerRoleRepository roleRepository;

    @Autowired
    private SkillRepository skillRepository;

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
    private UserRepository userRepository;

    @MockitoSpyBean
    private RoadmapGeneratorService roadmapGeneratorService;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        reset(roadmapGeneratorService);
        snapshotRepository.deleteAll();
        roadmapItemRepository.deleteAll();
        assessmentRepository.deleteAll();
        profileRepository.deleteAll();
        revisionRepository.deleteAll();
        problemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void publicCatalogueEndpointsWorkWithoutJwtAndUserEndpointsRequireAuth() throws Exception {
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();

        // Public read-only catalogue endpoints
        mockMvc.perform(get("/api/v1/career/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5));

        mockMvc.perform(get("/api/v1/career/roles/{roleId}", javaRole.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("JAVA_BACKEND"))
                .andExpect(jsonPath("$.data.skills.length()").isNotEmpty());

        mockMvc.perform(get("/api/v1/career/roles/{roleId}/skills", javaRole.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].prerequisites").isArray());

        mockMvc.perform(get("/api/v1/career/roles/999999"))
                .andExpect(status().isNotFound());

        // Every user-specific operation must reject unauthenticated calls with 401
        mockMvc.perform(get("/api/v1/career/profile")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/career/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 10))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/assessments")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/career/assessments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[]}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/career/roles")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/evidence")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/skill-gap")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/roadmap")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/career/roadmap/generate")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/career/roadmap/items/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.COMPLETED))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/readiness")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/readiness/compare")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/career/readiness/snapshots")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/career/readiness/snapshots")).andExpect(status().isUnauthorized());
    }

    @Test
    void endToEndProfileAssessmentsEvidenceGapRoadmapReadinessAndIsolationWork() throws Exception {
        String aliceToken = registerAndGetToken("Alice Career", "alice.api@example.com", "StrongPass#2026");
        String bobToken = registerAndGetToken("Bob Career", "bob.api@example.com", "StrongPass#2026");
        long aliceId = userRepository.findByEmail("alice.api@example.com").orElseThrow().getId();

        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        Skill javaSkill = skillRepository.findBySlug("java").orElseThrow();
        Skill springSkill = skillRepository.findBySlug("spring-boot").orElseThrow();

        // Missing profile returns explicit 404 PROFILE_NOT_FOUND
        mockMvc.perform(get("/api/v1/career/profile").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PROFILE_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/career/skill-gap").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PROFILE_NOT_FOUND"));

        // Invalid role & invalid weekly hours rejected
        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(999999L, 10))))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Alice selects JAVA_BACKEND
        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 14))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetRoleCode").value("JAVA_BACKEND"))
                .andExpect(jsonPath("$.data.weeklyStudyHours").value(14));

        // Seed 2 solved DSA problems for Alice
        problemRepository.saveAndFlush(new DsaProblem(
                userRepository.findById(aliceId).orElseThrow(),
                "Two Sum", null, Difficulty.EASY, "Arrays", ProblemStatus.SOLVED, null, LocalDate.now()
        ));
        problemRepository.saveAndFlush(new DsaProblem(
                userRepository.findById(aliceId).orElseThrow(),
                "Number of Islands", null, Difficulty.MEDIUM, "Graphs", ProblemStatus.SOLVED, null, LocalDate.now()
        ));

        // Invalid skill ID & invalid proficiency rejected
        mockMvc.perform(put("/api/v1/career/assessments")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpsertSkillAssessmentsRequest(List.of(
                                new SkillAssessmentItemRequest(999999L, 2, "bad")
                        )))))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/career/assessments")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpsertSkillAssessmentsRequest(List.of(
                                new SkillAssessmentItemRequest(javaSkill.getId(), 5, "out of range")
                        )))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Alice updates assessments
        mockMvc.perform(put("/api/v1/career/assessments")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpsertSkillAssessmentsRequest(List.of(
                                new SkillAssessmentItemRequest(javaSkill.getId(), 3, "Built REST APIs"),
                                new SkillAssessmentItemRequest(springSkill.getId(), 2, "Learning security")
                        )))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // Bob sees zero assessments from Alice
        mockMvc.perform(get("/api/v1/career/assessments").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Evidence & Skill Gap endpoints (userId must NOT be exposed in public evidence response)
        mockMvc.perform(get("/api/v1/career/evidence").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").doesNotExist())
                .andExpect(jsonPath("$.data.dsaSolvedTotal").value(2))
                .andExpect(jsonPath("$.data.dsaWeightedPoints").value(3.5));

        mockMvc.perform(get("/api/v1/career/skill-gap").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleCode").value("JAVA_BACKEND"))
                .andExpect(jsonPath("$.data.totalRequirements").isNumber());

        // Roadmap empty before generation
        mockMvc.perform(get("/api/v1/career/roadmap").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(0));

        // Generate roadmap for Alice
        MvcResult genResult = mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleCode").value("JAVA_BACKEND"))
                .andExpect(jsonPath("$.data.weeklyStudyHours").value(14))
                .andReturn();

        JsonNode items = objectMapper.readTree(genResult.getResponse().getContentAsString()).path("data").path("items");
        assertThat(items.size()).isGreaterThan(5);
        long firstItemId = items.get(0).path("id").asLong();
        long secondItemId = items.get(1).path("id").asLong();

        // Bob CANNOT modify Alice's roadmap item (404)
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", firstItemId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.COMPLETED))))
                .andExpect(status().isNotFound());

        // Alice marks first item COMPLETED
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", firstItemId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.COMPLETED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());

        // Alice marks second item SKIPPED, then invalid direct SKIPPED -> COMPLETED fails with 400
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", secondItemId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.SKIPPED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SKIPPED"));

        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", secondItemId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.COMPLETED))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_STATUS_TRANSITION"));

        // Regenerate preserves Alice's completed count
        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedCount").value(1));

        // Readiness calculation, compare across 5 roles & snapshot isolation
        mockMvc.perform(get("/api/v1/career/readiness").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.formulaVersion").value("v1.0"))
                .andExpect(jsonPath("$.data.pillars.length()").value(5));

        mockMvc.perform(get("/api/v1/career/readiness/compare").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5));

        mockMvc.perform(post("/api/v1/career/readiness/snapshots")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.roleCode").value("JAVA_BACKEND"));

        mockMvc.perform(get("/api/v1/career/readiness/snapshots")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // Bob cannot see Alice's readiness snapshots
        mockMvc.perform(get("/api/v1/career/readiness/snapshots")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void concurrentRoadmapGenerationConflictReturns409InsteadOf500() throws Exception {
        String token = registerAndGetToken("Race Tester", "race.api@example.com", "StrongPass#2026");
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();

        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 10))))
                .andExpect(status().isOk());

        doThrow(new DataIntegrityViolationException("uk_user_roadmap_user_role_skill"))
                .when(roadmapGeneratorService).generateAndPersist(anyLong(), anyLong());

        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ROADMAP_CONFLICT"));
    }

    @Test
    void mysqlDuplicateEntryConflictReturns409AndUnrelatedIntegrityErrorsDoNot() throws Exception {
        String token = registerAndGetToken("Integrity Tester", "integrity.api@example.com", "StrongPass#2026");
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();

        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 10))))
                .andExpect(status().isOk());

        // MySQL 1062 duplicate entry -> 409 ROADMAP_CONFLICT
        SQLException mysqlDup = new SQLException(
                "Duplicate entry '1-2-3' for key 'user_roadmap_items.uk_user_roadmap_user_role_skill'",
                "23000",
                1062
        );
        doThrow(new DataIntegrityViolationException("could not execute statement", mysqlDup))
                .when(roadmapGeneratorService).generateAndPersist(anyLong(), anyLong());

        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ROADMAP_CONFLICT"));

        // Unrelated FK failure (MySQL 1452) -> must NOT return 409
        SQLException fkFailure = new SQLException(
                "Cannot add or update a child row: a foreign key constraint fails",
                "23000",
                1452
        );
        doThrow(new DataIntegrityViolationException("could not execute statement", fkFailure))
                .when(roadmapGeneratorService).generateAndPersist(anyLong(), anyLong());

        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));

        // Unrelated NOT NULL failure (MySQL 1048) -> must NOT return 409
        SQLException notNullFailure = new SQLException("Column 'step_order' cannot be null", "23000", 1048);
        doThrow(new DataIntegrityViolationException("could not execute statement", notNullFailure))
                .when(roadmapGeneratorService).generateAndPersist(anyLong(), anyLong());

        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"));

        // Unrelated CHECK constraint failure (MySQL 3819) -> must NOT return 409
        SQLException checkFailure = new SQLException("Check constraint 'chk_hours' is violated", "HY000", 3819);
        doThrow(new DataIntegrityViolationException("could not execute statement", checkFailure))
                .when(roadmapGeneratorService).generateAndPersist(anyLong(), anyLong());

        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"));

        // Unrelated unique constraint on another table (MySQL 1062) -> must NOT return 409
        SQLException otherDup = new SQLException(
                "Duplicate entry 'x@example.com' for key 'users.uk_users_email'",
                "23000",
                1062
        );
        doThrow(new DataIntegrityViolationException("could not execute statement", otherDup))
                .when(roadmapGeneratorService).generateAndPersist(anyLong(), anyLong());

        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"));
    }

    @Test
    void validationAndMvcErrorHandlingReturnProper4xxResponses() throws Exception {
        String token = registerAndGetToken("Validation Tester", "validation.api@example.com", "StrongPass#2026");
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();
        CareerRole sdeRole = roleRepository.findByCode("SDE").orElseThrow();
        Skill javaSkill = skillRepository.findBySlug("java").orElseThrow();

        // H-1: Null item inside assessments array -> 400 (never 500)
        mockMvc.perform(put("/api/v1/career/assessments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // L-4: Duplicate skill IDs inside one batch -> 400 DUPLICATE_SKILL_ID
        mockMvc.perform(put("/api/v1/career/assessments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpsertSkillAssessmentsRequest(List.of(
                                new SkillAssessmentItemRequest(javaSkill.getId(), 2, "first"),
                                new SkillAssessmentItemRequest(javaSkill.getId(), 3, "second")
                        )))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_SKILL_ID"));

        // M-1: Unsupported HTTP method -> 405
        mockMvc.perform(delete("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errorCode").value("METHOD_NOT_ALLOWED"));

        // M-1: Unsupported media type -> 415
        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("UNSUPPORTED_MEDIA_TYPE"));

        // M-1: Unknown route -> 404
        mockMvc.perform(get("/api/v1/career/does-not-exist")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));

        // M-1: Malformed JSON -> 400 MALFORMED_JSON
        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("MALFORMED_JSON"));

        // M-1: Missing required query parameter handler -> 400 MISSING_PARAMETER
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/example");
        ResponseEntity<ApiErrorResponse> missingParamResp = handler.handleMissingRequestParam(
                new MissingServletRequestParameterException("roleId", "Long"),
                req
        );
        assertThat(missingParamResp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missingParamResp.getBody()).isNotNull();
        assertThat(missingParamResp.getBody().errorCode()).isEqualTo("MISSING_PARAMETER");

        // M-5: Conflicting query and body roleId rejected with 400 INVALID_PARAMETER
        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .param("roleId", javaRole.getId().toString())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateRoadmapRequest(sdeRole.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));

        mockMvc.perform(post("/api/v1/career/readiness/snapshots")
                        .param("roleId", javaRole.getId().toString())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateReadinessSnapshotRequest(sdeRole.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));

        // M-5: Matching query & body roleId succeeds; missing roleId falls back to profile
        mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .param("roleId", javaRole.getId().toString())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GenerateRoadmapRequest(javaRole.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleCode").value("JAVA_BACKEND"));

        mockMvc.perform(post("/api/v1/career/readiness/snapshots")
                        .param("roleId", javaRole.getId().toString())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateReadinessSnapshotRequest(javaRole.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.roleCode").value("JAVA_BACKEND"));

        // Missing roleId without profile returns 404 PROFILE_NOT_FOUND
        mockMvc.perform(post("/api/v1/career/readiness/snapshots")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PROFILE_NOT_FOUND"));

        // weeklyStudyHours null preserves existing value on update, defaults to 10 on create
        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.weeklyStudyHours").value(10));

        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 18))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.weeklyStudyHours").value(18));

        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(sdeRole.getId(), null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetRoleCode").value("SDE"))
                .andExpect(jsonPath("$.data.weeklyStudyHours").value(18));
    }

    @Test
    void roadmapLiveBlockingCompletedNeverBlockedAndReopenClearsCompletedAt() throws Exception {
        String token = registerAndGetToken("Roadmap Live", "live.roadmap@example.com", "StrongPass#2026");
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();

        mockMvc.perform(put("/api/v1/career/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCareerProfileRequest(javaRole.getId(), 12))))
                .andExpect(status().isOk());

        MvcResult genRes = mockMvc.perform(post("/api/v1/career/roadmap/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode initialItems = objectMapper.readTree(genRes.getResponse().getContentAsString()).path("data").path("items");

        // Find a blocked item and one of its prerequisite items present in the roadmap
        JsonNode blockedItem = null;
        String singlePrereqName = null;
        long singlePrereqItemId = -1;
        for (JsonNode node : initialItems) {
            if (node.path("blocked").asBoolean() && node.path("blockedBy").size() == 1) {
                String pName = node.path("blockedBy").get(0).asText();
                for (JsonNode candidate : initialItems) {
                    if (candidate.path("skillName").asText().equals(pName)) {
                        blockedItem = node;
                        singlePrereqName = pName;
                        singlePrereqItemId = candidate.path("id").asLong();
                        break;
                    }
                }
            }
            if (blockedItem != null) {
                break;
            }
        }
        assertThat(blockedItem).isNotNull();
        long downstreamItemId = blockedItem.path("id").asLong();
        String downstreamSkillName = blockedItem.path("skillName").asText();

        // Completing the sole prerequisite immediately unblocks downstream item on GET /roadmap (no regeneration!)
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", singlePrereqItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.COMPLETED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocked").value(false))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());

        MvcResult afterCompleteGet = mockMvc.perform(get("/api/v1/career/roadmap")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode afterItems = objectMapper.readTree(afterCompleteGet.getResponse().getContentAsString()).path("data").path("items");
        JsonNode downstreamAfter = findItemById(afterItems, downstreamItemId);
        assertThat(downstreamAfter.path("blocked").asBoolean()).isFalse();
        assertThat(downstreamAfter.path("blockedBy").size()).isZero();

        // Reopening prerequisite clears completedAt and immediately re-blocks downstream item
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", singlePrereqItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.IN_PROGRESS))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.completedAt").doesNotExist());

        MvcResult afterReopenGet = mockMvc.perform(get("/api/v1/career/roadmap")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode downstreamReblocked = findItemById(
                objectMapper.readTree(afterReopenGet.getResponse().getContentAsString()).path("data").path("items"),
                downstreamItemId
        );
        assertThat(downstreamReblocked.path("blocked").asBoolean()).isTrue();
        assertThat(downstreamReblocked.path("blockedBy").get(0).asText()).isEqualTo(singlePrereqName);

        // Marking a currently blocked item COMPLETED must NEVER report it as blocked
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", downstreamItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.COMPLETED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skillName").value(downstreamSkillName))
                .andExpect(jsonPath("$.data.blocked").value(false))
                .andExpect(jsonPath("$.data.blockedBy.length()").value(0))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());

        // Reopening downstream to NOT_STARTED clears completedAt and restores blocked state
        mockMvc.perform(patch("/api/v1/career/roadmap/items/{itemId}", downstreamItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoadmapItemStatusRequest(RoadmapItemStatus.NOT_STARTED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedAt").doesNotExist())
                .andExpect(jsonPath("$.data.blocked").value(true));
    }

    @Test
    void snapshotOrderingIsNewestFirstWithAndWithoutRoleFilterAndIsolated() throws Exception {
        String aliceToken = registerAndGetToken("Snap Alice", "snap.alice@example.com", "StrongPass#2026");
        String bobToken = registerAndGetToken("Snap Bob", "snap.bob@example.com", "StrongPass#2026");
        User alice = userRepository.findByEmail("snap.alice@example.com").orElseThrow();
        CareerRole javaRole = roleRepository.findByCode("JAVA_BACKEND").orElseThrow();

        ReadinessSnapshot older = snapshotRepository.saveAndFlush(new ReadinessSnapshot(
                alice, javaRole, 20.0, 15.0, 10.0, 0.0, 0.0, 0.0, "[]", "[]", "v1.0",
                Instant.parse("2026-12-01T10:00:00Z")
        ));
        ReadinessSnapshot newer = snapshotRepository.saveAndFlush(new ReadinessSnapshot(
                alice, javaRole, 45.0, 40.0, 35.0, 20.0, 40.0, 10.0, "[]", "[]", "v1.0",
                Instant.parse("2026-12-15T10:00:00Z")
        ));

        // Without roleId filter -> newest first
        mockMvc.perform(get("/api/v1/career/readiness/snapshots")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(newer.getId()))
                .andExpect(jsonPath("$.data[1].id").value(older.getId()));

        // With roleId filter -> ALSO newest first (consistent ordering)
        mockMvc.perform(get("/api/v1/career/readiness/snapshots")
                        .param("roleId", javaRole.getId().toString())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(newer.getId()))
                .andExpect(jsonPath("$.data[1].id").value(older.getId()));

        // Bob cannot see Alice's snapshots even when filtering by roleId
        mockMvc.perform(get("/api/v1/career/readiness/snapshots")
                        .param("roleId", javaRole.getId().toString())
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Cross-user isolation on compare/readiness/evidence/skill-gap/roadmap
        mockMvc.perform(get("/api/v1/career/readiness/compare")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data[0].overallScore").value(0.0));
    }

    private JsonNode findItemById(JsonNode items, long targetId) {
        for (JsonNode item : items) {
            if (item.path("id").asLong() == targetId) {
                return item;
            }
        }
        throw new AssertionError("Roadmap item not found in response: " + targetId);
    }

    private String registerAndGetToken(String fullName, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(fullName, email, password))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }
}
