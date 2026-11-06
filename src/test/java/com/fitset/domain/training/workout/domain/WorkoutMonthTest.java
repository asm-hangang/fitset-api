package com.fitset.domain.training.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.YearMonth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 월")
class WorkoutMonthTest {

    @Nested
    @DisplayName("월을 만들 때")
    class Of {

        @Test
        @DisplayName("시작은 그달 1일 0시 KST 다")
        void startsAtFirstDayKstMidnight() {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.of(2026, 7));

            assertThat(month.startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        @DisplayName("끝은 다음 달 1일 0시 KST 다")
        void endsAtNextMonthFirstDayKstMidnight() {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.of(2026, 7));

            assertThat(month.endExclusive()).isEqualTo(Instant.parse("2026-07-31T15:00:00Z"));
        }

        @Test
        @DisplayName("십이월의 끝은 다음 해 1월 1일이다")
        void decemberEndsAtNextYearJanuaryFirst() {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.of(2026, 12));

            assertThat(month.endExclusive()).isEqualTo(Instant.parse("2026-12-31T15:00:00Z"));
        }
    }
}
