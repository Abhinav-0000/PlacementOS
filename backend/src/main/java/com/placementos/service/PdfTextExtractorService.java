package com.placementos.service;

import com.placementos.exception.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.Writer;

/**
 * Extracts and normalizes text from multi-page text-based PDFs using Apache PDFBox 3.0.8.
 *
 * Resource safeguards:
 * - Enforces a maximum page count (20 pages).
 * - Uses PDFBox's temp-file stream cache so internal decoded streams stay off heap memory.
 * - Streams extraction through a bounded Writer to reject text exceeding 100,000 normalized characters
 *   without buffering unbounded text in memory.
 *
 * Note: These controls substantially reduce memory exhaustion risk but do not constitute complete
 * OS-sandboxed PDF-bomb protection (e.g., CPU time spent decoding a malformed compressed stream or
 * concurrent upload volume still rely on reverse-proxy limits and future worker isolation in production).
 */
@Service
public class PdfTextExtractorService {

    public static final int MAX_PAGES = 20;
    public static final int MAX_EXTRACTED_TEXT_LENGTH = 100_000;
    private static final int MAX_RAW_CHARS_WRITTEN = 250_000;
    private static final int MIN_MEANINGFUL_TEXT_LENGTH = 15;

    private static final Logger log = LoggerFactory.getLogger(PdfTextExtractorService.class);

    public String extractText(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(
                pdfBytes,
                "",
                null,
                null,
                IOUtils.createTempFileOnlyStreamCache()
        )) {
            if (document.isEncrypted()) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "ENCRYPTED_PDF",
                        "Encrypted or password-protected PDFs are not supported. Please upload an unlocked PDF."
                );
            }

            int pageCount = document.getNumberOfPages();
            if (pageCount == 0) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_PDF",
                        "The uploaded PDF contains no pages."
                );
            }
            if (pageCount > MAX_PAGES) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "PDF_TOO_MANY_PAGES",
                        "Uploaded PDF exceeds the maximum allowed page count of " + MAX_PAGES + " pages."
                );
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setStartPage(1);
            stripper.setEndPage(pageCount);

            BoundedNormalizingWriter writer = new BoundedNormalizingWriter(MAX_EXTRACTED_TEXT_LENGTH, MAX_RAW_CHARS_WRITTEN);
            stripper.writeText(document, writer);
            String normalized = writer.finish();

            if (normalized.length() < MIN_MEANINGFUL_TEXT_LENGTH) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "UNREADABLE_PDF",
                        "No meaningful text could be extracted from this PDF. Please upload a text-based PDF (OCR is not supported)."
                );
            }

            return normalized;
        } catch (ApiException ex) {
            throw ex;
        } catch (TextLimitExceededException ex) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "PDF_TEXT_TOO_LARGE",
                    "Extracted PDF text exceeds the maximum allowed limit of " + MAX_EXTRACTED_TEXT_LENGTH + " characters."
            );
        } catch (InvalidPasswordException ex) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "ENCRYPTED_PDF",
                    "Encrypted or password-protected PDFs are not supported. Please upload an unlocked PDF."
            );
        } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
            log.debug("Rejected malformed or unreadable PDF: {}", ex.getMessage());
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PDF",
                    "The uploaded file is corrupted or unreadable as a PDF document."
            );
        }
    }

    /**
     * Normalizes whitespace while streaming so neither huge text nor huge whitespace padding
     * is ever buffered unboundedly in JVM memory.
     */
    static final class BoundedNormalizingWriter extends Writer {
        private final int maxNormalizedLength;
        private final int maxRawLength;
        private final StringBuilder out = new StringBuilder();
        private long rawCharsSeen = 0;
        private boolean pendingSpace = false;
        private boolean lastWasNewline = false;
        private int blankStreak = 0;
        private boolean started = false;

        BoundedNormalizingWriter(int maxNormalizedLength, int maxRawLength) {
            this.maxNormalizedLength = maxNormalizedLength;
            this.maxRawLength = maxRawLength;
        }

        @Override
        public void write(char[] cbuf, int off, int len) throws IOException {
            for (int i = off; i < off + len; i++) {
                rawCharsSeen++;
                if (rawCharsSeen > maxRawLength) {
                    throw new TextLimitExceededException();
                }

                char ch = cbuf[i];
                if (ch == '\r') {
                    continue;
                }
                if (ch == '\n') {
                    pendingSpace = false;
                    if (!started) {
                        continue;
                    }
                    if (lastWasNewline) {
                        blankStreak++;
                        if (blankStreak == 1) {
                            appendChar('\n');
                        }
                    } else {
                        appendChar('\n');
                        lastWasNewline = true;
                        blankStreak = 0;
                    }
                } else if (ch == ' ' || ch == '\t' || ch == '\f') {
                    if (started && !lastWasNewline) {
                        pendingSpace = true;
                    }
                } else {
                    if (pendingSpace) {
                        appendChar(' ');
                        pendingSpace = false;
                    }
                    appendChar(ch);
                    started = true;
                    lastWasNewline = false;
                    blankStreak = 0;
                }
            }
        }

        private void appendChar(char ch) throws IOException {
            if (out.length() >= maxNormalizedLength) {
                throw new TextLimitExceededException();
            }
            out.append(ch);
        }

        String finish() {
            int end = out.length();
            while (end > 0) {
                char c = out.charAt(end - 1);
                if (c == ' ' || c == '\n') {
                    end--;
                } else {
                    break;
                }
            }
            return out.substring(0, end);
        }

        @Override
        public void flush() {
            // no-op
        }

        @Override
        public void close() {
            // no-op
        }
    }

    private static final class TextLimitExceededException extends IOException {
    }
}
