package com.fitset.admin.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("종목별 운동 통계")
class ExerciseStatsTest {

    private final UUID bench = UUID.randomUUID();
    private final UUID squat = UUID.randomUUID();
    private final UUID dip = UUID.randomUUID();
    private final UUID chest = UUID.randomUUID();
    private final UUID triceps = UUID.randomUUID();
    private final UUID legs = UUID.randomUUID();

    private final ExerciseStats stats = new ExerciseStats(List.of(
            new ExerciseStat(squat, 3, 2, 12),
            new ExerciseStat(bench, 5, 3, 20),
            new ExerciseStat(dip, 3, 1, 15)));

    @Nested
    @DisplayName("인기 종목을 고를 때")
    class Top {

        @Test
        @DisplayName("수행 기록이 많은 순으로, 같으면 세트가 많은 순으로 고른다")
        void ordersByWorkoutCountThenSetCount() {
            assertThat(stats.top(2)).extracting(ExerciseStat::exerciseId).containsExactly(bench, dip);
        }
    }

    @Nested
    @DisplayName("합계를 낼 때")
    class Totals {

        @Test
        @DisplayName("세트 수와 종목 수행 수를 모두 더한다")
        void sumsSetsAndPerformances() {
            assertThat(stats.setCount()).isEqualTo(47);
            assertThat(stats.performedCount()).isEqualTo(11);
        }
    }

    @Nested
    @DisplayName("주동근별 세트를 셀 때")
    class SetCountByPrimaryMuscle {

        @Test
        @DisplayName("협력근은 빼고 주동근마다 그 종목의 세트를 더한다")
        void sumsSetsOfPrimaryMusclesOnly() {
            // given
            ExerciseMuscles muscles = new ExerciseMuscles(List.of(
                    new ExerciseMuscle(bench, chest, MuscleRole.PRIMARY),
                    new ExerciseMuscle(bench, triceps, MuscleRole.SECONDARY),
                    new ExerciseMuscle(dip, chest, MuscleRole.PRIMARY),
                    new ExerciseMuscle(dip, triceps, MuscleRole.PRIMARY),
                    new ExerciseMuscle(squat, legs, MuscleRole.PRIMARY)));

            // when & then
            assertThat(stats.setCountByPrimaryMuscle(muscles))
                    .containsOnly(
                            entry(chest, 35L),
                            entry(triceps, 15L),
                            entry(legs, 12L));
        }
    }
}
