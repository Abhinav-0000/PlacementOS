package com.placementos.dto.resume;

import com.placementos.entity.ResumeDocument;
import com.placementos.entity.ResumeParseStatus;

import java.time.Instant;

/**
 * Safe resume metadata projection.
 * Deliberately excludes extractedText, storageKey, and internal file paths.
 */
public record ResumeResponse(
        Long id,
        String title,
        String originalFilename,
        Long fileSizeBytes,
        ResumeParseStatus parseStatus,
        long analysisCount,
        Instant createdAt
) {
    public static ResumeResponse from(ResumeDocument resume) {
        return from(resume, 0L);
    }

    public static ResumeResponse from(ResumeDocument resume, long analysisCount) {
        return new ResumeResponse(
                resume.getId(),
                resume.getTitle(),
                resume.getOriginalFilename(),
                resume.getFileSizeBytes(),
                resume.getParseStatus(),
                analysisCount,
                resume.getCreatedAt()
        );
    }
}
