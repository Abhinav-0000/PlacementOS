package com.placementos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.auth.RegisterRequest;
import com.placementos.dto.problem.CreateProblemRequest;
import com.placementos.dto.revision.RevisionDueResponse;
import com.placementos.dto.revision.SubmitRevisionRequest;
import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.ProblemStatus;
import com.placementos.entity.RecallResult;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.UserRepository;
import com.placementos.service.RevisionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RevisionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DsaProblemRepository problemRepository;

    @Autowired
    private DsaRevisionRepository revisionRepository;

    @Autowired
    private RevisionService revisionService;

    @BeforeEach
    void setUp() {
        revisionRepository.deleteAll();
        problemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void revisionEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/revisions/due")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/revisions/upcoming")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/revisions/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/revisions/history")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/revisions/1/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void existingSolvedProblemsAppearInAwaitingFirstReviewAndMoveToUpcomingAfterReview() throws Exception {
        String token = registerAndGetToken("Ada Lovelace", "ada@example.com", "StrongPass#2026");
        long solvedId = createProblem(token, "Two Sum", Difficulty.EASY, "Arrays", ProblemStatus.SOLVED);
        createProblem(token, "Unstarted Graph", Difficulty.HARD, "Graphs", ProblemStatus.NOT_STARTED);

        mockMvc.perform(get("/api/v1/revisions/due")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.data.overdue.length()").value(0))
                .andExpect(jsonPath("$.data.dueToday.length()").value(0))
                .andExpect(jsonPath("$.data.awaitingFirstReview.length()").value(1))
                .andExpect(jsonPath("$.data.awaitingFirstReview[0].title").value("Two Sum"));

        SubmitRevisionRequest review = new SubmitRevisionRequest(
                RecallResult.GOOD,
                4,
                12,
                true,
                "Recalled hash map complement trick immediately."
        );

        MvcResult reviewResult = mockMvc.perform(post("/api/v1/revisions/{id}/review", solvedId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(review)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.previousIntervalDays").value(0))
                .andExpect(jsonPath("$.data.newIntervalDays").value(4))
                .andExpect(jsonPath("$.data.newStreak").value(1))
                .andExpect(jsonPath("$.data.nextReviewAt").isNotEmpty())
                .andExpect(jsonPath("$.data.explanation").isNotEmpty())
                .andReturn();

        JsonNode body = objectMapper.readTree(reviewResult.getResponse().getContentAsString());
        assertThat(body.path("data").path("explanation").asText())
                .contains("GOOD")
                .contains("4/5")
                .contains("solved independently")
                .contains("4 days");

        // Now removed from awaitingFirstReview and listed under upcoming
        mockMvc.perform(get("/api/v1/revisions/due")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.awaitingFirstReview.length()").value(0));

        mockMvc.perform(get("/api/v1/revisions/upcoming")
                        .header("Authorization", "Bearer " + token)
                        .param("days", "14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("Two Sum"))
                .andExpect(jsonPath("$.data[0].bucket").value("UPCOMING"));

        mockMvc.perform(get("/api/v1/revisions/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].notes").value("Recalled hash map complement trick immediately."));

        mockMvc.perform(get("/api/v1/revisions/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.data.completedTotal").value(1))
                .andExpect(jsonPath("$.data.completedToday").value(1))
                .andExpect(jsonPath("$.data.upcomingCount").value(1))
                .andExpect(jsonPath("$.data.independentRate").value(100.0))
                .andExpect(jsonPath("$.data.averageConfidence").value(4.0))
                .andExpect(jsonPath("$.data.recallDistribution.GOOD").value(1));
    }

    @Test
    void dueAndOverdueBucketingUsesAsiaKolkataDayBoundary() throws Exception {
        String token = registerAndGetToken("Grace Hopper", "grace@example.com", "StrongPass#2026");
        long overdueId = createProblem(token, "Overdue Problem", Difficulty.MEDIUM, "Trees", ProblemStatus.SOLVED);
        long dueTodayId = createProblem(token, "Due Today Problem", Difficulty.EASY, "Stack", ProblemStatus.SOLVED);
        long upcomingId = createProblem(token, "Upcoming Problem", Difficulty.HARD, "Graphs", ProblemStatus.SOLVED);

        // Reference time: 2026-12-29 19:00 UTC == 2026-12-30 00:30 IST (Asia/Kolkata)
        // IST start of day is 2026-12-29 18:30:00Z
        Instant referenceNow = Instant.parse("2026-12-29T19:00:00Z");
        ZoneId ist = ZoneId.of("Asia/Kolkata");

        DsaProblem overdue = problemRepository.findById(overdueId).orElseThrow();
        overdue.setNextReviewAt(Instant.parse("2026-12-29T18:29:59Z")); // 23:59:59 IST prev day
        problemRepository.save(overdue);

        DsaProblem dueToday = problemRepository.findById(dueTodayId).orElseThrow();
        dueToday.setNextReviewAt(Instant.parse("2026-12-29T18:30:00Z")); // 00:00:00 IST today
        problemRepository.save(dueToday);

        DsaProblem upcoming = problemRepository.findById(upcomingId).orElseThrow();
        upcoming.setNextReviewAt(Instant.parse("2026-12-30T18:30:00Z")); // 00:00:00 IST tomorrow
        problemRepository.save(upcoming);

        Long userId = overdue.getUser().getId();
        RevisionDueResponse response = revisionService.getDueRevisions(userId, ist, referenceNow);

        assertThat(response.timezone()).isEqualTo("Asia/Kolkata");
        assertThat(response.overdue()).extracting("title").containsExactly("Overdue Problem");
        assertThat(response.dueToday()).extracting("title").containsExactly("Due Today Problem");
        assertThat(response.awaitingFirstReview()).isEmpty();
    }

    @Test
    void multipleReviewsPreserveFullHistoryAndRespectOwnership() throws Exception {
        String aliceToken = registerAndGetToken("Alice", "alice@example.com", "AlicePass#2026");
        String bobToken = registerAndGetToken("Bob", "bob@example.com", "BobPass#2026");
        long aliceProblemId = createProblem(aliceToken, "LRU Cache", Difficulty.MEDIUM, "Design", ProblemStatus.SOLVED);

        mockMvc.perform(post("/api/v1/revisions/{id}/review", aliceProblemId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SubmitRevisionRequest(RecallResult.GOOD, 4, 20, true, "First pass")
                        )))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/revisions/{id}/review", aliceProblemId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SubmitRevisionRequest(RecallResult.FORGOT, 2, 35, false, "Forgot doubly-linked helper")
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.newIntervalDays").value(1))
                .andExpect(jsonPath("$.data.newStreak").value(0));

        // Alice sees 2 distinct historical records
        mockMvc.perform(get("/api/v1/revisions/history")
                        .header("Authorization", "Bearer " + aliceToken)
                        .param("problemId", String.valueOf(aliceProblemId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // Bob cannot review or read Alice's problem/history
        mockMvc.perform(post("/api/v1/revisions/{id}/review", aliceProblemId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SubmitRevisionRequest(RecallResult.EASY, 5, 5, true, "Hijack")
                        )))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/revisions/history")
                        .header("Authorization", "Bearer " + bobToken)
                        .param("problemId", String.valueOf(aliceProblemId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/revisions/history")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void deletingProblemWithRevisionsCascadesCleanly() throws Exception {
        String token = registerAndGetToken("Alan Turing", "alan@example.com", "StrongPass#2026");
        long problemId = createProblem(token, "Merge Intervals", Difficulty.MEDIUM, "Intervals", ProblemStatus.SOLVED);

        mockMvc.perform(post("/api/v1/revisions/{id}/review", problemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SubmitRevisionRequest(RecallResult.EASY, 5, 10, true, "Clean sort + merge")
                        )))
                .andExpect(status().isCreated());

        assertThat(revisionRepository.count()).isEqualTo(1);

        mockMvc.perform(delete("/api/v1/problems/{id}", problemId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertThat(problemRepository.findById(problemId)).isEmpty();
        assertThat(revisionRepository.count()).isZero();
    }

    @Test
    void invalidRevisionPayloadAndDaysParamReturn400() throws Exception {
        String token = registerAndGetToken("Linus Torvalds", "linus@example.com", "Kernel#2026");
        long problemId = createProblem(token, "Binary Search", Difficulty.EASY, "Binary Search", ProblemStatus.SOLVED);

        SubmitRevisionRequest invalid = new SubmitRevisionRequest(null, 9, 0, null, null);
        mockMvc.perform(post("/api/v1/revisions/{id}/review", problemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.length()").isNotEmpty());

        mockMvc.perform(get("/api/v1/revisions/upcoming")
                        .header("Authorization", "Bearer " + token)
                        .param("days", "999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    private String registerAndGetToken(String fullName, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(fullName, email, password))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private long createProblem(String token, String title, Difficulty difficulty, String topic, ProblemStatus status)
            throws Exception {
        CreateProblemRequest req = new CreateProblemRequest(
                title, null, difficulty, topic, status, null,
                status == ProblemStatus.SOLVED ? LocalDate.of(2026, 12, 20) : null
        );
        MvcResult result = mockMvc.perform(post("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
