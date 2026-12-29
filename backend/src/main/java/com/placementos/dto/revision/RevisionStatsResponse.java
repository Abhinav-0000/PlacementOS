package com.placementos.dto.revision;

import java.util.Map;

public record RevisionStatsResponse(
        String timezone,
        long overdueCount,
        long dueTodayCount,
        long awaitingFirstReviewCount,
        long upcomingCount,
        long completedTotal,
        long completedToday,
        double independentRate,
        double averageConfidence,
        Map<String, Long> recallDistribution
) {
}
