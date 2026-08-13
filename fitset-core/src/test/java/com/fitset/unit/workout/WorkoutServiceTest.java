package com.fitset.unit.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.ExerciseReader;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.routine.RoutineReader;
import com.fitset.workout.Workout;
import com.fitset.workout.WorkoutCommitRequest;
import com.fitset.workout.WorkoutCommitRequest.InnerExerciseRequest;
import com.fitset.workout.WorkoutCommitRequest.InnerSetRequest;
import com.fitset.workout.WorkoutDetailResponse;
import com.fitset.workout.WorkoutExercisePlan;
import com.fitset.workout.WorkoutReader;
import com.fitset.workout.WorkoutService;
import com.fitset.workout.WorkoutSetPlan;
import com.fitset.workout.WorkoutSummaryResponse;
import com.fitset.workout.WorkoutWriter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutServiceTest {

    @Mock
    WorkoutReader workoutReader;

    @Mock
    WorkoutWriter workoutWriter;

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    RoutineReader routineReader;

    @InjectMocks
    WorkoutService service;

    private WorkoutCommitRequest request(UUID exerciseId) {
        return request(null, exerciseId);
    }

    private WorkoutCommitRequest request(UUID routineId, UUID exerciseId) {
        return new WorkoutCommitRequest(
                routineId,
                Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"),
                3600,
                List.of(new InnerExerciseRequest(
                        exerciseId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90)))));
    }

    private Workout workoutOf(UUID ownerId, UUID routineId) {
        return Workout.create(
                ownerId,
                routineId,
                Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"),
                3600,
                List.of(new WorkoutExercisePlan(UUID.randomUUID(),
                        List.of(new WorkoutSetPlan(new BigDecimal("60.00"), 10, 45, 90),
                                new WorkoutSetPlan(new BigDecimal("60.00"), 8, 40, 0)))));
    }

    private void 종목_조회_스텁() {
        given(exerciseReader.readAllByIds(anyCollection()))
                .willAnswer(call -> ExerciseFixture.exerciseMapOf(call.getArgument(0)));
    }

    @Nested
    class 사용자는_본인_세션_목록을_조회할_수_있다 {

        @Test
        void 시작_최신순으로_요약을_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutReader.readAllOwnedBy(ownerId))
                    .willReturn(List.of(workoutOf(ownerId, null), workoutOf(ownerId, null)));

            // when
            List<WorkoutSummaryResponse> responses = service.getWorkouts(ownerId);

            // then
            assertThat(responses).hasSize(2);
            assertThat(responses.getFirst().activeDurationSeconds()).isEqualTo(3600);
        }

        @Test
        void 세션이_없으면_빈_목록을_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutReader.readAllOwnedBy(ownerId)).willReturn(List.of());

            // when & then
            assertThat(service.getWorkouts(ownerId)).isEmpty();
        }
    }

    @Nested
    class 사용자는_본인_세션_상세를_조회할_수_있다 {

        @Test
        void 소유자가_요청하면_종목과_세트를_담아_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutReader.read(any())).willReturn(workoutOf(ownerId, null));
            종목_조회_스텁();

            // when
            WorkoutDetailResponse response = service.getWorkout(ownerId, UUID.randomUUID());

            // then
            assertThat(response.exercises()).hasSize(1);
            assertThat(response.exercises().getFirst().sets()).hasSize(2);
        }

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            // given
            given(workoutReader.read(any())).willReturn(workoutOf(UUID.randomUUID(), null));

            // when & then
            assertThatThrownBy(() -> service.getWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_세션을_커밋할_수_있다 {

        @Test
        void 존재하지_않는_exerciseId면_EXERCISE_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseReader).verifyAllExist(anyCollection());

            // when & then
            assertThatThrownBy(() -> service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void routineId가_없어도_커밋할_수_있다() {
            // given
            종목_조회_스텁();

            // when
            service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID()));

            // then — 지정하지 않은 루틴을 검증할지는 RoutineReader 가 판단한다
            then(routineReader).should().verifyExistsIfPresent(null);
        }

        @Test
        void 존재하지_않는_routineId면_ROUTINE_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.ROUTINE_NOT_FOUND))
                    .given(routineReader).verifyExistsIfPresent(any());

            // when & then
            assertThatThrownBy(() ->
                    service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이어도_그대로_시작할_수_있다() {
            // given
            종목_조회_스텁();

            // when & then — 루틴은 존재만 확인하고 소유자는 보지 않는다
            assertThatCode(() ->
                    service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID(), UUID.randomUUID())))
                    .doesNotThrowAnyException();
        }

        @Test
        void 유효한_요청이면_로그인_사용자를_소유자로_저장하고_상세를_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            종목_조회_스텁();

            // when
            WorkoutDetailResponse response = service.createWorkout(ownerId, request(UUID.randomUUID()));

            // then
            ArgumentCaptor<Workout> captor = ArgumentCaptor.forClass(Workout.class);
            then(workoutWriter).should().append(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(ownerId);
            assertThat(response.activeDurationSeconds()).isEqualTo(3600);
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
        }

        @Test
        void 루틴으로_시작한_세션이면_routineId를_보존한다() {
            // given
            UUID routineId = UUID.randomUUID();
            종목_조회_스텁();

            // when
            WorkoutDetailResponse response =
                    service.createWorkout(UUID.randomUUID(), request(routineId, UUID.randomUUID()));

            // then
            assertThat(response.routineId()).isEqualTo(routineId);
        }
    }

    @Nested
    class 사용자는_세션을_전체_수정할_수_있다 {

        @Test
        void 타인의_세션이면_소유자_검증에서_먼저_막는다() {
            // given
            given(workoutReader.read(any())).willReturn(workoutOf(UUID.randomUUID(), null));

            // when & then
            assertThatThrownBy(() ->
                    service.replaceWorkout(UUID.randomUUID(), UUID.randomUUID(), request(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
            then(exerciseReader).shouldHaveNoInteractions();
        }

        @Test
        void 소유자가_요청하면_스냅샷을_통째로_교체한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutReader.read(any())).willReturn(workoutOf(ownerId, null));
            종목_조회_스텁();

            // when
            WorkoutDetailResponse response =
                    service.replaceWorkout(ownerId, UUID.randomUUID(), request(UUID.randomUUID()));

            // then
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
            then(workoutWriter).should().flush();
        }
    }

    @Nested
    class 사용자는_세션을_삭제할_수_있다 {

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            // given
            given(workoutReader.read(any())).willReturn(workoutOf(UUID.randomUUID(), null));

            // when & then
            assertThatThrownBy(() -> service.deleteWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_세션이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = workoutOf(ownerId, null);
            given(workoutReader.read(any())).willReturn(workout);

            // when
            service.deleteWorkout(ownerId, UUID.randomUUID());

            // then
            then(workoutWriter).should().remove(workout);
        }
    }
}
