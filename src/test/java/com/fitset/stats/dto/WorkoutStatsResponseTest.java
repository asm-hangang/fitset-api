package com.fitset.stats.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutStatsResponseTest {

    private static final StatsPeriod PERIOD =
            new StatsPeriod(LocalDate.parse("2026-07-03"), LocalDate.parse("2026-07-09"));

    @Nested
    class 종목별_집계를_더해_기간_총량이_된다 {

        @Test
        void 세트_수_렙_수_볼륨이_모두_합쳐진다() {
            WorkoutStatsResponse stats = WorkoutStatsResponse.of(PERIOD, new WorkoutTotal(3, 2, 5400),
                    List.of(new ExerciseVolume(UUID.randomUUID(), 4, 40, new BigDecimal("2400.00")),
                            new ExerciseVolume(UUID.randomUUID(), 5, 45, new BigDecimal("4500.00"))),
                    List.of(), List.of(), List.of(), List.of());

            assertThat(stats.workoutCount()).isEqualTo(3);
            assertThat(stats.workoutDays()).isEqualTo(2);
            assertThat(stats.totalActiveDuration()).isEqualTo(5400);
            assertThat(stats.totalSetCount()).isEqualTo(9);
            assertThat(stats.totalReps()).isEqualTo(85);
            assertThat(stats.totalVolume()).isEqualByComparingTo("6900.00");
        }

        @Test
        void 기록이_없으면_총량은_0_이고_분포는_비어_있다() {
            WorkoutStatsResponse stats = WorkoutStatsResponse.of(
                    PERIOD, new WorkoutTotal(0, 0, 0), List.of(), List.of(), List.of(), List.of(), List.of());

            assertThat(stats.workoutCount()).isZero();
            assertThat(stats.totalSetCount()).isZero();
            assertThat(stats.totalReps()).isZero();
            assertThat(stats.totalVolume()).isEqualByComparingTo("0.00");
            assertThat(stats.muscleDistribution()).isEmpty();
        }

        @Test
        void 기간은_요청한_날짜_그대로_돌려준다() {
            WorkoutStatsResponse stats = WorkoutStatsResponse.of(
                    PERIOD, new WorkoutTotal(0, 0, 0), List.of(), List.of(), List.of(), List.of(), List.of());

            assertThat(stats.period().from()).isEqualTo(LocalDate.parse("2026-07-03"));
            assertThat(stats.period().to()).isEqualTo(LocalDate.parse("2026-07-09"));
        }
    }

    @Nested
    class 소모_칼로리는_운동마다_그때_체중으로_계산해_더한다 {

        private static final UUID USER_ID = UUID.randomUUID();

        private Workout 한_시간_운동(String startedAt) {
            Instant start = Instant.parse(startedAt);
            return new Workout(USER_ID, UUID.randomUUID(), null, start, start.plusSeconds(3600), 3600);
        }

        private BodyWeightHistory 체중(String weight, String measuredAt) {
            return new BodyWeightHistory(USER_ID, new BigDecimal(weight), Instant.parse(measuredAt));
        }

        private WorkoutStatsResponse 통계(List<Workout> workouts, List<BodyWeightHistory> newestFirst) {
            return WorkoutStatsResponse.of(
                    PERIOD, new WorkoutTotal(0, 0, 0), List.of(), List.of(), List.of(), workouts, newestFirst);
        }

        @Test
        void 운동_시작_전_마지막_체중을_쓴다() {
            WorkoutStatsResponse stats = 통계(
                    List.of(한_시간_운동("2026-07-03T09:00:00Z"), 한_시간_운동("2026-07-08T09:00:00Z")),
                    List.of(체중("80", "2026-07-05T00:00:00Z"), 체중("70", "2026-07-01T00:00:00Z")));

            assertThat(stats.totalCalories()).isEqualTo(245 + 280);
        }

        @Test
        void 운동보다_앞선_체중이_없으면_가장_오래된_체중을_쓴다() {
            WorkoutStatsResponse stats = 통계(
                    List.of(한_시간_운동("2026-07-03T09:00:00Z")),
                    List.of(체중("80", "2026-07-06T00:00:00Z"), 체중("70", "2026-07-05T00:00:00Z")));

            assertThat(stats.totalCalories()).isEqualTo(245);
        }

        @Test
        void 체중_기록이_없으면_null() {
            WorkoutStatsResponse stats = 통계(List.of(한_시간_운동("2026-07-03T09:00:00Z")), List.of());

            assertThat(stats.totalCalories()).isNull();
        }

        @Test
        void 체중은_있고_운동이_없으면_0() {
            WorkoutStatsResponse stats = 통계(List.of(), List.of(체중("70", "2026-07-01T00:00:00Z")));

            assertThat(stats.totalCalories()).isZero();
        }
    }
}
