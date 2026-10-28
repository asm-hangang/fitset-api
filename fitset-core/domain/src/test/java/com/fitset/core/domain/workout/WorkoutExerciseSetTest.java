package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.exercise.ExerciseType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutExerciseSetTest {

    private static WorkoutExerciseSet set(ExerciseType exerciseType, String weight, Integer reps, Integer duration) {
        Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600);

        return workout.addExercise(UUID.randomUUID())
                .addSet(exerciseType, weight == null ? null : new BigDecimal(weight), reps, duration, 0);
    }

    private static BigDecimal oneRepMaxOf(String weight, Integer reps) {
        return set(ExerciseType.WEIGHT_AND_REPS, weight, reps, null).oneRepMax();
    }

    @Nested
    class 중량과_횟수를_한_번_들_수_있는_무게로_환산한다 {

        @Test
        void 여러_번_들었으면_Epley_공식으로_환산한다() {
            assertThat(oneRepMaxOf("80.00", 10)).isEqualByComparingTo("106.67");
        }

        @Test
        void 한_번_들었으면_그_중량_그대로다() {
            assertThat(oneRepMaxOf("100.00", 1)).isEqualByComparingTo("100.00");
        }

        @Test
        void 반복이_많으면_더_가벼운_중량이_더_높게_환산된다() {
            assertThat(oneRepMaxOf("80.00", 10)).isGreaterThan(oneRepMaxOf("100.00", 1));
        }

        @Test
        void 중량이나_횟수가_비면_환산하지_않는다() {
            assertThat(oneRepMaxOf(null, 10)).isNull();
            assertThat(oneRepMaxOf("80.00", null)).isNull();
        }
    }

    @Nested
    class 종목의_기록_방식대로_최고_기록을_비교할_값을_정한다 {

        @Test
        void 중량_종목은_1RM_으로_비교한다() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, "80.00", 10, 40).getRecordValue())
                    .isEqualByComparingTo("106.67");
        }

        @Test
        void 맨몸_종목은_횟수로_비교한다() {
            assertThat(set(ExerciseType.REPS_ONLY, "10.00", 12, 40).getRecordValue()).isEqualByComparingTo("12");
        }

        @Test
        void 시간_종목은_버틴_시간으로_비교한다() {
            assertThat(set(ExerciseType.DURATION, null, null, 90).getRecordValue()).isEqualByComparingTo("90");
        }

        @Test
        void 비교할_값이_0_이면_기록으로_잡히지_않는다() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, "0", 10, null).getRecordValue()).isNull();
            assertThat(set(ExerciseType.REPS_ONLY, null, 0, null).getRecordValue()).isNull();
            assertThat(set(ExerciseType.DURATION, null, null, 0).getRecordValue()).isNull();
        }

        @Test
        void 비교할_값이_비면_기록으로_잡히지_않는다() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, null, 10, 40).getRecordValue()).isNull();
            assertThat(set(ExerciseType.REPS_ONLY, "10.00", null, 40).getRecordValue()).isNull();
            assertThat(set(ExerciseType.DURATION, "20.00", 5, null).getRecordValue()).isNull();
        }
    }
}
