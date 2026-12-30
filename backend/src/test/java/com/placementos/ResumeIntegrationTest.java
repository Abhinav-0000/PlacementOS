package com.placementos;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.config.StorageProperties;
import com.placementos.dto.auth.RegisterRequest;
import com.placementos.dto.resume.AnalyzeResumeRequest;
import com.placementos.entity.ResumeDocument;
import com.placementos.repository.ResumeAnalysisRepository;
import com.placementos.repository.ResumeRepository;
import com.placementos.repository.UserRepository;
import com.placementos.service.ResumeService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResumeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoSpyBean
    private ResumeRepository resumeRepository;

    @Autowired
    private ResumeService resumeService;

    @Autowired
    private ResumeAnalysisRepository analysisRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StorageProperties storageProperties;

    @BeforeEach
    @AfterEach
    void cleanUp() throws IOException {
        reset(resumeRepository);
        analysisRepository.deleteAll();
        resumeRepository.deleteAll();
        userRepository.deleteAll();

        Path dir = storageProperties.resolveResumeDir();
        if (Files.exists(dir)) {
            try (Stream<Path> walk = Files.walk(dir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
            }
        }
    }

    @Test
    void resumeEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/resumes")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/resumes/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/resumes/analyses")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/resumes/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/resumes/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void uploadMultiPagePdfAnalyzeHistoryStatsAndDeleteCleanupWork() throws Exception {
        String token = registerAndGetToken("Ada Lovelace", "ada@example.com", "StrongPass#2026");

        byte[] pdfBytes = createMultiPagePdf(
                new String[]{
                        "Ada Lovelace",
                        "Education",
                        "B.Tech Computer Science 2026",
                        "Experience",
                        "Backend Intern at CloudCo - reduced latency by 35%"
                },
                new String[]{
                        "Projects",
                        "PlacementOS built with Java, Spring Boot, MySQL, ReactJS, Docker, Git"
                }
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../../traversal/Ada_Resume.pdf",
                "application/pdf",
                pdfBytes
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .param("title", "Backend Resume v1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Backend Resume v1"))
                .andExpect(jsonPath("$.data.originalFilename").value("Ada_Resume.pdf"))
                .andExpect(jsonPath("$.data.parseStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.data.extractedText").doesNotExist())
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andReturn();

        long resumeId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Confirm UUID filename stored safely inside configured root directory
        ResumeDocument stored = resumeRepository.findById(resumeId).orElseThrow();
        assertThat(stored.getStorageKey()).matches("^[a-f0-9\\-]{36}\\.pdf$");
        Path storedPath = storageProperties.resolveResumeDir().resolve(stored.getStorageKey());
        assertThat(Files.exists(storedPath)).isTrue();

        // List & metadata endpoints must never leak extractedText or storageKey
        MvcResult listResult = mockMvc.perform(get("/api/v1/resumes")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].extractedText").doesNotExist())
                .andExpect(jsonPath("$.data[0].storageKey").doesNotExist())
                .andReturn();
        assertThat(listResult.getResponse().getContentAsString()).doesNotContain("reduced latency by 35%");

        // Analyze against JD (tests multi-page extraction + alias ReactJS -> React)
        AnalyzeResumeRequest request = new AnalyzeResumeRequest(
                "Java Backend Developer",
                "Atlassian",
                "Required skills: Java, Spring Boot, MySQL, Docker, Kubernetes, and Kafka."
        );

        MvcResult analysisResult = mockMvc.perform(post("/api/v1/resumes/{id}/analyze", resumeId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.matchScore").value(66.7))
                .andExpect(jsonPath("$.data.matchedSkills.length()").value(4))
                .andExpect(jsonPath("$.data.missingSkills.length()").value(2))
                .andExpect(jsonPath("$.data.strengths.length()").isNotEmpty())
                .andExpect(jsonPath("$.data.recommendations.length()").isNotEmpty())
                .andExpect(jsonPath("$.data.projectHighlights.length()").isNotEmpty())
                .andExpect(jsonPath("$.data.scoreDisclaimer").isNotEmpty())
                .andReturn();

        long analysisId = objectMapper.readTree(analysisResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/resumes/analyses")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].matchScore").value(66.7));

        mockMvc.perform(get("/api/v1/resumes/analyses/{analysisId}", analysisId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jobTitle").value("Java Backend Developer"));

        mockMvc.perform(get("/api/v1/resumes/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalResumes").value(1))
                .andExpect(jsonPath("$.data.totalAnalyses").value(1))
                .andExpect(jsonPath("$.data.averageMatchScore").value(66.7))
                .andExpect(jsonPath("$.data.highestMatchScore").value(66.7))
                .andExpect(jsonPath("$.data.latestAnalysis.companyName").value("Atlassian"));

        // Delete removes DB records AND physical stored PDF file
        mockMvc.perform(delete("/api/v1/resumes/{id}", resumeId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertThat(resumeRepository.count()).isZero();
        assertThat(analysisRepository.count()).isZero();
        assertThat(Files.exists(storedPath)).isFalse();
    }

    @Test
    void rejectsInvalidSpoofedEncryptedEmptyAndOversizedFilesWithoutOrphans() throws Exception {
        String token = registerAndGetToken("Grace Hopper", "grace@example.com", "StrongPass#2026");

        MockMultipartFile txtFile = new MockMultipartFile("file", "resume.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/resumes/upload").file(txtFile).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE_TYPE"));

        MockMultipartFile fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/resumes/upload").file(fakePdf).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PDF"));

        MockMultipartFile corruptPdf = new MockMultipartFile("file", "corrupt.pdf", "application/pdf", "%PDF-1.7 broken".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/resumes/upload").file(corruptPdf).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_PDF"));

        MockMultipartFile encryptedFile = new MockMultipartFile("file", "secret.pdf", "application/pdf", createEncryptedPdf());
        mockMvc.perform(multipart("/api/v1/resumes/upload").file(encryptedFile).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("ENCRYPTED_PDF"));

        MockMultipartFile blankFile = new MockMultipartFile("file", "blank.pdf", "application/pdf", createEmptyPagePdf());
        mockMvc.perform(multipart("/api/v1/resumes/upload").file(blankFile).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("UNREADABLE_PDF"));

        byte[] tooBig = new byte[(5 * 1024 * 1024) + 128];
        System.arraycopy("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII), 0, tooBig, 0, 9);
        MockMultipartFile bigFile = new MockMultipartFile("file", "huge.pdf", "application/pdf", tooBig);
        mockMvc.perform(multipart("/api/v1/resumes/upload").file(bigFile).header("Authorization", "Bearer " + token))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.errorCode").value("FILE_TOO_LARGE"));

        assertThat(resumeRepository.count()).isZero();
        Path dir = storageProperties.resolveResumeDir();
        if (Files.exists(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                assertThat(files.count()).isZero();
            }
        }
    }

    @Test
    void enforcesStrictOwnershipOnResumesAndAnalyses() throws Exception {
        String aliceToken = registerAndGetToken("Alice", "alice@example.com", "AlicePass#2026");
        String bobToken = registerAndGetToken("Bob", "bob@example.com", "BobPass#2026");

        MockMultipartFile file = new MockMultipartFile(
                "file", "alice.pdf", "application/pdf",
                createMultiPagePdf(new String[]{"Alice Resume", "Skills: Java, Spring Boot, MySQL, Docker"})
        );

        MvcResult upload = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated())
                .andReturn();
        long aliceResumeId = objectMapper.readTree(upload.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        MvcResult analyze = mockMvc.perform(post("/api/v1/resumes/{id}/analyze", aliceResumeId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnalyzeResumeRequest(
                                "SDE", "Google", "Must know Java, Spring Boot, MySQL, Docker, Kubernetes."
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long aliceAnalysisId = objectMapper.readTree(analyze.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/resumes").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/resumes/{id}", aliceResumeId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/resumes/{id}", aliceResumeId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/resumes/{id}/analyze", aliceResumeId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnalyzeResumeRequest(
                                "SDE", "Other", "Needs Java, Spring Boot, SQL, Docker, Git."
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/resumes/analyses")
                        .param("resumeId", String.valueOf(aliceResumeId))
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/resumes/analyses/{analysisId}", aliceAnalysisId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/resumes/{id}", aliceResumeId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsMissingMultipartPartInvalidMimeAndOversizedPageCount() throws Exception {
        String token = registerAndGetToken("Linus Torvalds", "linus@example.com", "StrongPass#2026");

        // Missing multipart 'file' part returns 400 instead of 500
        mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .param("title", "No File")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("MISSING_FILE_PART"));

        // Invalid MIME type even with valid PDF content
        byte[] validPdf = createMultiPagePdf(new String[]{"Linus Resume", "Skills: Java, Spring Boot, MySQL, Linux, Git"});
        MockMultipartFile htmlMimePdf = new MockMultipartFile("file", "resume.pdf", "text/html", validPdf);
        mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(htmlMimePdf)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE_TYPE"));

        // More than 20 pages rejected cleanly
        String[][] twentyOnePages = new String[21][];
        for (int i = 0; i < 21; i++) {
            twentyOnePages[i] = new String[]{"Resume Page " + (i + 1) + " Java Spring Boot MySQL"};
        }
        MockMultipartFile tooManyPages = new MockMultipartFile("file", "long.pdf", "application/pdf", createMultiPagePdf(twentyOnePages));
        mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(tooManyPages)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("PDF_TOO_MANY_PAGES"));

        assertThat(resumeRepository.count()).isZero();
    }

    @Test
    void cleansUpUploadedPdfWhenDatabaseSaveRollsBack() throws Exception {
        String token = registerAndGetToken("Margaret Hamilton", "margaret@example.com", "StrongPass#2026");
        long userId = userRepository.findByEmail("margaret@example.com").orElseThrow().getId();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "margaret.pdf",
                "application/pdf",
                createMultiPagePdf(new String[]{"Margaret Hamilton", "Skills: Java, Spring Boot, MySQL, Docker"})
        );

        doThrow(new RuntimeException("Simulated DB persistence failure"))
                .when(resumeRepository).saveAndFlush(any(ResumeDocument.class));

        assertThatThrownBy(() -> resumeService.uploadResume(userId, file, "Should Rollback"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Simulated DB persistence failure");

        // No orphaned PDF file left behind and no DB row committed
        assertThat(resumeRepository.count()).isZero();
        Path dir = storageProperties.resolveResumeDir();
        if (Files.exists(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                assertThat(files.count()).isZero();
            }
        }
        assertThat(token).isNotBlank();
    }

    @Test
    void aggregateStatsAndGroupedResumeCountsMatchAcrossMultipleRecords() throws Exception {
        String token = registerAndGetToken("Ken Thompson", "ken@example.com", "StrongPass#2026");

        MockMultipartFile pdf1 = new MockMultipartFile(
                "file", "backend.pdf", "application/pdf",
                createMultiPagePdf(new String[]{"Ken Resume 1", "Skills: Java, Spring Boot, MySQL, Docker"})
        );
        MockMultipartFile pdf2 = new MockMultipartFile(
                "file", "fullstack.pdf", "application/pdf",
                createMultiPagePdf(new String[]{"Ken Resume 2", "Skills: Java, Spring Boot"})
        );

        long resume1Id = objectMapper.readTree(
                mockMvc.perform(multipart("/api/v1/resumes/upload").file(pdf1).param("title", "Backend v1")
                                .header("Authorization", "Bearer " + token))
                        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()
        ).path("data").path("id").asLong();

        long resume2Id = objectMapper.readTree(
                mockMvc.perform(multipart("/api/v1/resumes/upload").file(pdf2).param("title", "Minimal v1")
                                .header("Authorization", "Bearer " + token))
                        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()
        ).path("data").path("id").asLong();

        // Analysis 1 on resume 1: 4/4 = 100.0%
        mockMvc.perform(post("/api/v1/resumes/{id}/analyze", resume1Id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnalyzeResumeRequest(
                                "Backend Dev", "Alpha", "Need Java, Spring Boot, MySQL, and Docker."
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.matchScore").value(100.0));

        // Analysis 2 on resume 1: 2/4 = 50.0%
        mockMvc.perform(post("/api/v1/resumes/{id}/analyze", resume1Id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnalyzeResumeRequest(
                                "Platform Dev", "Beta", "Need Java, Spring Boot, Kubernetes, and Kafka."
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.matchScore").value(50.0));

        // Verify grouped analysis counts in listResumes
        mockMvc.perform(get("/api/v1/resumes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[?(@.id == " + resume1Id + ")].analysisCount").value(org.hamcrest.Matchers.contains(2)))
                .andExpect(jsonPath("$.data[?(@.id == " + resume2Id + ")].analysisCount").value(org.hamcrest.Matchers.contains(0)));

        // Verify SQL aggregate stats: avg(100, 50) = 75.0, max = 100.0, latest = Beta
        mockMvc.perform(get("/api/v1/resumes/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalResumes").value(2))
                .andExpect(jsonPath("$.data.totalAnalyses").value(2))
                .andExpect(jsonPath("$.data.averageMatchScore").value(75.0))
                .andExpect(jsonPath("$.data.highestMatchScore").value(100.0))
                .andExpect(jsonPath("$.data.latestAnalysis.companyName").value("Beta"));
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

    private byte[] createMultiPagePdf(String[]... pages) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String[] lines : pages) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 11);
                    cs.setLeading(16f);
                    cs.newLineAtOffset(50, 720);
                    for (String line : lines) {
                        cs.showText(line);
                        cs.newLine();
                    }
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createEmptyPagePdf() throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createEncryptedPdf() throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            StandardProtectionPolicy policy = new StandardProtectionPolicy(
                    "ownerSecret", "userSecret", new AccessPermission()
            );
            policy.setEncryptionKeyLength(128);
            doc.protect(policy);
            doc.save(out);
            return out.toByteArray();
        }
    }
}
