package com.placementos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.auth.RegisterRequest;
import com.placementos.dto.job.CreateJobApplicationRequest;
import com.placementos.dto.job.CreateRoundRequest;
import com.placementos.dto.job.JobAnalyticsResponse;
import com.placementos.dto.job.UpdateJobApplicationRequest;
import com.placementos.dto.job.UpdateJobStatusRequest;
import com.placementos.dto.job.UpdateRoundRequest;
import com.placementos.entity.JobApplication;
import com.placementos.entity.JobApplicationEvent;
import com.placementos.entity.JobApplicationStatus;
import com.placementos.entity.JobEventType;
import com.placementos.entity.JobInterviewRound;
import com.placementos.entity.RoundOutcome;
import com.placementos.entity.RoundType;
import com.placementos.entity.User;
import com.placementos.repository.JobApplicationEventRepository;
import com.placementos.repository.JobApplicationRepository;
import com.placementos.repository.JobInterviewRoundRepository;
import com.placementos.repository.UserRepository;
import com.placementos.service.JobAnalyticsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
class JobApplicationIntegrationTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private JobInterviewRoundRepository roundRepository;

    @Autowired
    private JobApplicationEventRepository eventRepository;

    @Autowired
    private JobAnalyticsService jobAnalyticsService;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        eventRepository.deleteAll();
        roundRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ---------------------------------------------------------
    // 1. Authentication & Authorization
    // ---------------------------------------------------------

    @Test
    void allJobEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/jobs")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/jobs/analytics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/jobs/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/jobs").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/jobs/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/jobs/1/status").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/jobs/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/jobs/1/rounds").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/jobs/1/rounds/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/jobs/1/rounds/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void usersCannotAccessModifyOrDeleteAnotherUsersApplicationsOrRounds() throws Exception {
        String aliceToken = registerAndGetToken("Alice", "alice@example.com", "AlicePass#2026");
        String bobToken = registerAndGetToken("Bob", "bob@example.com", "BobPass#2026");

        long aliceAppId = createApplication(
                aliceToken, "Stripe", "Backend Engineer", "Bengaluru",
                JobApplicationStatus.INTERVIEW, LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 5)
        );
        long aliceRoundId = createRound(
                aliceToken, aliceAppId, 1, "DSA Screen", RoundType.TECHNICAL,
                Instant.parse("2027-01-02T10:00:00Z"), RoundOutcome.SCHEDULED
        );

        // Bob sees nothing in list or analytics
        mockMvc.perform(get("/api/v1/jobs").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/jobs/analytics").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalApplications").value(0))
                .andExpect(jsonPath("$.data.responseRate").value(0.0));

        // Direct foreign access returns 404 across all application & round endpoints
        mockMvc.perform(get("/api/v1/jobs/{id}", aliceAppId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/jobs/{id}", aliceAppId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateJobApplicationRequest(
                                "Hijacked", "Role", null, null, null, null,
                                JobApplicationStatus.REJECTED, null, null
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/jobs/{id}/status", aliceAppId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateJobStatusRequest(JobApplicationStatus.REJECTED, "hack")
                        )))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/jobs/{id}", aliceAppId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/jobs/{id}/rounds", aliceAppId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoundRequest(
                                2, "Sneak", RoundType.HR, null, RoundOutcome.SCHEDULED, null
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/jobs/{id}/rounds/{roundId}", aliceAppId, aliceRoundId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoundRequest(
                                1, "Hijacked Round", RoundType.HR, null, RoundOutcome.FAILED, null
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/jobs/{id}/rounds/{roundId}", aliceAppId, aliceRoundId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Alice's record remains intact
        mockMvc.perform(get("/api/v1/jobs/{id}", aliceAppId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.companyName").value("Stripe"))
                .andExpect(jsonPath("$.data.rounds.length()").value(1));
    }

    // ---------------------------------------------------------
    // 2. Application CRUD, Search, Filtering, Sorting & Validation
    // ---------------------------------------------------------

    @Test
    void applicationCrudLifecycleAndCascadeDeleteWorkCleanly() throws Exception {
        String token = registerAndGetToken("Ada Lovelace", "ada@example.com", "StrongPass#2026");

        CreateJobApplicationRequest create = new CreateJobApplicationRequest(
                "Atlassian",
                "SDE Graduate",
                "Java microservices role",
                "https://www.atlassian.com/company/careers",
                "Bengaluru",
                LocalDate.of(2027, 1, 15),
                JobApplicationStatus.SAVED,
                null,
                "Referral pending"
        );

        MvcResult created = mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.application.companyName").value("Atlassian"))
                .andExpect(jsonPath("$.data.application.status").value("SAVED"))
                .andExpect(jsonPath("$.data.application.appliedAt").doesNotExist())
                .andExpect(jsonPath("$.data.timeline.length()").value(1))
                .andExpect(jsonPath("$.data.timeline[0].eventType").value("CREATED"))
                .andExpect(jsonPath("$.data.timeline[0].newStatus").value("SAVED"))
                .andReturn();

        long appId = extractDataId(created, "application");

        // Update details without changing status -> DETAILS_UPDATED event appended
        UpdateJobApplicationRequest updateDetails = new UpdateJobApplicationRequest(
                "Atlassian",
                "Software Engineer I",
                "Updated description",
                "https://www.atlassian.com/company/careers",
                "Remote",
                LocalDate.of(2027, 1, 20),
                JobApplicationStatus.SAVED,
                null,
                "Updated note"
        );

        mockMvc.perform(put("/api/v1/jobs/{id}", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.jobRole").value("Software Engineer I"))
                .andExpect(jsonPath("$.data.application.location").value("Remote"))
                .andExpect(jsonPath("$.data.timeline.length()").value(2))
                .andExpect(jsonPath("$.data.timeline[0].eventType").value("DETAILS_UPDATED"));

        // Quick status transition SAVED -> APPLIED auto-sets appliedAt
        mockMvc.perform(patch("/api/v1/jobs/{id}/status", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateJobStatusRequest(JobApplicationStatus.APPLIED, "Submitted via portal")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.status").value("APPLIED"))
                .andExpect(jsonPath("$.data.application.appliedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.timeline.length()").value(3))
                .andExpect(jsonPath("$.data.timeline[0].eventType").value("STATUS_CHANGED"))
                .andExpect(jsonPath("$.data.timeline[0].previousStatus").value("SAVED"))
                .andExpect(jsonPath("$.data.timeline[0].newStatus").value("APPLIED"));

        // Add round so cascade delete is genuinely verified
        createRound(token, appId, 1, "Online Coding Test", RoundType.OA,
                Instant.parse("2027-01-25T10:00:00Z"), RoundOutcome.SCHEDULED);
        assertThat(roundRepository.count()).isEqualTo(1);
        assertThat(eventRepository.count()).isEqualTo(4);

        mockMvc.perform(delete("/api/v1/jobs/{id}", appId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertThat(applicationRepository.count()).isZero();
        assertThat(roundRepository.count()).isZero();
        assertThat(eventRepository.count()).isZero();
    }

    @Test
    void searchFilterAllowlistedSortAndValidationWork() throws Exception {
        String token = registerAndGetToken("Grace Hopper", "grace@example.com", "StrongPass#2026");

        createApplication(token, "Google", "SWE Intern", "Hyderabad",
                JobApplicationStatus.APPLIED, LocalDate.of(2026, 12, 10), LocalDate.of(2027, 1, 10));
        createApplication(token, "Amazon", "Backend Developer", "Bengaluru",
                JobApplicationStatus.OA, LocalDate.of(2026, 12, 12), LocalDate.of(2027, 1, 3));
        createApplication(token, "Microsoft", "Software Engineer", "Hyderabad",
                JobApplicationStatus.SAVED, null, LocalDate.of(2027, 1, 20));

        // Case-insensitive search across companyName and jobRole
        mockMvc.perform(get("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .param("search", "backend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("Amazon"));

        // Location + status filtering
        mockMvc.perform(get("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .param("location", "hyderabad")
                        .param("status", "APPLIED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("Google"));

        // Allowlisted sorting: companyName asc
        mockMvc.perform(get("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .param("sortBy", "companyName")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].companyName").value("Amazon"))
                .andExpect(jsonPath("$.data[1].companyName").value("Google"))
                .andExpect(jsonPath("$.data[2].companyName").value("Microsoft"));

        // Allowlisted sorting: deadline asc
        mockMvc.perform(get("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .param("sortBy", "deadline")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].companyName").value("Amazon"))
                .andExpect(jsonPath("$.data[1].companyName").value("Google"))
                .andExpect(jsonPath("$.data[2].companyName").value("Microsoft"));

        // Disallowed sortBy & sortDir rejected cleanly with 400
        mockMvc.perform(get("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .param("sortBy", "user.password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));

        mockMvc.perform(get("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .param("sortDir", "sideways"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));

        // Invalid rangeDays on analytics
        mockMvc.perform(get("/api/v1/jobs/analytics")
                        .header("Authorization", "Bearer " + token)
                        .param("rangeDays", "999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Invalid payload + unsafe URL
        CreateJobApplicationRequest invalid = new CreateJobApplicationRequest(
                "", "X", null, "javascript:alert(1)", null, null, null, null, null
        );
        mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.length()").isNotEmpty());
    }

    // ---------------------------------------------------------
    // 3. Status History Preservation & Timeline Ordering
    // ---------------------------------------------------------

    @Test
    void initialNonSavedStatusAndTransitionsRemainImmutableInTimeline() throws Exception {
        String token = registerAndGetToken("Alan Turing", "alan@example.com", "StrongPass#2026");

        // Created directly as INTERVIEW (non-SAVED)
        long appId = createApplication(
                token, "Razorpay", "Java Backend", "Bengaluru",
                JobApplicationStatus.INTERVIEW, LocalDate.of(2026, 12, 15), null
        );

        // Move INTERVIEW -> REJECTED
        mockMvc.perform(patch("/api/v1/jobs/{id}/status", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateJobStatusRequest(JobApplicationStatus.REJECTED, "Final round rejection")
                        )))
                .andExpect(status().isOk());

        MvcResult detail = mockMvc.perform(get("/api/v1/jobs/{id}", appId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timeline.length()").value(2))
                .andReturn();

        JsonNode timeline = objectMapper.readTree(detail.getResponse().getContentAsString())
                .path("data").path("timeline");

        // Latest event first (occurredAt DESC, id DESC)
        assertThat(timeline.get(0).path("eventType").asText()).isEqualTo("STATUS_CHANGED");
        assertThat(timeline.get(0).path("previousStatus").asText()).isEqualTo("INTERVIEW");
        assertThat(timeline.get(0).path("newStatus").asText()).isEqualTo("REJECTED");
        assertThat(timeline.get(0).path("details").asText()).isEqualTo("Final round rejection");

        // Original CREATED event with non-SAVED status is preserved unchanged
        assertThat(timeline.get(1).path("eventType").asText()).isEqualTo("CREATED");
        assertThat(timeline.get(1).path("previousStatus").isNull()).isTrue();
        assertThat(timeline.get(1).path("newStatus").asText()).isEqualTo("INTERVIEW");

        // Analytics MUST still recognize this rejected application as everSubmitted, everResponded, everInterview
        mockMvc.perform(get("/api/v1/jobs/analytics").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rejectedCount").value(1))
                .andExpect(jsonPath("$.data.interviewCount").value(0))
                .andExpect(jsonPath("$.data.everSubmittedCount").value(1))
                .andExpect(jsonPath("$.data.everRespondedCount").value(1))
                .andExpect(jsonPath("$.data.everInterviewCount").value(1))
                .andExpect(jsonPath("$.data.everOfferCount").value(0))
                .andExpect(jsonPath("$.data.responseRate").value(100.0))
                .andExpect(jsonPath("$.data.interviewRate").value(100.0))
                .andExpect(jsonPath("$.data.offerRate").value(0.0));
    }

    // ---------------------------------------------------------
    // 4. Interview Rounds & Unique Round Number Constraint
    // ---------------------------------------------------------

    @Test
    void roundsCrudTimelineAndDuplicateRoundProtectionWork() throws Exception {
        String token = registerAndGetToken("Linus", "linus@example.com", "Kernel#2026");
        long appId = createApplication(
                token, "Cloudflare", "Systems Engineer", "Remote",
                JobApplicationStatus.OA, LocalDate.of(2026, 12, 18), null
        );

        long round1Id = createRound(
                token, appId, 1, "OA Coding", RoundType.OA,
                Instant.parse("2026-12-20T09:00:00Z"), RoundOutcome.PASSED
        );

        // Duplicate round number on create returns 409 and does NOT write a timeline event
        mockMvc.perform(post("/api/v1/jobs/{id}/rounds", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoundRequest(
                                1, "Duplicate Round", RoundType.TECHNICAL, null, RoundOutcome.SCHEDULED, null
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));

        long round2Id = createRound(
                token, appId, 2, "Technical Round", RoundType.TECHNICAL,
                Instant.parse("2027-01-04T11:00:00Z"), RoundOutcome.SCHEDULED
        );

        // Duplicate round number on update returns 409
        mockMvc.perform(put("/api/v1/jobs/{id}/rounds/{roundId}", appId, round2Id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoundRequest(
                                1, "Collide With One", RoundType.TECHNICAL, null, RoundOutcome.PENDING, null
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));

        // Valid update succeeds & adds ROUND_UPDATED event
        mockMvc.perform(put("/api/v1/jobs/{id}/rounds/{roundId}", appId, round2Id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoundRequest(
                                2, "System Design + Coding", RoundType.SYSTEM_DESIGN,
                                Instant.parse("2027-01-05T11:00:00Z"), RoundOutcome.PASSED, "Great discussion"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roundType").value("SYSTEM_DESIGN"))
                .andExpect(jsonPath("$.data.outcome").value("PASSED"));

        // Delete round 1 succeeds & adds ROUND_DELETED event
        mockMvc.perform(delete("/api/v1/jobs/{id}/rounds/{roundId}", appId, round1Id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // Invalid round payload returns 400
        mockMvc.perform(post("/api/v1/jobs/{id}/rounds", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRoundRequest(
                                0, "", null, null, null, null
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Timeline contains: CREATED, ROUND_ADDED(1), ROUND_ADDED(2), ROUND_UPDATED(2), ROUND_DELETED(1)
        List<JobApplicationEvent> events = eventRepository
                .findAllByJobApplicationIdAndUserIdOrderByOccurredAtDescIdDesc(
                        appId, userRepository.findByEmail("linus@example.com").orElseThrow().getId()
                );
        assertThat(events).extracting(JobApplicationEvent::getEventType).containsExactly(
                JobEventType.ROUND_DELETED,
                JobEventType.ROUND_UPDATED,
                JobEventType.ROUND_ADDED,
                JobEventType.ROUND_ADDED,
                JobEventType.CREATED
        );
    }

    @Test
    void databaseUniqueConstraintPreventsDuplicateRoundNumbersAtRepositoryLevel() {
        User user = userRepository.save(new User("DB Test", "dbtest@example.com", "hashedPasswordValue"));
        JobApplication app = applicationRepository.save(new JobApplication(
                user, "Acme", "Engineer", null, null, "Pune",
                null, JobApplicationStatus.OA, LocalDate.of(2026, 12, 20), null
        ));

        roundRepository.saveAndFlush(new JobInterviewRound(
                user, app, 1, "Round One", RoundType.OA, null, RoundOutcome.SCHEDULED, null
        ));

        assertThatThrownBy(() -> roundRepository.saveAndFlush(new JobInterviewRound(
                user, app, 1, "Duplicate Round One", RoundType.TECHNICAL, null, RoundOutcome.SCHEDULED, null
        ))).isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------------------------------------------------------
    // 5. Analytics Formulas, Unique Counting & Deterministic Dates
    // ---------------------------------------------------------

    @Test
    void analyticsUsesExactFormulasUniqueApplicationsAndAsiaKolkataBoundaries() throws Exception {
        String token = registerAndGetToken("Margaret Hamilton", "margaret@example.com", "Apollo#1969");
        Long userId = userRepository.findByEmail("margaret@example.com").orElseThrow().getId();

        // Fixed reference: 2026-12-29 19:00 UTC == 2026-12-30 00:30 IST (today in IST is 2026-12-30)
        Instant fixedNow = Instant.parse("2026-12-29T19:00:00Z");

        // App 1: SAVED only (excluded from submitted count!) with deadline inside 14-day window
        createApplication(token, "SavedCo", "Intern", "Remote",
                JobApplicationStatus.SAVED, null, LocalDate.of(2027, 1, 5));

        // App 2: APPLIED only (submitted, no response), deadline past (excluded from upcoming deadlines)
        createApplication(token, "GhostCo", "SDE", "Pune",
                JobApplicationStatus.APPLIED, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 29));

        // App 3: APPLIED -> OA -> INTERVIEW -> OA -> INTERVIEW -> OFFER (multiple events, must count ONCE!)
        long app3 = createApplication(token, "OfferCo", "Backend", "Bengaluru",
                JobApplicationStatus.APPLIED, LocalDate.of(2026, 12, 5), LocalDate.of(2027, 1, 2));
        patchStatus(token, app3, JobApplicationStatus.OA);
        patchStatus(token, app3, JobApplicationStatus.INTERVIEW);
        patchStatus(token, app3, JobApplicationStatus.OA);
        patchStatus(token, app3, JobApplicationStatus.INTERVIEW);
        patchStatus(token, app3, JobApplicationStatus.OFFER);

        // App 4: APPLIED -> INTERVIEW -> REJECTED (preserves everResponded + everInterview despite REJECTED!)
        long app4 = createApplication(token, "RejectAfterIntCo", "Full Stack", "Delhi",
                JobApplicationStatus.APPLIED, LocalDate.of(2026, 12, 12), LocalDate.of(2027, 1, 4));
        patchStatus(token, app4, JobApplicationStatus.INTERVIEW);
        patchStatus(token, app4, JobApplicationStatus.REJECTED);

        // Rounds: one strictly before IST start-of-day (excluded), one at/after IST start-of-day (included)
        createRound(token, app3, 1, "Past Round", RoundType.TECHNICAL,
                Instant.parse("2026-12-29T18:29:59Z"), RoundOutcome.SCHEDULED);
        createRound(token, app3, 2, "Today IST Round", RoundType.MANAGERIAL,
                Instant.parse("2026-12-29T18:30:00Z"), RoundOutcome.SCHEDULED);

        JobAnalyticsResponse analytics = jobAnalyticsService.getAnalytics(userId, 90, IST, fixedNow);

        // Total = 4 (SavedCo + GhostCo + OfferCo + RejectAfterIntCo)
        assertThat(analytics.totalApplications()).isEqualTo(4);
        assertThat(analytics.activeApplications()).isEqualTo(1); // GhostCo only (APPLIED)
        assertThat(analytics.savedCount()).isEqualTo(1);
        assertThat(analytics.appliedCount()).isEqualTo(1);
        assertThat(analytics.offerCount()).isEqualTo(1);
        assertThat(analytics.rejectedCount()).isEqualTo(1);

        // Unique funnel counts (SavedCo excluded):
        // everSubmitted = 3 (GhostCo, OfferCo, RejectAfterIntCo)
        // everResponded = 2 (OfferCo, RejectAfterIntCo) -> 66.7%
        // everInterview = 2 (OfferCo, RejectAfterIntCo) -> 66.7%
        // everOffer     = 1 (OfferCo)                   -> 33.3%
        assertThat(analytics.everSubmittedCount()).isEqualTo(3);
        assertThat(analytics.everRespondedCount()).isEqualTo(2);
        assertThat(analytics.everInterviewCount()).isEqualTo(2);
        assertThat(analytics.everOfferCount()).isEqualTo(1);
        assertThat(analytics.responseRate()).isEqualTo(66.7);
        assertThat(analytics.interviewRate()).isEqualTo(66.7);
        assertThat(analytics.offerRate()).isEqualTo(33.3);

        // Upcoming deadlines exclude OFFER (OfferCo), REJECTED (RejectAfterIntCo), and past (GhostCo)
        assertThat(analytics.upcomingDeadlines())
                .extracting(JobAnalyticsResponse.UpcomingDeadlineItem::companyName)
                .containsExactly("SavedCo");

        // Upcoming scheduled rounds respect IST start-of-day (2026-12-29T18:30:00Z)
        assertThat(analytics.upcomingRounds())
                .extracting(JobAnalyticsResponse.UpcomingRoundItem::roundName)
                .containsExactly("Today IST Round");

        // Monthly trend: real periods only (2026-11: 1, 2026-12: 2)
        assertThat(analytics.applicationTrend()).extracting(JobAnalyticsResponse.TrendPoint::period)
                .containsExactly("2026-11", "2026-12");
        assertThat(analytics.applicationTrend()).extracting(JobAnalyticsResponse.TrendPoint::count)
                .containsExactly(1L, 2L);
    }

    // ---------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------

    private String registerAndGetToken(String fullName, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(fullName, email, password))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private long createApplication(
            String token,
            String company,
            String role,
            String location,
            JobApplicationStatus status,
            LocalDate appliedAt,
            LocalDate deadline
    ) throws Exception {
        CreateJobApplicationRequest req = new CreateJobApplicationRequest(
                company, role, null, null, location, deadline, status, appliedAt, null
        );
        MvcResult result = mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractDataId(result, "application");
    }

    private void patchStatus(String token, long appId, JobApplicationStatus status) throws Exception {
        mockMvc.perform(patch("/api/v1/jobs/{id}/status", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateJobStatusRequest(status, null))))
                .andExpect(status().isOk());
    }

    private long createRound(
            String token,
            long appId,
            int roundNumber,
            String name,
            RoundType type,
            Instant scheduledAt,
            RoundOutcome outcome
    ) throws Exception {
        CreateRoundRequest req = new CreateRoundRequest(roundNumber, name, type, scheduledAt, outcome, null);
        MvcResult result = mockMvc.perform(post("/api/v1/jobs/{id}/rounds", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private long extractDataId(MvcResult result, String nestedObject) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path(nestedObject).path("id").asLong();
    }
}
