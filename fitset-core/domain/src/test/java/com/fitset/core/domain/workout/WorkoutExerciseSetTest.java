package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutExerciseSetTest {

    private static BigDecimal oneRepMaxOf(String weight, Integer reps) {
        Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600);

        return workout.addExercise(UUID.randomUUID())
                .addSet(weight == null ? null : new BigDecimal(weight), reps, null, 0)
                .getOneRepMax();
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
        void 들지_못한_세트는_0_이라_기록으로_잡히지_않는다() {
            assertThat(oneRepMaxOf("0", 10)).isZero();
        }

        @Test
        void 중량이나_횟수가_비면_환산하지_않는다() {
            assertThat(oneRepMaxOf(null, 10)).isNull();
            assertThat(oneRepMaxOf("80.00", null)).isNull();
        }
    }
}
