package com.fitset.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExerciseFixture;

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

    private Exercise 종목() {
        return ExerciseFixture.exercisesOf(List.of(UUID.randomUUID())).getFirst();
    }

    private Workout workout(Instant startedAt, Instant endedAt, int activeDuration) {
        return new Workout(null, UUID.randomUUID(), null, startedAt, endedAt, activeDuration, List.of());
    }

    private Workout 세션(UUID workoutTemplateId, List<WorkoutExercise> exercises) {
        return new Workout(null, UUID.randomUUID(), workoutTemplateId, STARTED, ENDED, ACTIVE_SECONDS, exercises);
    }

    private WorkoutExercise 종목_한_세트(Exercise exercise) {
        return new WorkoutExercise(null, exercise,
                List.of(new WorkoutExerciseSet(null, new BigDecimal("60.00"), 10, 45, 90)));
    }

    @Nested
    class 사용자는_본인_세션만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            Workout workout = workout(STARTED, ENDED, ACTIVE_SECONDS);

            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    @Nested
    class 세션은_시작한_루틴을_참조한다 {

        @Test
        void 루틴_없이_커밋하면_workoutTemplateId가_null() {
            Workout workout = workout(STARTED, ENDED, ACTIVE_SECONDS);

            assertThat(workout.workoutTemplateId()).isNull();
        }

        @Test
        void 루틴으로_커밋하면_workoutTemplateId가_보존된다() {
            UUID workoutTemplateId = UUID.randomUUID();

            Workout workout = 세션(workoutTemplateId, List.of());

            assertThat(workout.workoutTemplateId()).isEqualTo(workoutTemplateId);
        }

        @Test
        void 세션을_교체하면_workoutTemplateId도_갱신된다() {
            Workout workout = 세션(UUID.randomUUID(), List.of());
            UUID changed = UUID.randomUUID();

            Workout replaced = workout.replaceWith(세션(changed, List.of()));

            assertThat(replaced.workoutTemplateId()).isEqualTo(changed);
        }
    }

    @Nested
    class 세션_시간_규칙 {

        @Test
        void endedAt이_startedAt보다_이르면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workout(ENDED, STARTED, ACTIVE_SECONDS))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void startedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workout(null, ENDED, ACTIVE_SECONDS))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void endedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workout(STARTED, null, ACTIVE_SECONDS))
                    .isInstanceOf(NullPointerException.class);
        }

        // 세션 내내 멈춰 있었으면 0 이 정상이다.
        @Test
        void activeDuration이_0이면_통과한다() {
            assertThatCode(() -> workout(STARTED, ENDED, 0))
                    .doesNotThrowAnyException();
        }

        @Test
        void activeDuration이_경과_시간과_같으면_통과한다() {
            assertThatCode(() -> workout(STARTED, ENDED, ELAPSED_SECONDS))
                    .doesNotThrowAnyException();
        }

        @Test
        void activeDuration이_경과_시간을_넘으면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workout(STARTED, ENDED, ELAPSED_SECONDS + 1))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

    }

    @Nested
    class 일시정지_시간은_경과에서_실제_운동_시간을_뺀_값이다 {

        @Test
        void 실제_운동_시간이_짧은_만큼_일시정지한_것으로_본다() {
            Workout workout = workout(STARTED, ENDED, ACTIVE_SECONDS);

            assertThat(workout.pause()).isEqualTo(ELAPSED_SECONDS - ACTIVE_SECONDS);
        }

        @Test
        void 경과_시간_전체를_운동했으면_일시정지_시간이_0이다() {
            Workout workout = workout(STARTED, ENDED, ELAPSED_SECONDS);

            assertThat(workout.pause()).isZero();
        }

        @Test
        void 세션을_교체하면_다시_계산된다() {
            Workout workout = workout(STARTED, ENDED, ACTIVE_SECONDS);

            Workout replaced = workout.replaceWith(workout(STARTED, ENDED, 3000));

            assertThat(replaced.pause()).isEqualTo(ELAPSED_SECONDS - 3000);
        }
    }

    @Nested
    class 세션은_받은_종목과_세트를_그대로_품는다 {

        @Test
        void 받은_순서를_그대로_지킨다() {
            Exercise first = 종목();
            Exercise second = 종목();

            Workout workout = 세션(null, List.of(종목_한_세트(first), 종목_한_세트(second)));

            assertThat(workout.exerciseIds()).containsExactly(first.getId(), second.getId());
        }

        @Test
        void 같은_종목을_두_번_담아도_각각_기록한다() {
            Exercise exercise = 종목();

            Workout workout = 세션(null, List.of(종목_한_세트(exercise), 종목_한_세트(exercise)));

            assertThat(workout.exerciseCount()).isEqualTo(2);
            assertThat(workout.exerciseIds()).containsExactly(exercise.getId());
        }

        @Test
        void 담긴_종목과_세트는_밖에서_바꿀_수_없다() {
            Workout workout = 세션(null, List.of(종목_한_세트(종목())));

            assertThatThrownBy(() -> workout.exercises().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class 세션_수정은_통째_교체다 {

        @Test
        void 이전_종목을_지우고_교체본의_종목으로_바꾼다() {
            Workout workout = 세션(null, List.of(종목_한_세트(종목())));
            Exercise changed = 종목();

            Workout replaced = workout.replaceWith(세션(null, List.of(종목_한_세트(changed))));

            assertThat(replaced.exerciseIds()).containsExactly(changed.getId());
        }
    }
}
