package com.fitset.domain.training.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("주간 스트릭")
class WeeklyStreakTest {

    // KST 2026-07-03(금) 18:00. 이번 주 월요일은 6/29, 지난주 월요일은 6/22 다.
    private static final Instant NOW = Instant.parse("2026-07-03T09:00:00Z");

    private static int weeklyStreakOf(String... workoutStartedAts) {
        List<Instant> startedAts = List.of(workoutStartedAts).stream().map(Instant::parse).toList();
        return WeeklyStreak.of(startedAts, NOW).weeks();
    }

    @Nested
    @DisplayName("연속 주를 셀 때")
    class Weeks {

        @Test
        @DisplayName("이번 주부터 거슬러 운동한 주가 이어진 만큼 센다")
        void countsConsecutiveWeeksBackFromThisWeek() {
            int weeklyStreak = weeklyStreakOf(
                    "2026-07-01T09:00:00Z", "2026-06-24T09:00:00Z", "2026-06-17T09:00:00Z");

            assertThat(weeklyStreak).isEqualTo(3);
        }

        @Test
        @DisplayName("이번 주에 아직 운동이 없으면 지난주부터 센다")
        void countsFromLastWeekWhenNoneThisWeek() {
            int weeklyStreak = weeklyStreakOf("2026-06-24T09:00:00Z", "2026-06-17T09:00:00Z");

            assertThat(weeklyStreak).isEqualTo(2);
        }

        @Test
        @DisplayName("운동이 없는 주가 있으면 그 앞은 세지 않는다")
        void stopsAtGapWeek() {
            int weeklyStreak = weeklyStreakOf("2026-07-01T09:00:00Z", "2026-06-17T09:00:00Z");

            assertThat(weeklyStreak).isEqualTo(1);
        }

        @Test
        @DisplayName("이번 주와 지난주 모두 운동이 없으면 0 이다")
        void zeroWhenNoneThisAndLastWeek() {
            int weeklyStreak = weeklyStreakOf("2026-06-17T09:00:00Z");

            assertThat(weeklyStreak).isZero();
        }

        @Test
        @DisplayName("한 주에 여러 번 운동해도 한 주로 센다")
        void countsWeekOnceDespiteMultipleWorkouts() {
            int weeklyStreak = weeklyStreakOf(
                    "2026-06-29T09:00:00Z", "2026-07-01T09:00:00Z", "2026-07-03T08:00:00Z");

            assertThat(weeklyStreak).isEqualTo(1);
        }

        @Test
        @DisplayName("UTC 로 일요일이어도 KST 로 월요일이면 이번 주로 센다")
        void countsAsThisWeekWhenKstMonday() {
            int weeklyStreak = weeklyStreakOf("2026-06-28T15:30:00Z", "2026-06-24T09:00:00Z");

            assertThat(weeklyStreak).isEqualTo(2);
        }
    }
}
