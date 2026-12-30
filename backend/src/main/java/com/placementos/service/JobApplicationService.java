package com.placementos.service;

import com.placementos.config.RevisionProperties;
import com.placementos.dto.job.CreateJobApplicationRequest;
import com.placementos.dto.job.CreateRoundRequest;
import com.placementos.dto.job.JobApplicationDetailResponse;
import com.placementos.dto.job.JobApplicationResponse;
import com.placementos.dto.job.JobRoundResponse;
import com.placementos.dto.job.JobTimelineEventResponse;
import com.placementos.dto.job.UpdateJobApplicationRequest;
import com.placementos.dto.job.UpdateJobStatusRequest;
import com.placementos.dto.job.UpdateRoundRequest;
import com.placementos.entity.JobApplication;
import com.placementos.entity.JobApplicationEvent;
import com.placementos.entity.JobApplicationStatus;
import com.placementos.entity.JobEventType;
import com.placementos.entity.JobInterviewRound;
import com.placementos.entity.RoundOutcome;
import com.placementos.entity.User;
import com.placementos.exception.ApiException;
import com.placementos.exception.DuplicateResourceException;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.JobApplicationEventRepository;
import com.placementos.repository.JobApplicationRepository;
import com.placementos.repository.JobInterviewRoundRepository;
import com.placementos.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class JobApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final JobInterviewRoundRepository roundRepository;
    private final JobApplicationEventRepository eventRepository;
    private final UserRepository userRepository;
    private final ZoneId defaultZoneId;

    public JobApplicationService(
            JobApplicationRepository applicationRepository,
            JobInterviewRoundRepository roundRepository,
            JobApplicationEventRepository eventRepository,
            UserRepository userRepository,
            RevisionProperties revisionProperties
    ) {
        this.applicationRepository = applicationRepository;
        this.roundRepository = roundRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.defaultZoneId = revisionProperties.resolveDefaultZoneId();
    }

    @Transactional(readOnly = true)
    public List<JobApplicationResponse> listApplications(
            Long userId,
            String search,
            JobApplicationStatus status,
            String location,
            String sortBy,
            String sortDir
    ) {
        Sort sort = buildAllowlistedSort(sortBy, sortDir);

        Specification<JobApplication> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("location")), location.trim().toLowerCase(Locale.ROOT)));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("companyName")), pattern),
                        cb.like(cb.lower(root.get("jobRole")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        List<JobApplication> applications = applicationRepository.findAll(spec, sort);
        if (applications.isEmpty()) {
            return List.of();
        }

        // Batch-fetch round summaries for the user to avoid N+1 queries
        Map<Long, Integer> roundCounts = new HashMap<>();
        Map<Long, Instant> nextRoundMap = new HashMap<>();
        Instant now = Instant.now();

        for (JobInterviewRound round : roundRepository.findAllByUserId(userId)) {
            Long appId = round.getJobApplication().getId();
            roundCounts.merge(appId, 1, Integer::sum);

            if (round.getOutcome() == RoundOutcome.SCHEDULED
                    && round.getScheduledAt() != null
                    && !round.getScheduledAt().isBefore(now)) {
                nextRoundMap.merge(appId, round.getScheduledAt(),
                        (existing, candidate) -> candidate.isBefore(existing) ? candidate : existing);
            }
        }

        return applications.stream()
                .map(app -> JobApplicationResponse.from(
                        app,
                        roundCounts.getOrDefault(app.getId(), 0),
                        nextRoundMap.get(app.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public JobApplicationDetailResponse getApplicationDetail(Long userId, Long applicationId) {
        JobApplication application = findOwnedApplication(userId, applicationId);
        List<JobInterviewRound> rounds = roundRepository
                .findAllByJobApplicationIdAndUserIdOrderByRoundNumberAscScheduledAtAsc(applicationId, userId);
        List<JobApplicationEvent> events = eventRepository
                .findAllByJobApplicationIdAndUserIdOrderByOccurredAtDescIdDesc(applicationId, userId);

        Instant now = Instant.now();
        Instant nextRound = rounds.stream()
                .filter(r -> r.getOutcome() == RoundOutcome.SCHEDULED && r.getScheduledAt() != null && !r.getScheduledAt().isBefore(now))
                .map(JobInterviewRound::getScheduledAt)
                .min(Instant::compareTo)
                .orElse(null);

        return new JobApplicationDetailResponse(
                JobApplicationResponse.from(application, rounds.size(), nextRound),
                rounds.stream().map(JobRoundResponse::from).toList(),
                events.stream().map(JobTimelineEventResponse::from).toList()
        );
    }

    @Transactional
    public JobApplicationDetailResponse createApplication(Long userId, CreateJobApplicationRequest request) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        LocalDate resolvedAppliedAt = resolveAppliedAt(request.status(), request.appliedAt(), null);

        JobApplication application = new JobApplication(
                owner,
                request.companyName(),
                request.jobRole(),
                request.jobDescription(),
                request.jobUrl(),
                request.location(),
                request.applicationDeadline(),
                request.status(),
                resolvedAppliedAt,
                request.notes()
        );

        JobApplication saved = applicationRepository.save(application);
        Instant now = Instant.now();

        // Always record initial status on creation (including non-SAVED statuses) for accurate historical analytics
        String initialTitle = request.status() == JobApplicationStatus.SAVED
                ? "Application saved"
                : "Application created as " + request.status().name();

        recordEvent(
                owner,
                saved,
                JobEventType.CREATED,
                null,
                saved.getStatus(),
                initialTitle,
                saved.getCompanyName() + " — " + saved.getJobRole(),
                now
        );

        return getApplicationDetail(userId, saved.getId());
    }

    @Transactional
    public JobApplicationDetailResponse updateApplication(
            Long userId,
            Long applicationId,
            UpdateJobApplicationRequest request
    ) {
        JobApplication application = findOwnedApplication(userId, applicationId);
        JobApplicationStatus previousStatus = application.getStatus();
        boolean detailsChanged = hasDetailChanges(application, request);

        application.setCompanyName(request.companyName());
        application.setJobRole(request.jobRole());
        application.setJobDescription(request.jobDescription());
        application.setJobUrl(request.jobUrl());
        application.setLocation(request.location());
        application.setApplicationDeadline(request.applicationDeadline());
        application.setStatus(request.status());
        application.setAppliedAt(resolveAppliedAt(request.status(), request.appliedAt(), application.getAppliedAt()));
        application.setNotes(request.notes());

        JobApplication saved = applicationRepository.save(application);
        Instant now = Instant.now();

        if (previousStatus != saved.getStatus()) {
            recordEvent(
                    saved.getUser(),
                    saved,
                    JobEventType.STATUS_CHANGED,
                    previousStatus,
                    saved.getStatus(),
                    "Status changed: " + previousStatus.name() + " → " + saved.getStatus().name(),
                    null,
                    now
            );
        } else if (detailsChanged) {
            recordEvent(
                    saved.getUser(),
                    saved,
                    JobEventType.DETAILS_UPDATED,
                    null,
                    null,
                    "Application details updated",
                    null,
                    now
            );
        }

        return getApplicationDetail(userId, saved.getId());
    }

    @Transactional
    public JobApplicationDetailResponse updateStatus(
            Long userId,
            Long applicationId,
            UpdateJobStatusRequest request
    ) {
        JobApplication application = findOwnedApplication(userId, applicationId);
        JobApplicationStatus previousStatus = application.getStatus();

        if (previousStatus != request.status()) {
            application.setStatus(request.status());
            application.setAppliedAt(resolveAppliedAt(request.status(), null, application.getAppliedAt()));
            JobApplication saved = applicationRepository.save(application);

            recordEvent(
                    saved.getUser(),
                    saved,
                    JobEventType.STATUS_CHANGED,
                    previousStatus,
                    saved.getStatus(),
                    "Status changed: " + previousStatus.name() + " → " + saved.getStatus().name(),
                    request.note(),
                    Instant.now()
            );
        }

        return getApplicationDetail(userId, applicationId);
    }

    @Transactional
    public void deleteApplication(Long userId, Long applicationId) {
        JobApplication application = findOwnedApplication(userId, applicationId);
        // Explicitly remove child records before parent delete for consistent behavior across MySQL and H2
        eventRepository.deleteAllByJobApplicationIdAndUserId(applicationId, userId);
        roundRepository.deleteAllByJobApplicationIdAndUserId(applicationId, userId);
        applicationRepository.delete(application);
    }

    @Transactional
    public JobRoundResponse addRound(Long userId, Long applicationId, CreateRoundRequest request) {
        JobApplication application = findOwnedApplication(userId, applicationId);

        if (roundRepository.existsByJobApplicationIdAndRoundNumber(applicationId, request.roundNumber())) {
            throw new DuplicateResourceException(
                    "Round number " + request.roundNumber() + " already exists for this application"
            );
        }

        JobInterviewRound round = new JobInterviewRound(
                application.getUser(),
                application,
                request.roundNumber(),
                request.roundName(),
                request.roundType(),
                request.scheduledAt(),
                request.outcome(),
                request.notes()
        );

        JobInterviewRound saved = roundRepository.save(round);

        recordEvent(
                application.getUser(),
                application,
                JobEventType.ROUND_ADDED,
                null,
                null,
                "Round " + saved.getRoundNumber() + " added: " + saved.getRoundName(),
                saved.getRoundType().name() + " · " + saved.getOutcome().name(),
                Instant.now()
        );

        return JobRoundResponse.from(saved);
    }

    @Transactional
    public JobRoundResponse updateRound(
            Long userId,
            Long applicationId,
            Long roundId,
            UpdateRoundRequest request
    ) {
        JobApplication application = findOwnedApplication(userId, applicationId);
        JobInterviewRound round = roundRepository
                .findByIdAndJobApplicationIdAndUserId(roundId, applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview round not found"));

        if (roundRepository.existsByJobApplicationIdAndRoundNumberAndIdNot(applicationId, request.roundNumber(), roundId)) {
            throw new DuplicateResourceException(
                    "Round number " + request.roundNumber() + " already exists for this application"
            );
        }

        round.setRoundNumber(request.roundNumber());
        round.setRoundName(request.roundName());
        round.setRoundType(request.roundType());
        round.setScheduledAt(request.scheduledAt());
        round.setOutcome(request.outcome());
        round.setNotes(request.notes());

        JobInterviewRound saved = roundRepository.save(round);

        recordEvent(
                application.getUser(),
                application,
                JobEventType.ROUND_UPDATED,
                null,
                null,
                "Round " + saved.getRoundNumber() + " updated: " + saved.getRoundName(),
                saved.getRoundType().name() + " · " + saved.getOutcome().name(),
                Instant.now()
        );

        return JobRoundResponse.from(saved);
    }

    @Transactional
    public void deleteRound(Long userId, Long applicationId, Long roundId) {
        JobApplication application = findOwnedApplication(userId, applicationId);
        JobInterviewRound round = roundRepository
                .findByIdAndJobApplicationIdAndUserId(roundId, applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview round not found"));

        int number = round.getRoundNumber();
        String name = round.getRoundName();
        roundRepository.delete(round);

        recordEvent(
                application.getUser(),
                application,
                JobEventType.ROUND_DELETED,
                null,
                null,
                "Round " + number + " removed: " + name,
                null,
                Instant.now()
        );
    }

    private JobApplication findOwnedApplication(Long userId, Long applicationId) {
        // Returns 404 both when missing and when owned by another user to avoid leaking existence
        return applicationRepository.findByIdAndUserId(applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Job application not found"));
    }

    private void recordEvent(
            User owner,
            JobApplication application,
            JobEventType eventType,
            JobApplicationStatus previousStatus,
            JobApplicationStatus newStatus,
            String title,
            String details,
            Instant occurredAt
    ) {
        JobApplicationEvent event = new JobApplicationEvent(
                owner,
                application,
                eventType,
                previousStatus,
                newStatus,
                title,
                details,
                occurredAt
        );
        eventRepository.save(event);
    }

    private LocalDate resolveAppliedAt(
            JobApplicationStatus status,
            LocalDate requestedAppliedAt,
            LocalDate existingAppliedAt
    ) {
        if (requestedAppliedAt != null) {
            return requestedAppliedAt;
        }
        if (existingAppliedAt != null) {
            return existingAppliedAt;
        }
        if (status != JobApplicationStatus.SAVED) {
            return LocalDate.now(defaultZoneId);
        }
        return null;
    }

    private boolean hasDetailChanges(JobApplication existing, UpdateJobApplicationRequest request) {
        return !Objects.equals(existing.getCompanyName(), trimOrNull(request.companyName()))
                || !Objects.equals(existing.getJobRole(), trimOrNull(request.jobRole()))
                || !Objects.equals(existing.getJobDescription(), trimOrNull(request.jobDescription()))
                || !Objects.equals(existing.getJobUrl(), trimOrNull(request.jobUrl()))
                || !Objects.equals(existing.getLocation(), trimOrNull(request.location()))
                || !Objects.equals(existing.getApplicationDeadline(), request.applicationDeadline())
                || !Objects.equals(existing.getAppliedAt(), request.appliedAt())
                || !Objects.equals(existing.getNotes(), trimOrNull(request.notes()));
    }

    private String trimOrNull(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Sort buildAllowlistedSort(String sortBy, String sortDir) {
        String key = (sortBy == null || sortBy.isBlank()) ? "updatedAt" : sortBy.trim();
        String property = switch (key) {
            case "updatedAt" -> "updatedAt";
            case "createdAt" -> "createdAt";
            case "deadline", "applicationDeadline" -> "applicationDeadline";
            case "companyName" -> "companyName";
            case "appliedAt" -> "appliedAt";
            default -> throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "Invalid sortBy value. Allowed: updatedAt, createdAt, deadline, companyName, appliedAt"
            );
        };

        Sort.Direction direction;
        if (sortDir == null || sortDir.isBlank() || sortDir.equalsIgnoreCase("desc")) {
            direction = Sort.Direction.DESC;
        } else if (sortDir.equalsIgnoreCase("asc")) {
            direction = Sort.Direction.ASC;
        } else {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "Invalid sortDir value. Allowed: asc, desc"
            );
        }

        return Sort.by(direction, property);
    }
}
