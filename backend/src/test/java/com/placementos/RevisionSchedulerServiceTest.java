package com.placementos;

import com.placementos.entity.RecallResult;
import com.placementos.service.RevisionSchedulerService;
import com.placementos.service.RevisionSchedulerService.ScheduleDecision;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RevisionSchedulerServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-29T03:00:00Z");
    private final RevisionSchedulerService scheduler = new RevisionSchedulerService();

    @Test
    void initialIntervalsMatchSpecWithNeutralConfidenceAndIndependence() {
        assertThat(scheduler.calculateNextReview(RecallResult.FORGOT, 3, true, 0, 0, FIXED_NOW).nextIntervalDays())
                .isEqualTo(1);
        assertThat(scheduler.calculateNextReview(RecallResult.DIFFICULT, 3, true, 0, 0, FIXED_NOW).nextIntervalDays())
                .isEqualTo(2);
        assertThat(scheduler.calculateNextReview(RecallResult.GOOD, 3, true, 0, 0, FIXED_NOW).nextIntervalDays())
                .isEqualTo(4);
        assertThat(scheduler.calculateNextReview(RecallResult.EASY, 3, true, 0, 0, FIXED_NOW).nextIntervalDays())
                .isEqualTo(7);
    }

    @Test
    void repeatedSuccessfulRecallIncreasesIntervalAndStreak() {
        ScheduleDecision first = scheduler.calculateNextReview(RecallResult.GOOD, 4, true, 0, 0, FIXED_NOW);
        ScheduleDecision second = scheduler.calculateNextReview(
                RecallResult.GOOD, 4, true, first.nextIntervalDays(), first.newStreak(), FIXED_NOW
        );
        ScheduleDecision third = scheduler.calculateNextReview(
                RecallResult.EASY, 5, true, second.nextIntervalDays(), second.newStreak(), FIXED_NOW
        );

        assertThat(first.newStreak()).isEqualTo(1);
        assertThat(second.nextIntervalDays()).isGreaterThan(first.nextIntervalDays());
        assertThat(second.newStreak()).isEqualTo(2);
        assertThat(third.nextIntervalDays()).isGreaterThan(second.nextIntervalDays());
        assertThat(third.newStreak()).isEqualTo(3);
    }

    @Test
    void forgotAlwaysResetsIntervalToOneDayAndClearsStreak() {
        ScheduleDecision decision = scheduler.calculateNextReview(RecallResult.FORGOT, 5, true, 45, 6, FIXED_NOW);

        assertThat(decision.nextIntervalDays()).isEqualTo(1);
        assertThat(decision.newStreak()).isZero();
        assertThat(decision.nextReviewAt()).isEqualTo(FIXED_NOW.plus(Duration.ofDays(1)));
        assertThat(decision.explanation())
                .contains("FORGOT")
                .contains("5/5")
                .contains("solved independently")
                .contains("1 day");
    }

    @Test
    void difficultShortensPreviousIntervalAndResetsStreak() {
        ScheduleDecision decision = scheduler.calculateNextReview(RecallResult.DIFFICULT, 3, true, 16, 4, FIXED_NOW);

        assertThat(decision.nextIntervalDays()).isEqualTo(12);
        assertThat(decision.newStreak()).isZero();
        assertThat(decision.explanation()).contains("DIFFICULT").contains("12 days");
    }

    @Test
    void confidenceAndHintUsageInfluenceInterval() {
        ScheduleDecision independentHighConf =
                scheduler.calculateNextReview(RecallResult.GOOD, 5, true, 8, 2, FIXED_NOW);
        ScheduleDecision hintLowConf =
                scheduler.calculateNextReview(RecallResult.GOOD, 2, false, 8, 2, FIXED_NOW);

        assertThat(independentHighConf.nextIntervalDays()).isGreaterThan(hintLowConf.nextIntervalDays());
        assertThat(hintLowConf.explanation())
                .contains("GOOD")
                .contains("2/5")
                .contains("solved with hints");
    }

    @Test
    void intervalIsClampedAtMaximum180Days() {
        ScheduleDecision decision = scheduler.calculateNextReview(RecallResult.EASY, 5, true, 140, 10, FIXED_NOW);
        assertThat(decision.nextIntervalDays()).isEqualTo(RevisionSchedulerService.MAX_INTERVAL_DAYS);
    }

    @Test
    void rejectsInvalidArguments() {
        assertThatThrownBy(() -> scheduler.calculateNextReview(null, 3, true, 0, 0, FIXED_NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.calculateNextReview(RecallResult.GOOD, 0, true, 0, 0, FIXED_NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.calculateNextReview(RecallResult.GOOD, 6, true, 0, 0, FIXED_NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.calculateNextReview(RecallResult.GOOD, 3, true, 0, 0, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
