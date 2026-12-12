package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 세트")
class WorkoutExerciseSetTest {

    private static WorkoutExerciseSet set(ExerciseType exerciseType, String weight, Integer reps, Integer duration) {
        return set(exerciseType, weight, reps, duration, 0);
    }

    private static WorkoutExerciseSet set(
            ExerciseType exerciseType, String weight, Integer reps, Integer duration, int rest) {
        var set = new WorkoutExercise.SetSpec(weight == null ? null : new BigDecimal(weight), reps, duration, rest);
        var exercise = new WorkoutExercise.Spec(UUID.randomUUID(), exerciseType, List.of(set));
        Workout workout = new Workout(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                new WorkoutPeriod(
                        Instant.parse("2026-07-03T09:00:00Z"),
                        Instant.parse("2026-07-03T10:05:00Z"),
                        3600,
                        Instant.parse("2026-12-01T09:00:00Z")),
                List.of(exercise));
        return workout.getExercises().getFirst().getSets().getFirst();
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
            assertThat(set(ExerciseType.REPS_ONLY, "10.00", 12, 40).getRecordValue())
                    .isEqualByComparingTo("12");
        }

        @Test
        @DisplayName("시간 종목은 버틴 시간으로 비교한다")
        void comparesByDurationForTime() {
            assertThat(set(ExerciseType.DURATION, null, null, 90).getRecordValue())
                    .isEqualByComparingTo("90");
        }

        @Test
        @DisplayName("비교할 값이 0 이면 기록으로 잡히지 않는다")
        void noRecordWhenValueZero() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, "0", 10, null).getRecordValue())
                    .isNull();
            assertThat(set(ExerciseType.REPS_ONLY, null, 0, null).getRecordValue())
                    .isNull();
            assertThat(set(ExerciseType.DURATION, null, null, 0).getRecordValue())
                    .isNull();
        }

        @Test
        @DisplayName("비교할 값이 비면 기록으로 잡히지 않는다")
        void noRecordWhenValueMissing() {
            assertThat(set(ExerciseType.WEIGHT_AND_REPS, null, 10, 40).getRecordValue())
                    .isNull();
            assertThat(set(ExerciseType.REPS_ONLY, "10.00", null, 40).getRecordValue())
                    .isNull();
            assertThat(set(ExerciseType.DURATION, "20.00", 5, null).getRecordValue())
                    .isNull();
        }
    }

    @Nested
    @DisplayName("값 범위를 검사할 때")
    class Range {

        @Test
        @DisplayName("무게 1000kg·횟수 1000·시간과 휴식 86400초까지는 담긴다")
        void acceptsUpperBounds() {
            assertThatCode(() -> set(ExerciseType.WEIGHT_AND_REPS, "1000.00", 1000, 86_400, 86_400))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("무게·횟수·시간·휴식이 상한을 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverUpperBounds() {
            assertThatThrownBy(() -> set(ExerciseType.WEIGHT_AND_REPS, "1000.01", 10, null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> set(ExerciseType.WEIGHT_AND_REPS, "60.00", 1001, null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> set(ExerciseType.DURATION, null, null, 86_401))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("무게·횟수·시간·휴식이 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegative() {
            assertThatThrownBy(() -> set(ExerciseType.WEIGHT_AND_REPS, "-0.01", 10, null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> set(ExerciseType.REPS_ONLY, null, -1, null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
