package com.placementos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.dto.auth.RegisterRequest;
import com.placementos.dto.problem.CreateProblemRequest;
import com.placementos.dto.problem.UpdateProblemRequest;
import com.placementos.entity.Difficulty;
import com.placementos.entity.ProblemStatus;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DsaProblemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DsaRevisionRepository revisionRepository;

    @Autowired
    private DsaProblemRepository problemRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        revisionRepository.deleteAll();
        problemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void problemsEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/problems"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/problems/stats"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void createRetrieveUpdateAndDeleteProblemLifecycle() throws Exception {
        String token = registerAndGetToken("Ada Lovelace", "ada@example.com", "StrongPass#2026");

        CreateProblemRequest create = new CreateProblemRequest(
                "Two Sum",
                "https://leetcode.com/problems/two-sum/",
                Difficulty.EASY,
                "Arrays",
                ProblemStatus.SOLVED,
                "Use hash map for O(n) lookup.",
                null
        );

        MvcResult createdResult = mockMvc.perform(post("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Two Sum"))
                .andExpect(jsonPath("$.data.difficulty").value("EASY"))
                .andExpect(jsonPath("$.data.status").value("SOLVED"))
                .andExpect(jsonPath("$.data.dateSolved").isNotEmpty())
                .andReturn();

        long id = extractId(createdResult);

        mockMvc.perform(get("/api/v1/problems/{id}", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topic").value("Arrays"))
                .andExpect(jsonPath("$.data.notes").value("Use hash map for O(n) lookup."));

        UpdateProblemRequest update = new UpdateProblemRequest(
                "Two Sum (Optimized)",
                "https://leetcode.com/problems/two-sum/",
                Difficulty.MEDIUM,
                "Hash Table",
                ProblemStatus.ATTEMPTED,
                "Re-attempting without notes.",
                null
        );

        mockMvc.perform(put("/api/v1/problems/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Two Sum (Optimized)"))
                .andExpect(jsonPath("$.data.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.data.status").value("ATTEMPTED"))
                .andExpect(jsonPath("$.data.dateSolved").doesNotExist());

        mockMvc.perform(delete("/api/v1/problems/{id}", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/problems/{id}", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void filteringSearchAndStatsWorkAccurately() throws Exception {
        String token = registerAndGetToken("Grace Hopper", "grace@example.com", "StrongPass#2026");

        createProblem(token, "Valid Parentheses", Difficulty.EASY, "Stack", ProblemStatus.SOLVED, LocalDate.of(2026, 12, 20));
        createProblem(token, "LRU Cache", Difficulty.MEDIUM, "Design", ProblemStatus.SOLVED, LocalDate.of(2026, 12, 22));
        createProblem(token, "Merge K Sorted Lists", Difficulty.HARD, "Linked List", ProblemStatus.SOLVED, LocalDate.of(2026, 12, 24));
        createProblem(token, "Min Stack", Difficulty.MEDIUM, "Stack", ProblemStatus.ATTEMPTED, null);
        createProblem(token, "Course Schedule", Difficulty.MEDIUM, "Graphs", ProblemStatus.NOT_STARTED, null);

        mockMvc.perform(get("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .param("difficulty", "MEDIUM")
                        .param("status", "ATTEMPTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("Min Stack"));

        mockMvc.perform(get("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .param("topic", "stack"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .param("search", "cache"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("LRU Cache"));

        mockMvc.perform(get("/api/v1/problems/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalProblems").value(5))
                .andExpect(jsonPath("$.data.totalSolved").value(3))
                .andExpect(jsonPath("$.data.easySolved").value(1))
                .andExpect(jsonPath("$.data.mediumSolved").value(1))
                .andExpect(jsonPath("$.data.hardSolved").value(1))
                .andExpect(jsonPath("$.data.attempted").value(1))
                .andExpect(jsonPath("$.data.notStarted").value(1))
                .andExpect(jsonPath("$.data.topicProgress.length()").value(4))
                .andExpect(jsonPath("$.data.recentActivity.length()").value(5))
                .andExpect(jsonPath("$.data.availableTopics.length()").value(4));
    }

    @Test
    void usersCannotAccessModifyOrDeleteAnotherUsersProblems() throws Exception {
        String aliceToken = registerAndGetToken("Alice", "alice@example.com", "AlicePass#2026");
        String bobToken = registerAndGetToken("Bob", "bob@example.com", "BobPass#2026");

        long aliceProblemId = createProblem(
                aliceToken,
                "Alice Secret DP Problem",
                Difficulty.HARD,
                "Dynamic Programming",
                ProblemStatus.SOLVED,
                LocalDate.of(2026, 12, 25)
        );

        // Bob's list & stats must not include Alice's problem
        mockMvc.perform(get("/api/v1/problems")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/problems/stats")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalProblems").value(0));

        // Direct read/update/delete by Bob must return 404
        mockMvc.perform(get("/api/v1/problems/{id}", aliceProblemId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));

        UpdateProblemRequest hijack = new UpdateProblemRequest(
                "Hijacked",
                null,
                Difficulty.EASY,
                "Arrays",
                ProblemStatus.NOT_STARTED,
                null,
                null
        );

        mockMvc.perform(put("/api/v1/problems/{id}", aliceProblemId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hijack)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/problems/{id}", aliceProblemId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Alice's problem remains untouched
        mockMvc.perform(get("/api/v1/problems/{id}", aliceProblemId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Alice Secret DP Problem"));
    }

    @Test
    void validationRejectsBadFieldsAndUnsafeUrls() throws Exception {
        String token = registerAndGetToken("Alan Turing", "alan@example.com", "StrongPass#2026");

        CreateProblemRequest invalid = new CreateProblemRequest(
                "",
                "javascript:alert(1)",
                null,
                "",
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.length()").isNotEmpty());

        mockMvc.perform(get("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .param("difficulty", "IMPOSSIBLE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));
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

    private long createProblem(
            String token,
            String title,
            Difficulty difficulty,
            String topic,
            ProblemStatus status,
            LocalDate dateSolved
    ) throws Exception {
        CreateProblemRequest request = new CreateProblemRequest(title, null, difficulty, topic, status, null, dateSolved);
        MvcResult result = mockMvc.perform(post("/api/v1/problems")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long extractId(MvcResult result) throws Exception {
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("id").asLong();
    }
}
