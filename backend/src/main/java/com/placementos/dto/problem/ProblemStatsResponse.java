package com.placementos.dto.problem;

import com.placementos.entity.Difficulty;
import com.placementos.entity.ProblemStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ProblemStatsResponse(
        long totalProblems,
        long totalSolved,
        long easySolved,
        long mediumSolved,
        long hardSolved,
        long attempted,
        long notStarted,
        List<DifficultyBucket> difficultyDistribution,
        List<TopicProgress> topicProgress,
        List<RecentActivityItem> recentActivity,
        List<String> availableTopics
) {
    public record DifficultyBucket(
            Difficulty difficulty,
            long total,
            long solved
    ) {
    }

    public record TopicProgress(
            String topic,
            long total,
            long solved,
            long attempted
    ) {
    }

    public record RecentActivityItem(
            Long id,
            String title,
            String topic,
            Difficulty difficulty,
            ProblemStatus status,
            LocalDate dateSolved,
            Instant updatedAt
    ) {
    }
}
