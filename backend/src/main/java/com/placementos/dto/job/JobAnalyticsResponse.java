package com.placementos.dto.job;

import com.placementos.entity.JobApplicationStatus;
import com.placementos.entity.RoundType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Job pipeline analytics computed from current application state AND historical
 * status transitions stored in job_application_events.
 *
 * Exact formulas (all return 0.0 when everSubmittedCount == 0, rounded to 1 decimal):
 * - everSubmittedCount: unique applications that have ever reached APPLIED, OA, INTERVIEW, OFFER, or REJECTED
 * - responseRate:   (unique applications that ever reached OA, INTERVIEW, or OFFER) / everSubmittedCount * 100
 * - interviewRate:  (unique applications that ever reached INTERVIEW) / everSubmittedCount * 100
 * - offerRate:      (unique applications that ever reached OFFER) / everSubmittedCount * 100
 */
public record JobAnalyticsResponse(
        String timezone,
        long totalApplications,
        long activeApplications,
        long savedCount,
        long appliedCount,
        long oaCount,
        long interviewCount,
        long offerCount,
        long rejectedCount,
        long everSubmittedCount,
        long everRespondedCount,
        long everInterviewCount,
        long everOfferCount,
        double responseRate,
        double interviewRate,
        double offerRate,
        List<StatusBucket> statusDistribution,
        List<UpcomingDeadlineItem> upcomingDeadlines,
        List<UpcomingRoundItem> upcomingRounds,
        List<TrendPoint> applicationTrend,
        List<String> availableLocations
) {
    public record StatusBucket(
            JobApplicationStatus status,
            long count
    ) {
    }

    public record UpcomingDeadlineItem(
            Long id,
            String companyName,
            String jobRole,
            JobApplicationStatus status,
            LocalDate applicationDeadline
    ) {
    }

    public record UpcomingRoundItem(
            Long roundId,
            Long jobApplicationId,
            String companyName,
            String jobRole,
            int roundNumber,
            String roundName,
            RoundType roundType,
            Instant scheduledAt
    ) {
    }

    public record TrendPoint(
            String period,
            long count
    ) {
    }
}
