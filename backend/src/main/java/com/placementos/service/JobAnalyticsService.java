package com.placementos.service;

import com.placementos.config.RevisionProperties;
import com.placementos.dto.job.JobAnalyticsResponse;
import com.placementos.entity.JobApplication;
import com.placementos.entity.JobApplicationEvent;
import com.placementos.entity.JobApplicationStatus;
import com.placementos.entity.JobInterviewRound;
import com.placementos.repository.JobApplicationEventRepository;
import com.placementos.repository.JobApplicationRepository;
import com.placementos.repository.JobInterviewRoundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

@Service
public class JobAnalyticsService {

    private static final int UPCOMING_DEADLINE_DAYS = 14;
    private static final Set<JobApplicationStatus> SUBMITTED_STATUSES = EnumSet.of(
            JobApplicationStatus.APPLIED,
            JobApplicationStatus.OA,
            JobApplicationStatus.INTERVIEW,
            JobApplicationStatus.OFFER,
            JobApplicationStatus.REJECTED
    );
    private static final Set<JobApplicationStatus> RESPONSE_STATUSES = EnumSet.of(
            JobApplicationStatus.OA,
            JobApplicationStatus.INTERVIEW,
            JobApplicationStatus.OFFER
    );

    private final JobApplicationRepository applicationRepository;
    private final JobApplicationEventRepository eventRepository;
    private final JobInterviewRoundRepository roundRepository;
    private final ZoneId defaultZoneId;

    public JobAnalyticsService(
            JobApplicationRepository applicationRepository,
            JobApplicationEventRepository eventRepository,
            JobInterviewRoundRepository roundRepository,
            RevisionProperties revisionProperties
    ) {
        this.applicationRepository = applicationRepository;
        this.eventRepository = eventRepository;
        this.roundRepository = roundRepository;
        this.defaultZoneId = revisionProperties.resolveDefaultZoneId();
    }

    @Transactional(readOnly = true)
    public JobAnalyticsResponse getAnalytics(Long userId, int rangeDays) {
        return getAnalytics(userId, rangeDays, defaultZoneId, Instant.now());
    }

    @Transactional(readOnly = true)
    public JobAnalyticsResponse getAnalytics(Long userId, int rangeDays, ZoneId zoneId, Instant now) {
        List<JobApplication> applications = applicationRepository.findAllByUserIdOrderByUpdatedAtDesc(userId);
        List<JobApplicationEvent> statusEvents = eventRepository.findAllByUserIdAndNewStatusIsNotNull(userId);

        Map<JobApplicationStatus, Long> currentCounts = new EnumMap<>(JobApplicationStatus.class);
        for (JobApplicationStatus status : JobApplicationStatus.values()) {
            currentCounts.put(status, 0L);
        }

        // Build per-application historical status sets so moves like INTERVIEW -> REJECTED never lose funnel history
        Map<Long, Set<JobApplicationStatus>> everReachedByApp = new HashMap<>();
        Set<String> locationSet = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        LocalDate today = now.atZone(zoneId).toLocalDate();
        LocalDate deadlineHorizon = today.plusDays(UPCOMING_DEADLINE_DAYS);
        LocalDate trendCutoff = today.minusDays(rangeDays);
        Map<YearMonth, Long> trendCounts = new TreeMap<>();

        for (JobApplication app : applications) {
            currentCounts.put(app.getStatus(), currentCounts.get(app.getStatus()) + 1);
            everReachedByApp
                    .computeIfAbsent(app.getId(), id -> EnumSet.noneOf(JobApplicationStatus.class))
                    .add(app.getStatus());

            if (app.getLocation() != null && !app.getLocation().isBlank()) {
                locationSet.add(app.getLocation());
            }

            if (SUBMITTED_STATUSES.contains(app.getStatus()) || app.getAppliedAt() != null) {
                LocalDate activityDate = app.getAppliedAt() != null
                        ? app.getAppliedAt()
                        : app.getCreatedAt().atZone(zoneId).toLocalDate();
                if (!activityDate.isBefore(trendCutoff)) {
                    trendCounts.merge(YearMonth.from(activityDate), 1L, Long::sum);
                }
            }
        }

        for (JobApplicationEvent event : statusEvents) {
            Long appId = event.getJobApplication().getId();
            Set<JobApplicationStatus> set = everReachedByApp
                    .computeIfAbsent(appId, id -> EnumSet.noneOf(JobApplicationStatus.class));
            if (event.getPreviousStatus() != null) {
                set.add(event.getPreviousStatus());
            }
            if (event.getNewStatus() != null) {
                set.add(event.getNewStatus());
            }
        }

        // Count UNIQUE applications reaching each funnel stage
        long everSubmittedCount = 0;
        long everRespondedCount = 0;
        long everInterviewCount = 0;
        long everOfferCount = 0;

        for (Set<JobApplicationStatus> statuses : everReachedByApp.values()) {
            if (intersects(statuses, SUBMITTED_STATUSES)) {
                everSubmittedCount++;
            }
            if (intersects(statuses, RESPONSE_STATUSES)) {
                everRespondedCount++;
            }
            if (statuses.contains(JobApplicationStatus.INTERVIEW)) {
                everInterviewCount++;
            }
            if (statuses.contains(JobApplicationStatus.OFFER)) {
                everOfferCount++;
            }
        }

        double responseRate = percentage(everRespondedCount, everSubmittedCount);
        double interviewRate = percentage(everInterviewCount, everSubmittedCount);
        double offerRate = percentage(everOfferCount, everSubmittedCount);

        long savedCount = currentCounts.get(JobApplicationStatus.SAVED);
        long appliedCount = currentCounts.get(JobApplicationStatus.APPLIED);
        long oaCount = currentCounts.get(JobApplicationStatus.OA);
        long interviewCount = currentCounts.get(JobApplicationStatus.INTERVIEW);
        long offerCount = currentCounts.get(JobApplicationStatus.OFFER);
        long rejectedCount = currentCounts.get(JobApplicationStatus.REJECTED);
        long activeApplications = appliedCount + oaCount + interviewCount;

        List<JobAnalyticsResponse.StatusBucket> statusDistribution = List.of(
                new JobAnalyticsResponse.StatusBucket(JobApplicationStatus.SAVED, savedCount),
                new JobAnalyticsResponse.StatusBucket(JobApplicationStatus.APPLIED, appliedCount),
                new JobAnalyticsResponse.StatusBucket(JobApplicationStatus.OA, oaCount),
                new JobAnalyticsResponse.StatusBucket(JobApplicationStatus.INTERVIEW, interviewCount),
                new JobAnalyticsResponse.StatusBucket(JobApplicationStatus.OFFER, offerCount),
                new JobAnalyticsResponse.StatusBucket(JobApplicationStatus.REJECTED, rejectedCount)
        );

        List<JobAnalyticsResponse.UpcomingDeadlineItem> upcomingDeadlines = applications.stream()
                .filter(app -> app.getStatus() != JobApplicationStatus.OFFER && app.getStatus() != JobApplicationStatus.REJECTED)
                .filter(app -> app.getApplicationDeadline() != null)
                .filter(app -> !app.getApplicationDeadline().isBefore(today) && !app.getApplicationDeadline().isAfter(deadlineHorizon))
                .sorted(Comparator.comparing(JobApplication::getApplicationDeadline))
                .map(app -> new JobAnalyticsResponse.UpcomingDeadlineItem(
                        app.getId(),
                        app.getCompanyName(),
                        app.getJobRole(),
                        app.getStatus(),
                        app.getApplicationDeadline()
                ))
                .toList();

        Instant todayStartUtc = today.atStartOfDay(zoneId).toInstant();
        List<JobInterviewRound> upcomingRoundEntities =
                roundRepository.findUpcomingScheduledByUserId(userId, todayStartUtc);

        List<JobAnalyticsResponse.UpcomingRoundItem> upcomingRounds = upcomingRoundEntities.stream()
                .map(r -> new JobAnalyticsResponse.UpcomingRoundItem(
                        r.getId(),
                        r.getJobApplication().getId(),
                        r.getJobApplication().getCompanyName(),
                        r.getJobApplication().getJobRole(),
                        r.getRoundNumber(),
                        r.getRoundName(),
                        r.getRoundType(),
                        r.getScheduledAt()
                ))
                .toList();

        List<JobAnalyticsResponse.TrendPoint> applicationTrend = trendCounts.entrySet().stream()
                .map(entry -> new JobAnalyticsResponse.TrendPoint(entry.getKey().toString(), entry.getValue()))
                .toList();

        return new JobAnalyticsResponse(
                zoneId.getId(),
                applications.size(),
                activeApplications,
                savedCount,
                appliedCount,
                oaCount,
                interviewCount,
                offerCount,
                rejectedCount,
                everSubmittedCount,
                everRespondedCount,
                everInterviewCount,
                everOfferCount,
                responseRate,
                interviewRate,
                offerRate,
                statusDistribution,
                upcomingDeadlines,
                upcomingRounds,
                applicationTrend,
                List.copyOf(locationSet)
        );
    }

    private boolean intersects(Set<JobApplicationStatus> a, Set<JobApplicationStatus> b) {
        for (JobApplicationStatus status : a) {
            if (b.contains(status)) {
                return true;
            }
        }
        return false;
    }

    private double percentage(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return Math.round((numerator * 1000.0) / denominator) / 10.0;
    }
}
