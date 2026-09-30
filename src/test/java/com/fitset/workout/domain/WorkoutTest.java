package com.fitset.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.workout.WorkoutFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutTest {

    @Nested
    class 소모_칼로리는_MET_과_체중과_실제_운동_시간으로_계산한다 {

        @Test
        void 체중_70kg_으로_1시간_운동하면_245kcal() {
            // given
            Workout workout = WorkoutFixture.benchWorkoutRequest(null, UUID.randomUUID()).toWorkout(UUID.randomUUID());

            // when & then
            assertThat(workout.calories(new BigDecimal("70"))).isEqualTo(245);
        }

        @Test
        void 소수점은_반올림한다() {
            // given
            Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3150);

            // when & then
            assertThat(workout.calories(new BigDecimal("72.4"))).isEqualTo(222);
        }
    }

    @Nested
    class 세트_수는_모든_종목의_세트를_더한다 {

        @Test
        void 종목마다_세트를_더한다() {
            // given
            Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            workout.addExercise(UUID.randomUUID()).addSet(new BigDecimal("60"), 10, null, 90);
            WorkoutExercise second = workout.addExercise(UUID.randomUUID());
            second.addSet(new BigDecimal("40"), 8, null, 90);
            second.addSet(new BigDecimal("40"), 8, null, 0);

            // when & then
            assertThat(workout.setCount()).isEqualTo(3);
        }
    }

    @Nested
    class 지운_운동_기록은_다시_만들_수_없다 {

        @Test
        void 지웠으면_WORKOUT_DELETED_예외() {
            // given
            Workout workout = WorkoutFixture.benchWorkoutRequest(null, UUID.randomUUID()).toWorkout(UUID.randomUUID());
            workout.delete();

            // when & then
            assertThatThrownBy(workout::verifyNotDeleted)
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
        }

        @Test
        void 지우지_않았으면_통과한다() {
            // given
            Workout workout = WorkoutFixture.benchWorkoutRequest(null, UUID.randomUUID()).toWorkout(UUID.randomUUID());

            // when & then
            assertThatCode(workout::verifyNotDeleted).doesNotThrowAnyException();
        }
    }
}
