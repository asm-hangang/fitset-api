package com.fitset.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutTest {

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");
    private static final int ELAPSED_SECONDS = 3900;
    private static final int ACTIVE_SECONDS = 3600;

    private Workout workout(int activeDuration) {
        return new Workout(UUID.randomUUID(), UUID.randomUUID(), null, STARTED, ENDED, activeDuration, List.of());
    }

    private Workout 운동_기록(UUID workoutTemplateId, List<WorkoutExercise> exercises) {
        return new Workout(UUID.randomUUID(), UUID.randomUUID(), workoutTemplateId, STARTED, ENDED,
                ACTIVE_SECONDS, exercises);
    }

    private WorkoutExercise 종목_한_세트(UUID exerciseId) {
        return new WorkoutExercise(UUID.randomUUID(), exerciseId,
                List.of(new WorkoutExerciseSet(UUID.randomUUID(), new BigDecimal("60.00"), 10, 45, 90)));
    }

    @Nested
    class 사용자는_본인_운동_기록만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            Workout workout = workout(ACTIVE_SECONDS);

            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    @Nested
    class 운동_기록은_시작한_루틴을_참조한다 {

        @Test
        void 루틴_없이_커밋했으면_workoutTemplateId가_null() {
            assertThat(workout(ACTIVE_SECONDS).workoutTemplateId()).isNull();
        }

        @Test
        void 루틴으로_커밋했으면_workoutTemplateId가_보존된다() {
            UUID workoutTemplateId = UUID.randomUUID();

            Workout workout = 운동_기록(workoutTemplateId, List.of());

            assertThat(workout.workoutTemplateId()).isEqualTo(workoutTemplateId);
        }
    }

    @Nested
    class 일시정지_시간은_경과에서_실제_운동_시간을_뺀_값이다 {

        @Test
        void 실제_운동_시간이_짧은_만큼_일시정지한_것으로_본다() {
            assertThat(workout(ACTIVE_SECONDS).pause()).isEqualTo(ELAPSED_SECONDS - ACTIVE_SECONDS);
        }

        @Test
        void 경과_시간_전체를_운동했으면_일시정지_시간이_0이다() {
            assertThat(workout(ELAPSED_SECONDS).pause()).isZero();
        }
    }

    @Nested
    class 운동_기록은_받은_종목과_세트를_그대로_품는다 {

        @Test
        void 받은_순서를_그대로_지킨다() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();

            Workout workout = 운동_기록(null, List.of(종목_한_세트(first), 종목_한_세트(second)));

            assertThat(workout.exercises()).extracting(WorkoutExercise::exerciseId)
                    .containsExactly(first, second);
        }

        @Test
        void 같은_종목을_두_번_담아도_각각_기록한다() {
            UUID exerciseId = UUID.randomUUID();

            Workout workout = 운동_기록(null, List.of(종목_한_세트(exerciseId), 종목_한_세트(exerciseId)));

            assertThat(workout.exerciseCount()).isEqualTo(2);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
        }
    }
}
