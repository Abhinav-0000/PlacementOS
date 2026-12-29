package com.placementos.service;

import com.placementos.config.RevisionProperties;
import com.placementos.dto.revision.RevisionDueResponse;
import com.placementos.dto.revision.RevisionHistoryResponse;
import com.placementos.dto.revision.RevisionItemResponse;
import com.placementos.dto.revision.RevisionStatsResponse;
import com.placementos.dto.revision.RevisionSubmissionResponse;
import com.placementos.dto.revision.SubmitRevisionRequest;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.DsaRevision;
import com.placementos.entity.ProblemStatus;
import com.placementos.entity.RecallResult;
import com.placementos.entity.User;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RevisionService {

    private final DsaProblemRepository problemRepository;
    private final DsaRevisionRepository revisionRepository;
    private final UserRepository userRepository;
    private final RevisionSchedulerService schedulerService;
    private final ZoneId defaultZoneId;

    public RevisionService(
            DsaProblemRepository problemRepository,
            DsaRevisionRepository revisionRepository,
            UserRepository userRepository,
            RevisionSchedulerService schedulerService,
            RevisionProperties revisionProperties
    ) {
        this.problemRepository = problemRepository;
        this.revisionRepository = revisionRepository;
        this.userRepository = userRepository;
        this.schedulerService = schedulerService;
        this.defaultZoneId = revisionProperties.resolveDefaultZoneId();
    }

    @Transactional(readOnly = true)
    public RevisionDueResponse getDueRevisions(Long userId) {
        return getDueRevisions(userId, defaultZoneId, Instant.now());
    }

    @Transactional(readOnly = true)
    public RevisionDueResponse getDueRevisions(Long userId, ZoneId zoneId, Instant now) {
        DayBounds bounds = computeDayBounds(zoneId, now);

        List<RevisionItemResponse> overdue = problemRepository
                .findAllByUserIdAndNextReviewAtIsNotNullAndNextReviewAtBeforeOrderByNextReviewAtAsc(
                        userId,
                        bounds.todayStart()
                )
                .stream()
                .map(p -> RevisionItemResponse.from(p, "OVERDUE"))
                .toList();

        List<RevisionItemResponse> dueToday = problemRepository
                .findAllByUserIdAndNextReviewAtGreaterThanEqualAndNextReviewAtBeforeOrderByNextReviewAtAsc(
                        userId,
                        bounds.todayStart(),
                        bounds.tomorrowStart()
                )
                .stream()
                .map(p -> RevisionItemResponse.from(p, "DUE_TODAY"))
                .toList();

        // Existing Phase 3 SOLVED problems with no revision history appear immediately
        List<RevisionItemResponse> awaitingFirstReview = problemRepository
                .findAllByUserIdAndStatusAndNextReviewAtIsNullOrderByUpdatedAtDesc(
                        userId,
                        ProblemStatus.SOLVED
                )
                .stream()
                .map(p -> RevisionItemResponse.from(p, "AWAITING_FIRST_REVIEW"))
                .toList();

        return new RevisionDueResponse(zoneId.getId(), overdue, dueToday, awaitingFirstReview);
    }

    @Transactional(readOnly = true)
    public List<RevisionItemResponse> getUpcomingRevisions(Long userId, int days) {
        return getUpcomingRevisions(userId, days, defaultZoneId, Instant.now());
    }

    @Transactional(readOnly = true)
    public List<RevisionItemResponse> getUpcomingRevisions(Long userId, int days, ZoneId zoneId, Instant now) {
        DayBounds bounds = computeDayBounds(zoneId, now);
        Instant rangeEnd = bounds.tomorrowStart().atZone(zoneId).plusDays(days).toInstant();

        return problemRepository
                .findAllByUserIdAndNextReviewAtGreaterThanEqualAndNextReviewAtBeforeOrderByNextReviewAtAsc(
                        userId,
                        bounds.tomorrowStart(),
                        rangeEnd
                )
                .stream()
                .map(p -> RevisionItemResponse.from(p, "UPCOMING"))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RevisionHistoryResponse> getHistory(Long userId, Long problemId) {
        List<DsaRevision> revisions;
        if (problemId != null) {
            // Confirm ownership so callers cannot probe foreign problem IDs
            problemRepository.findByIdAndUserId(problemId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
            revisions = revisionRepository.findAllByUserIdAndProblemIdWithProblemOrderByReviewedAtDesc(userId, problemId);
        } else {
            revisions = revisionRepository.findAllByUserIdWithProblemOrderByReviewedAtDesc(userId);
        }
        return revisions.stream().map(RevisionHistoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RevisionStatsResponse getStats(Long userId) {
        return getStats(userId, defaultZoneId, Instant.now());
    }

    @Transactional(readOnly = true)
    public RevisionStatsResponse getStats(Long userId, ZoneId zoneId, Instant now) {
        DayBounds bounds = computeDayBounds(zoneId, now);

        long overdueCount = problemRepository
                .findAllByUserIdAndNextReviewAtIsNotNullAndNextReviewAtBeforeOrderByNextReviewAtAsc(
                        userId,
                        bounds.todayStart()
                ).size();

        long dueTodayCount = problemRepository
                .findAllByUserIdAndNextReviewAtGreaterThanEqualAndNextReviewAtBeforeOrderByNextReviewAtAsc(
                        userId,
                        bounds.todayStart(),
                        bounds.tomorrowStart()
                ).size();

        long awaitingCount = problemRepository
                .findAllByUserIdAndStatusAndNextReviewAtIsNullOrderByUpdatedAtDesc(
                        userId,
                        ProblemStatus.SOLVED
                ).size();

        Instant upcomingEnd = bounds.tomorrowStart().atZone(zoneId).plusDays(180).toInstant();
        long upcomingCount = problemRepository
                .findAllByUserIdAndNextReviewAtGreaterThanEqualAndNextReviewAtBeforeOrderByNextReviewAtAsc(
                        userId,
                        bounds.tomorrowStart(),
                        upcomingEnd
                ).size();

        List<DsaRevision> history = revisionRepository.findAllByUserIdWithProblemOrderByReviewedAtDesc(userId);
        long completedTotal = history.size();
        long completedToday = 0;
        long independentCount = 0;
        long confidenceSum = 0;

        Map<RecallResult, Long> counts = new EnumMap<>(RecallResult.class);
        for (RecallResult result : RecallResult.values()) {
            counts.put(result, 0L);
        }

        for (DsaRevision r : history) {
            if (!r.getReviewedAt().isBefore(bounds.todayStart()) && r.getReviewedAt().isBefore(bounds.tomorrowStart())) {
                completedToday++;
            }
            if (r.isSolvedIndependently()) {
                independentCount++;
            }
            confidenceSum += r.getConfidence();
            counts.put(r.getRecallResult(), counts.get(r.getRecallResult()) + 1);
        }

        double independentRate = completedTotal == 0
                ? 0.0
                : Math.round((independentCount * 1000.0) / completedTotal) / 10.0;
        double averageConfidence = completedTotal == 0
                ? 0.0
                : Math.round((confidenceSum * 10.0) / completedTotal) / 10.0;

        Map<String, Long> recallDistribution = new LinkedHashMap<>();
        for (RecallResult result : RecallResult.values()) {
            recallDistribution.put(result.name(), counts.get(result));
        }

        return new RevisionStatsResponse(
                zoneId.getId(),
                overdueCount,
                dueTodayCount,
                awaitingCount,
                upcomingCount,
                completedTotal,
                completedToday,
                independentRate,
                averageConfidence,
                recallDistribution
        );
    }

    @Transactional
    public RevisionSubmissionResponse submitRevision(Long userId, Long problemId, SubmitRevisionRequest request) {
        return submitRevision(userId, problemId, request, Instant.now());
    }

    @Transactional
    public RevisionSubmissionResponse submitRevision(
            Long userId,
            Long problemId,
            SubmitRevisionRequest request,
            Instant reviewedAt
    ) {
        DsaProblem problem = problemRepository.findByIdAndUserId(problemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        int previousInterval = problem.getCurrentIntervalDays();
        int previousStreak = problem.getRevisionStreak();

        RevisionSchedulerService.ScheduleDecision decision = schedulerService.calculateNextReview(
                request.recallResult(),
                request.confidence(),
                request.solvedIndependently(),
                previousInterval,
                previousStreak,
                reviewedAt
        );

        DsaRevision revision = new DsaRevision(
                user,
                problem,
                request.recallResult(),
                request.confidence(),
                request.timeTakenMinutes(),
                request.solvedIndependently(),
                request.notes(),
                previousInterval,
                decision.nextIntervalDays(),
                decision.explanation(),
                reviewedAt,
                decision.nextReviewAt()
        );
        DsaRevision savedRevision = revisionRepository.save(revision);

        problem.setLastReviewedAt(reviewedAt);
        problem.setNextReviewAt(decision.nextReviewAt());
        problem.setCurrentIntervalDays(decision.nextIntervalDays());
        problem.setRevisionCount(problem.getRevisionCount() + 1);
        problem.setRevisionStreak(decision.newStreak());
        problemRepository.save(problem);

        return new RevisionSubmissionResponse(
                RevisionHistoryResponse.from(savedRevision),
                previousInterval,
                decision.nextIntervalDays(),
                decision.newStreak(),
                decision.nextReviewAt(),
                decision.explanation()
        );
    }

    private DayBounds computeDayBounds(ZoneId zoneId, Instant referenceNow) {
        LocalDate localToday = referenceNow.atZone(zoneId).toLocalDate();
        Instant todayStart = localToday.atStartOfDay(zoneId).toInstant();
        Instant tomorrowStart = localToday.plusDays(1).atStartOfDay(zoneId).toInstant();
        return new DayBounds(todayStart, tomorrowStart);
    }

    private record DayBounds(Instant todayStart, Instant tomorrowStart) {
    }
}
