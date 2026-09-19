package com.fitset.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NewWorkoutTest {

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");
    private static final int ELAPSED_SECONDS = 3900;
    private static final int ACTIVE_SECONDS = 3600;

    private NewWorkout 커밋(Instant startedAt, Instant endedAt, int activeDuration) {
        return new NewWorkout(UUID.randomUUID(), null, startedAt, endedAt, activeDuration, List.of());
    }

    private NewWorkout 커밋(UUID workoutTemplateId, List<NewWorkoutExercise> exercises) {
        return new NewWorkout(UUID.randomUUID(), workoutTemplateId, STARTED, ENDED, ACTIVE_SECONDS, exercises);
    }

    private NewWorkoutExercise 종목_한_세트(UUID exerciseId) {
        return new NewWorkoutExercise(exerciseId, List.of(new NewWorkoutSet(new BigDecimal("60.00"), 10, 45, 90)));
    }

    @Nested
    class 운동_기록_시간_규칙 {

        @Test
        void endedAt이_startedAt보다_이르면_INVALID_REQUEST() {
            assertThatThrownBy(() -> 커밋(ENDED, STARTED, ACTIVE_SECONDS))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        // 운동하는 내내 멈춰 있었으면 0 이 정상이다.
        @Test
        void activeDuration이_0이면_통과한다() {
            assertThatCode(() -> 커밋(STARTED, ENDED, 0)).doesNotThrowAnyException();
        }

        @Test
        void activeDuration이_경과_시간과_같으면_통과한다() {
            assertThatCode(() -> 커밋(STARTED, ENDED, ELAPSED_SECONDS)).doesNotThrowAnyException();
        }

        @Test
        void activeDuration이_경과_시간을_넘으면_INVALID_REQUEST() {
            assertThatThrownBy(() -> 커밋(STARTED, ENDED, ELAPSED_SECONDS + 1))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 커밋은_시작한_루틴을_참조한다 {

        @Test
        void 루틴_없이_커밋하면_workoutTemplateId가_null() {
            assertThat(커밋(STARTED, ENDED, ACTIVE_SECONDS).workoutTemplateId()).isNull();
        }

        @Test
        void 루틴으로_커밋하면_workoutTemplateId가_보존된다() {
            UUID workoutTemplateId = UUID.randomUUID();

            assertThat(커밋(workoutTemplateId, List.of()).workoutTemplateId()).isEqualTo(workoutTemplateId);
        }
    }

    @Nested
    class 커밋은_받은_종목과_세트를_그대로_품는다 {

        @Test
        void 받은_순서를_그대로_지킨다() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();

            NewWorkout newWorkout = 커밋(null, List.of(종목_한_세트(first), 종목_한_세트(second)));

            assertThat(newWorkout.exercises()).extracting(NewWorkoutExercise::exerciseId)
                    .containsExactly(first, second);
        }

        @Test
        void 같은_종목을_두_번_담아도_각각_기록한다() {
            UUID exerciseId = UUID.randomUUID();

            NewWorkout newWorkout = 커밋(null, List.of(종목_한_세트(exerciseId), 종목_한_세트(exerciseId)));

            assertThat(newWorkout.exercises()).extracting(NewWorkoutExercise::exerciseId)
                    .containsExactly(exerciseId, exerciseId);
        }
    }
}
