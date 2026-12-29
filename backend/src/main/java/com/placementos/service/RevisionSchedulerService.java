package com.placementos.service;

import com.placementos.entity.RecallResult;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic, explainable adaptive revision scheduler.
 * Pure business logic with no database or AI dependencies.
 */
@Service
public class RevisionSchedulerService {

    public static final int MIN_INTERVAL_DAYS = 1;
    public static final int MAX_INTERVAL_DAYS = 180;
    private static final int MAX_STREAK_BONUS_STEPS = 4;

    public ScheduleDecision calculateNextReview(
            RecallResult recallResult,
            int confidence,
            boolean solvedIndependently,
            int previousIntervalDays,
            int previousStreak,
            Instant reviewedAt
    ) {
        if (recallResult == null) {
            throw new IllegalArgumentException("Recall result must not be null");
        }
        if (confidence < 1 || confidence > 5) {
            throw new IllegalArgumentException("Confidence must be between 1 and 5");
        }
        if (reviewedAt == null) {
            throw new IllegalArgumentException("reviewedAt timestamp must not be null");
        }

        int safePrevInterval = Math.max(0, previousIntervalDays);
        int safePrevStreak = Math.max(0, previousStreak);

        boolean isFirstReview = safePrevInterval == 0;
        double interval = 0.0;
        int newStreak = 0;
        List<String> factors = new ArrayList<>();

        String independenceLabel = solvedIndependently ? "solved independently" : "solved with hints";

        if (recallResult == RecallResult.FORGOT) {
            int nextDays = MIN_INTERVAL_DAYS;
            Instant nextReviewAt = reviewedAt.plus(Duration.ofDays(nextDays));
            String explanation = String.format(
                    "FORGOT recall (confidence %d/5, %s): interval reset %s to 1 day so you reinforce it tomorrow (streak reset to 0).",
                    confidence,
                    independenceLabel,
                    isFirstReview ? "at initial schedule" : "from " + safePrevInterval + "d"
            );
            return new ScheduleDecision(nextDays, 0, nextReviewAt, explanation);
        }

        if (isFirstReview) {
            interval = switch (recallResult) {
                case DIFFICULT -> 2.0;
                case GOOD -> 4.0;
                case EASY -> 7.0;
                case FORGOT -> 1.0; // unreachable
            };
            newStreak = (recallResult == RecallResult.DIFFICULT) ? 0 : 1;
            factors.add("base " + (int) interval + "d");
        } else {
            switch (recallResult) {
                case DIFFICULT -> {
                    interval = Math.max(1.0, safePrevInterval * 0.75);
                    newStreak = 0;
                    factors.add("shortened ×0.75, streak reset");
                }
                case GOOD -> {
                    int streakSteps = Math.min(safePrevStreak, MAX_STREAK_BONUS_STEPS);
                    double multiplier = 1.5 + (streakSteps * 0.10);
                    interval = Math.max(safePrevInterval, 4.0) * multiplier;
                    newStreak = safePrevStreak + 1;
                    factors.add(String.format("×%.2f growth (streak %d → %d)", multiplier, safePrevStreak, newStreak));
                }
                case EASY -> {
                    int streakSteps = Math.min(safePrevStreak, MAX_STREAK_BONUS_STEPS);
                    double multiplier = 2.0 + (streakSteps * 0.15);
                    interval = Math.max(safePrevInterval, 7.0) * multiplier;
                    newStreak = safePrevStreak + 1;
                    factors.add(String.format("×%.2f growth (streak %d → %d)", multiplier, safePrevStreak, newStreak));
                }
                case FORGOT -> throw new IllegalStateException("FORGOT handled earlier");
            }
        }

        // Confidence adjustment
        double confidenceFactor = switch (confidence) {
            case 1, 2 -> 0.80;
            case 3 -> 1.00;
            case 4 -> 1.10;
            case 5 -> 1.20;
            default -> 1.00;
        };
        if (confidenceFactor != 1.00) {
            interval *= confidenceFactor;
            factors.add(String.format("confidence %d/5 ×%.2f", confidence, confidenceFactor));
        }

        // Hint / dependency penalty for GOOD and EASY outcomes
        if (!solvedIndependently && (recallResult == RecallResult.GOOD || recallResult == RecallResult.EASY)) {
            interval *= 0.75;
            factors.add("hints used ×0.75");
        }

        int finalDays = clamp((int) Math.round(interval), MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS);
        Instant nextReviewAt = reviewedAt.plus(Duration.ofDays(finalDays));

        String transition = isFirstReview
                ? String.format("first review → %d %s", finalDays, dayWord(finalDays))
                : String.format("%dd → %dd", safePrevInterval, finalDays);

        String explanation = String.format(
                "%s recall (confidence %d/5, %s): %s (%s). Next review in %d %s.",
                recallResult.name(),
                confidence,
                independenceLabel,
                transition,
                String.join(", ", factors),
                finalDays,
                dayWord(finalDays)
        );

        return new ScheduleDecision(finalDays, newStreak, nextReviewAt, explanation);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private String dayWord(int days) {
        return days == 1 ? "day" : "days";
    }

    public record ScheduleDecision(
            int nextIntervalDays,
            int newStreak,
            Instant nextReviewAt,
            String explanation
    ) {
    }
}
