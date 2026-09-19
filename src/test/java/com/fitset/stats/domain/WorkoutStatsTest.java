package com.fitset.stats.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutStatsTest {

    private static final StatsPeriod PERIOD = new StatsPeriod(LocalDate.parse("2026-07-03"), LocalDate.parse("2026-07-09"));

    @Nested
    class 종목별_집계를_더해_기간_총량이_된다 {

        @Test
        void 세트_수_렙_수_볼륨이_모두_합쳐진다() {
            UUID benchId = UUID.randomUUID();
            UUID squatId = UUID.randomUUID();

            WorkoutStats stats = WorkoutStats.of(PERIOD, new WorkoutTotal(3, 5400),
                    List.of(new ExerciseVolume(benchId, 4, 40, new BigDecimal("2400.00")),
                            new ExerciseVolume(squatId, 5, 45, new BigDecimal("4500.00"))),
                    List.of(ExerciseFixture.benchPress(benchId, UUID.randomUUID(), List.of()),
                            ExerciseFixture.benchPress(squatId, UUID.randomUUID(), List.of())));

            assertThat(stats.workoutCount()).isEqualTo(3);
            assertThat(stats.totalActiveDuration()).isEqualTo(5400);
            assertThat(stats.totalSetCount()).isEqualTo(9);
            assertThat(stats.totalReps()).isEqualTo(85);
            assertThat(stats.totalVolume()).isEqualByComparingTo("6900.00");
        }

        @Test
        void 기록이_없으면_총량은_0_이고_분포는_비어_있다() {
            WorkoutStats stats =
                    WorkoutStats.of(PERIOD, new WorkoutTotal(0, 0), List.of(), List.of());

            assertThat(stats.workoutCount()).isZero();
            assertThat(stats.totalSetCount()).isZero();
            assertThat(stats.totalReps()).isZero();
            assertThat(stats.totalVolume()).isEqualByComparingTo("0");
            assertThat(stats.muscleDistribution()).isEmpty();
        }
    }

    @Nested
    class 분포에_나온_부위만_식별자로_돌려준다 {

        @Test
        void 분포_순서를_그대로_따른다() {
            UUID benchId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            Exercise bench = ExerciseFixture.benchPress(benchId, UUID.randomUUID(), List.of(
                    new ExerciseMuscle(UUID.randomUUID(), chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(UUID.randomUUID(), tricepsId, MuscleRole.SECONDARY)));

            WorkoutStats stats = WorkoutStats.of(PERIOD, new WorkoutTotal(1, 3600),
                    List.of(new ExerciseVolume(benchId, 4, 40, new BigDecimal("2400.00"))),
                    List.of(bench));

            assertThat(stats.muscleIds()).containsExactly(chestId, tricepsId);
        }
    }
}
