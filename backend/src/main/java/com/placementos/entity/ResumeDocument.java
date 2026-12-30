package com.placementos.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(
        name = "resume_documents",
        indexes = {
                @Index(name = "idx_resume_user_id", columnList = "user_id"),
                @Index(name = "idx_resume_user_created", columnList = "user_id, created_at")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class ResumeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "title", length = 150)
    private String title;

    @Column(name = "storage_key", nullable = false, unique = true, length = 100)
    private String storageKey;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Lob
    @Column(name = "extracted_text", columnDefinition = "LONGTEXT")
    private String extractedText;

    @Enumerated(EnumType.STRING)
    @Column(name = "parse_status", nullable = false, length = 20)
    private ResumeParseStatus parseStatus = ResumeParseStatus.PENDING;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ResumeDocument() {
        // Required by JPA
    }

    public ResumeDocument(
            User user,
            String originalFilename,
            String storageKey,
            Long fileSizeBytes
    ) {
        this.user = user;
        this.originalFilename = originalFilename;
        this.storageKey = storageKey;
        this.fileSizeBytes = fileSizeBytes;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public Long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public ResumeParseStatus getParseStatus() {
        return parseStatus;
    }

    public void setParseStatus(ResumeParseStatus parseStatus) {
        this.parseStatus = parseStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}