package com.placementos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@ConfigurationProperties(prefix = "placementos.storage")
public record StorageProperties(
        String resumeDir,
        long maxFileSizeBytes
) {
    public static final long DEFAULT_MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;

    private static final List<String> FORBIDDEN_PUBLIC_SEGMENTS = List.of(
            "/frontend/public",
            "/frontend/dist",
            "/frontend/build",
            "/src/main/resources/static",
            "/src/main/resources/public",
            "/resources/static",
            "/resources/public",
            "/webapp"
    );

    public Path resolveResumeDir() {
        String dir = (resumeDir == null || resumeDir.isBlank()) ? "./storage/resumes" : resumeDir.trim();
        Path normalized = Path.of(dir).toAbsolutePath().normalize();
        validateNotPublicDirectory(normalized);
        return normalized;
    }

    public long resolveMaxFileSizeBytes() {
        return maxFileSizeBytes > 0 ? maxFileSizeBytes : DEFAULT_MAX_FILE_SIZE_BYTES;
    }

    static void validateNotPublicDirectory(Path normalized) {
        String unixPath = normalized.toString().replace('\\', '/').toLowerCase(Locale.ROOT);
        for (String forbidden : FORBIDDEN_PUBLIC_SEGMENTS) {
            if (unixPath.equals(forbidden)
                    || unixPath.endsWith(forbidden)
                    || unixPath.contains(forbidden + "/")) {
                throw new IllegalStateException(
                        "Invalid resume storage directory configuration: storage must not reside inside a publicly served directory."
                );
            }
        }
    }
}
