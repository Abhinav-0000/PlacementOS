package com.placementos.service;

import com.placementos.config.StorageProperties;
import com.placementos.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Handles secure local PDF storage outside publicly served frontend/static directories.
 * Uses defense-in-depth validation (extension, MIME type when provided, size cap, %PDF- magic bytes),
 * UUID filenames, normalized root-containment checks, and restrictive POSIX permissions where supported.
 */
@Service
public class ResumeStorageService {

    private static final Logger log = LoggerFactory.getLogger(ResumeStorageService.class);
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final Pattern SAFE_STORAGE_KEY =
            Pattern.compile("^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.pdf$");
    private static final Pattern UNSAFE_FILENAME_CHARS =
            Pattern.compile("[\\p{Cntrl}\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "application/x-pdf",
            "application/octet-stream"
    );

    private static final Set<PosixFilePermission> DIR_PERMISSIONS =
            PosixFilePermissions.fromString("rwx------");
    private static final Set<PosixFilePermission> FILE_PERMISSIONS =
            PosixFilePermissions.fromString("rw-------");

    private final Path storageRoot;
    private final long maxFileSizeBytes;
    private final boolean posixSupported;

    public ResumeStorageService(StorageProperties properties) {
        this.storageRoot = properties.resolveResumeDir();
        this.maxFileSizeBytes = properties.resolveMaxFileSizeBytes();
        this.posixSupported = FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
    }

    public byte[] readAndValidatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Please select a PDF resume file to upload.");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new ApiException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "FILE_TOO_LARGE",
                    "Uploaded file exceeds the maximum allowed size of " + formatMaxSize() + "."
            );
        }

        String sanitizedName = sanitizeFilename(file.getOriginalFilename());
        if (!sanitizedName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILE_TYPE", "Only PDF resume files (.pdf) are supported.");
        }

        // Defense-in-depth MIME validation — never relied upon alone; magic bytes and PDFBox always run too.
        validateMimeType(file.getContentType());

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNREADABLE_FILE", "Could not read the uploaded file.");
        }

        if (bytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded file is empty.");
        }
        if (bytes.length > maxFileSizeBytes) {
            throw new ApiException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "FILE_TOO_LARGE",
                    "Uploaded file exceeds the maximum allowed size of " + formatMaxSize() + "."
            );
        }
        if (!hasPdfMagicBytes(bytes)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PDF",
                    "Uploaded file content is not a valid PDF document."
            );
        }

        return bytes;
    }

    public String savePdf(byte[] bytes) {
        String storageKey = UUID.randomUUID() + ".pdf";
        Path target = resolveSafePath(storageKey);

        try {
            Files.createDirectories(storageRoot);
            applyPermissionsQuietly(storageRoot, DIR_PERMISSIONS);

            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            applyPermissionsQuietly(target, FILE_PERMISSIONS);
        } catch (IOException ex) {
            log.error("Failed to persist PDF resume file [storageKey={}]", storageKey, ex);
            throw new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "STORAGE_ERROR",
                    "Failed to store resume file securely."
            );
        }

        return storageKey;
    }

    public void deleteQuietly(String storageKey) {
        if (storageKey == null || !SAFE_STORAGE_KEY.matcher(storageKey).matches()) {
            log.warn("Rejected unsafe storage key during file cleanup");
            return;
        }
        try {
            Path target = resolveSafePath(storageKey);
            if (Files.exists(storageRoot) && Files.exists(target)) {
                Path realRoot = storageRoot.toRealPath();
                Path realTarget = target.toRealPath();
                if (!realTarget.startsWith(realRoot)) {
                    log.warn("Rejected symlink escape target during file cleanup [storageKey={}]", storageKey);
                    return;
                }
            }
            Files.deleteIfExists(target);
        } catch (IOException | RuntimeException ex) {
            log.warn("Could not delete stored resume file [storageKey={}]: {}", storageKey, ex.getMessage());
        }
    }

    public String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "resume.pdf";
        }
        String stripped = originalFilename.replace('\\', '/');
        int lastSlash = stripped.lastIndexOf('/');
        String base = lastSlash >= 0 ? stripped.substring(lastSlash + 1) : stripped;
        base = UNSAFE_FILENAME_CHARS.matcher(base).replaceAll("").trim();
        if (base.isEmpty()) {
            return "resume.pdf";
        }
        return base.length() > 255 ? base.substring(base.length() - 255) : base;
    }

    Path resolveSafePath(String storageKey) {
        Path resolved = storageRoot.resolve(storageKey).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STORAGE_PATH", "Invalid storage path.");
        }
        return resolved;
    }

    private void validateMimeType(String rawContentType) {
        if (rawContentType == null || rawContentType.isBlank()) {
            return;
        }
        String normalized = rawContentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_MIME_TYPES.contains(normalized)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_FILE_TYPE",
                    "Unsupported file content type. Please upload a valid PDF document (application/pdf)."
            );
        }
    }

    private void applyPermissionsQuietly(Path path, Set<PosixFilePermission> permissions) {
        if (!posixSupported) {
            return;
        }
        try {
            Files.setPosixFilePermissions(path, permissions);
        } catch (UnsupportedOperationException | IOException ex) {
            log.debug("Could not apply restrictive POSIX permissions on [{}]: {}", path.getFileName(), ex.getMessage());
        }
    }

    private String formatMaxSize() {
        double mb = maxFileSizeBytes / (1024.0 * 1024.0);
        if (mb == Math.rint(mb)) {
            return ((long) mb) + " MB";
        }
        return String.format(Locale.ROOT, "%.1f MB", mb);
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        if (bytes.length < PDF_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC.length; i++) {
            if (bytes[i] != PDF_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }
}
