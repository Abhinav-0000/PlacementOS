package com.placementos;

import com.placementos.config.StorageProperties;
import com.placementos.exception.ApiException;
import com.placementos.service.PdfTextExtractorService;
import com.placementos.service.ResumeStorageService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResumeHardeningUnitTest {

    private final PdfTextExtractorService extractor = new PdfTextExtractorService();

    @Test
    void rejectsPdfExceedingMaxPageLimit() throws IOException {
        byte[] pdf = createPagedPdf(PdfTextExtractorService.MAX_PAGES + 1, "Java Spring Boot MySQL Docker");

        assertThatThrownBy(() -> extractor.extractText(pdf))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("maximum allowed page count")
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo("PDF_TOO_MANY_PAGES");
    }

    @Test
    void rejectsPdfExceedingMaxExtractedTextLength() throws IOException {
        byte[] pdf = createDenseTextPdf(PdfTextExtractorService.MAX_EXTRACTED_TEXT_LENGTH + 5_000);

        assertThatThrownBy(() -> extractor.extractText(pdf))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("maximum allowed limit")
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo("PDF_TEXT_TOO_LARGE");
    }

    @Test
    void rejectsInvalidMimeTypesEvenWithPdfExtensionAndMagicBytes() throws IOException {
        StorageProperties props = new StorageProperties("./target/test-unit-storage", StorageProperties.DEFAULT_MAX_FILE_SIZE_BYTES);
        ResumeStorageService storage = new ResumeStorageService(props);
        byte[] validPdf = createPagedPdf(1, "Java Spring Boot MySQL Docker Git");

        MockMultipartFile htmlMime = new MockMultipartFile("file", "resume.pdf", "text/html", validPdf);
        assertThatThrownBy(() -> storage.readAndValidatePdf(htmlMime))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo("INVALID_FILE_TYPE");

        MockMultipartFile imageMime = new MockMultipartFile("file", "resume.pdf", "image/png", validPdf);
        assertThatThrownBy(() -> storage.readAndValidatePdf(imageMime))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo("INVALID_FILE_TYPE");

        MockMultipartFile validOctet = new MockMultipartFile("file", "resume.pdf", "application/octet-stream", validPdf);
        assertThat(storage.readAndValidatePdf(validOctet)).isNotEmpty();

        MockMultipartFile validPdfMime = new MockMultipartFile("file", "resume.pdf", "application/pdf; charset=binary", validPdf);
        assertThat(storage.readAndValidatePdf(validPdfMime)).isNotEmpty();
    }

    @Test
    void rejectsPublicFrontendStorageDirectories() {
        StorageProperties publicDir = new StorageProperties("/opt/app/frontend/public/resumes", 5_242_880L);
        assertThatThrownBy(publicDir::resolveResumeDir)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("publicly served directory");

        StorageProperties distDir = new StorageProperties("/opt/app/frontend/dist", 5_242_880L);
        assertThatThrownBy(distDir::resolveResumeDir)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("publicly served directory");

        StorageProperties staticDir = new StorageProperties("/opt/app/backend/src/main/resources/static/uploads", 5_242_880L);
        assertThatThrownBy(staticDir::resolveResumeDir)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("publicly served directory");
    }

    @Test
    void sanitizesBidiAndControlCharactersFromFilenames() {
        StorageProperties props = new StorageProperties("./target/test-unit-storage", StorageProperties.DEFAULT_MAX_FILE_SIZE_BYTES);
        ResumeStorageService storage = new ResumeStorageService(props);

        String sanitized = storage.sanitizeFilename("..\\folder/evil\u202E\u0007Resume.pdf");
        assertThat(sanitized).isEqualTo("evilResume.pdf");
    }

    @Test
    void appliesRestrictivePosixPermissionsWhenSupported(@TempDir Path tempDir) throws IOException {
        Path resumeDir = tempDir.resolve("resumes");
        StorageProperties props = new StorageProperties(resumeDir.toString(), StorageProperties.DEFAULT_MAX_FILE_SIZE_BYTES);
        ResumeStorageService storage = new ResumeStorageService(props);

        byte[] pdf = createPagedPdf(1, "Java Spring Boot MySQL Docker");
        String key = storage.savePdf(pdf);
        Path savedFile = resumeDir.resolve(key);

        assertThat(key).matches("^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.pdf$");
        assertThat(Files.exists(savedFile)).isTrue();

        if (savedFile.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Set<PosixFilePermission> dirPerms = Files.getPosixFilePermissions(resumeDir);
            Set<PosixFilePermission> filePerms = Files.getPosixFilePermissions(savedFile);
            assertThat(dirPerms).containsExactlyInAnyOrder(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE
            );
            assertThat(filePerms).containsExactlyInAnyOrder(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE
            );
        }

        // Strict UUID check ignores malformed 36-char key
        storage.deleteQuietly("------------------------------------.pdf");
        assertThat(Files.exists(savedFile)).isTrue();

        storage.deleteQuietly(key);
        assertThat(Files.exists(savedFile)).isFalse();
    }

    private byte[] createPagedPdf(int pages, String text) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int i = 0; i < pages; i++) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 11);
                    cs.newLineAtOffset(50, 720);
                    cs.showText(text + " page " + (i + 1));
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createDenseTextPdf(int targetChars) throws IOException {
        String chunk = "Java SpringBoot MySQL Docker Kubernetes React TypeScript AWS Redis Kafka ";
        int perLine = 1;
        int linesPerPage = 60;
        int maxPages = 18;
        int lineLen = chunk.length() * perLine;
        int totalLinesNeeded = (targetChars / lineLen) + 10;

        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            int writtenLines = 0;
            for (int p = 0; p < maxPages && writtenLines < totalLinesNeeded; p++) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 8);
                    cs.setLeading(10f);
                    cs.newLineAtOffset(20, 750);
                    for (int l = 0; l < linesPerPage && writtenLines < totalLinesNeeded; l++) {
                        cs.showText(chunk.repeat(2));
                        cs.newLine();
                        writtenLines += 2;
                    }
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
