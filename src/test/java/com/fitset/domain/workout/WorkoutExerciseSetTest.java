package com.fitset.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.exercise.ExerciseType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 세트")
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
    @DisplayName("1RM 으로 환산할 때")
    class OneRepMax {

        @Test
        @DisplayName("여러 번 들었으면 Epley 공식으로 환산한다")
        void usesEpleyFormulaForMultipleReps() {
            assertThat(oneRepMaxOf("80.00", 10)).isEqualByComparingTo("106.67");
        }

        @Test
        @DisplayName("한 번 들었으면 그 중량 그대로다")
        void keepsWeightForSingleRep() {
            assertThat(oneRepMaxOf("100.00", 1)).isEqualByComparingTo("100.00");
        }

        @Test
        @DisplayName("반복이 많으면 더 가벼운 중량이 더 높게 환산된다")
        void lighterWeightWithMoreRepsRanksHigher() {
            assertThat(oneRepMaxOf("80.00", 10)).isGreaterThan(oneRepMaxOf("100.00", 1));
        }

        @Test
        @DisplayName("중량이나 횟수가 비면 환산하지 않는다")
        void nullWhenWeightOrRepsMissing() {
            assertThat(oneRepMaxOf(null, 10)).isNull();
            assertThat(oneRepMaxOf("80.00", null)).isNull();
        }
    }

    @Nested
    @DisplayName("최고 기록 비교값을 정할 때")
    class RecordValue {

        @Test
        @DisplayName("중량 종목은 1RM 으로 비교한다")
        void comparesByOneRepMaxForWeight() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, "80.00", 10, 40).getRecordValue())
                    .isEqualByComparingTo("106.67");
        }

        @Test
        @DisplayName("맨몸 종목은 횟수로 비교한다")
        void comparesByRepsForBodyweight() {
            assertThat(set(ExerciseType.REPS_ONLY, "10.00", 12, 40).getRecordValue()).isEqualByComparingTo("12");
        }

        @Test
        @DisplayName("시간 종목은 버틴 시간으로 비교한다")
        void comparesByDurationForTime() {
            assertThat(set(ExerciseType.DURATION, null, null, 90).getRecordValue()).isEqualByComparingTo("90");
        }

        @Test
        @DisplayName("비교할 값이 0 이면 기록으로 잡히지 않는다")
        void noRecordWhenValueZero() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, "0", 10, null).getRecordValue()).isNull();
            assertThat(set(ExerciseType.REPS_ONLY, null, 0, null).getRecordValue()).isNull();
            assertThat(set(ExerciseType.DURATION, null, null, 0).getRecordValue()).isNull();
        }

        @Test
        @DisplayName("비교할 값이 비면 기록으로 잡히지 않는다")
        void noRecordWhenValueMissing() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, null, 10, 40).getRecordValue()).isNull();
            assertThat(set(ExerciseType.REPS_ONLY, "10.00", null, 40).getRecordValue()).isNull();
            assertThat(set(ExerciseType.DURATION, "20.00", 5, null).getRecordValue()).isNull();
        }
    }
}
