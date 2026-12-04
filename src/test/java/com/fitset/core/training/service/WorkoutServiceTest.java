package com.fitset.core.training.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.core.training.event.WorkoutChangedEvent;
import com.fitset.core.training.event.WorkoutDeletedEvent;
import com.fitset.core.training.event.WorkoutRecordedEvent;
import com.fitset.core.training.event.WorkoutUpdatedEvent;
import com.fitset.core.training.repository.RoutineRepository;
import com.fitset.core.training.repository.WorkoutHeartRateRepository;
import com.fitset.core.training.repository.WorkoutQueryDslRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 서비스")
class WorkoutServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    WorkoutRepository workoutRepository;

    @Mock
    WorkoutQueryDslRepository workoutQueryDslRepository;

    @Mock
    WorkoutHeartRateRepository workoutHeartRateRepository;

    @Mock
    RoutineRepository routineRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    WorkoutService workoutService;

    private final UUID owner = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private List<Exercise> exercisesOf(UUID exerciseId) {
        return List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID()));
    }

    private Workout workoutExists(Workout workout) {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));

        return workout;
    }

    private void noWorkout() {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());
    }

    @Nested
    @DisplayName("운동 기록 목록을 조회할 때")
    class GetWorkouts {

        private WorkoutListResponse getWorkouts(int page, int limit) {
            return workoutService.getWorkouts(owner, null, null, null, PageQuery.of(page, limit));
        }

        private void foundWorkouts(List<Workout> workouts, boolean hasNext) {
            given(workoutQueryDslRepository.findPage(eq(owner), any(), any(), any(), any()))
                    .willReturn(new SliceImpl<>(workouts, PageRequest.of(0, 20), hasNext));
        }

        @Test
        @DisplayName("기록이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoWorkout() {
            foundWorkouts(List.of(), false);

            WorkoutListResponse response = getWorkouts(0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("루틴 이름이 붙고 루틴 없는 기록은 비어 있다")
        void attachesRoutineNameOrEmpty() {
            Workout fromRoutine =
                    WorkoutFixture.toWorkout(owner, WorkoutFixture.benchWorkoutRequest(routineId, exerciseId));
            Workout freeWorkout = WorkoutFixture.toWorkout(owner, WorkoutFixture.benchWorkoutRequest(null, exerciseId));
            foundWorkouts(List.of(fromRoutine, freeWorkout), true);
            given(routineRepository.findAllByIdIn(List.of(routineId)))
                    .willReturn(List.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));

            WorkoutListResponse response = getWorkouts(0, 20);

            assertThat(response.items())
                    .extracting(WorkoutListResponse.WorkoutResponse::routineName)
                    .containsExactly(RoutineFixture.CHEST_TEMPLATE_NAME, null);
            assertThat(response.items())
                    .extracting(WorkoutListResponse.WorkoutResponse::exerciseCount)
                    .containsExactly(1, 1);
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("운동 기록을 저장할 때")
    class CreateWorkout {

        private final CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId);

        private void saveSucceeds() {
            given(workoutRepository.save(any())).willAnswer(invocation -> {
                Workout workout = invocation.getArgument(0);
                ReflectionTestUtils.setField(workout, "id", workoutId);
                return workout;
            });
        }

        @Test
        @DisplayName("저장하고 기록 이벤트를 발행하고 id 를 돌려준다")
        void savesPublishesRecordedAndReturnsId() {
            saveSucceeds();

            CreateWorkoutResponse response = workoutService.createWorkout(owner, request, exercisesOf(exerciseId));

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(routineId);
            verify(eventPublisher).publishEvent(any(WorkoutRecordedEvent.class));
        }

        @Test
        @DisplayName("심박 요약이 없으면 심박을 저장하지 않는다")
        void doesNotSaveHeartRateWhenMissing() {
            saveSucceeds();

            workoutService.createWorkout(owner, request, exercisesOf(exerciseId));

            verify(workoutHeartRateRepository, never()).save(any());
        }

        @Test
        @DisplayName("심박 요약이 있으면 심박도 함께 저장한다")
        void savesHeartRateWhenPresent() {
            CreateWorkoutRequest withHeartRate = WorkoutFixture.benchWorkoutRequestWithHeartRate(exerciseId, false);
            saveSucceeds();

            workoutService.createWorkout(owner, withHeartRate, exercisesOf(exerciseId));

            verify(workoutHeartRateRepository).save(any());
        }

        @Test
        @DisplayName("없는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void routineNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND))
                    .given(routineRepository)
                    .verifyExistsByIdAndDeletedAtIsNull(routineId);

            assertThatThrownBy(() -> workoutService.createWorkout(owner, request, exercisesOf(exerciseId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
            verify(workoutRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("운동 기록을 수정할 때")
    class UpdateWorkout {

        private static final Instant NEW_STARTED_AT = Instant.parse("2026-07-04T09:00:00Z");
        private static final Instant NEW_ENDED_AT = Instant.parse("2026-07-04T09:30:00Z");

        private final UUID newExerciseId = UUID.randomUUID();
        private final UUID newRoutineId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);

        private UpdateWorkoutRequest newContent(Instant startedAt, Instant endedAt) {
            return new UpdateWorkoutRequest(
                    newRoutineId,
                    startedAt,
                    endedAt,
                    1200,
                    List.of(new UpdateWorkoutRequest.ExerciseRequest(
                            newExerciseId,
                            List.of(new UpdateWorkoutRequest.SetRequest(new BigDecimal("100.00"), 5, null, 60)))));
        }

        @Test
        @DisplayName("소유한 기록을 새 내용으로 교체한다")
        void replacesWithNewContent() {
            workoutExists(workout);
            UUID clientId = workout.getClientId();

            workoutService.updateWorkout(
                    owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT), exercisesOf(newExerciseId));

            assertThat(workout.getRoutineId()).isEqualTo(newRoutineId);
            assertThat(workout.getStartedAt()).isEqualTo(NEW_STARTED_AT);
            assertThat(workout.getActiveDuration()).isEqualTo(1200);
            assertThat(workout.exerciseIds()).containsExactly(newExerciseId);
            assertThat(workout.setCount()).isEqualTo(1);
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("500");
            assertThat(workout.getUserId()).isEqualTo(owner);
            assertThat(workout.getClientId()).isEqualTo(clientId);
        }

        @Test
        @DisplayName("수정 이벤트를 발행하고 루틴 존재를 확인한다")
        void publishesUpdatedAndVerifiesRoutine() {
            workoutExists(workout);

            workoutService.updateWorkout(
                    owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT), exercisesOf(newExerciseId));

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(newRoutineId);
            verify(eventPublisher).publishEvent(new WorkoutUpdatedEvent(workoutId));
        }

        @Test
        @DisplayName("종료가 시작보다 앞서면 INVALID_REQUEST 예외가 발생하고 기록은 그대로다")
        void invalidRequestWhenEndedBeforeStartedAndUnchanged() {
            workoutExists(workout);

            assertThatThrownBy(() -> workoutService.updateWorkout(
                            owner, workoutId, newContent(NEW_ENDED_AT, NEW_STARTED_AT), exercisesOf(newExerciseId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
            assertThat(workout.getStartedAt()).isEqualTo(WorkoutFixture.STARTED_AT);
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            noWorkout();

            assertThatThrownBy(() -> workoutService.updateWorkout(
                            owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT), exercisesOf(newExerciseId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 WORKOUT_FORBIDDEN 예외가 발생하고 기록은 그대로다")
        void forbiddenWhenNotOwnerAndUnchanged() {
            workoutExists(workout);

            assertThatThrownBy(() -> workoutService.updateWorkout(
                            UUID.randomUUID(),
                            workoutId,
                            newContent(NEW_STARTED_AT, NEW_ENDED_AT),
                            exercisesOf(newExerciseId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
        }
    }

    @Nested
    @DisplayName("운동 기록을 삭제할 때")
    class DeleteWorkout {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, UUID.randomUUID());

        @Test
        @DisplayName("삭제하면 deletedAt 이 찍히고 심박 요약을 지운다")
        void marksDeletedAtAndDeletesHeartRate() {
            workoutExists(workout);

            workoutService.deleteWorkout(owner, workoutId);

            assertThat(workout.getDeletedAt()).isNotNull();
            verify(workoutHeartRateRepository).deleteByWorkoutId(workoutId);
        }

        @Test
        @DisplayName("삭제 이벤트를 발행한다")
        void publishesDeleted() {
            workoutExists(workout);

            workoutService.deleteWorkout(owner, workoutId);

            verify(eventPublisher).publishEvent(new WorkoutDeletedEvent(workoutId));
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            noWorkout();

            assertThatThrownBy(() -> workoutService.deleteWorkout(owner, workoutId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 WORKOUT_FORBIDDEN 예외가 발생하고 지우지 않는다")
        void forbiddenWhenNotOwnerAndNotDeleted() {
            workoutExists(workout);

            assertThatThrownBy(() -> workoutService.deleteWorkout(UUID.randomUUID(), workoutId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.getDeletedAt()).isNull();
            verify(workoutHeartRateRepository, never()).deleteByWorkoutId(workoutId);
        }
    }

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        @Test
        @DisplayName("심박·운동 기록·루틴을 지우고 기록 변경 이벤트를 발행한다")
        void deletesTrainingDataAndPublishesChanged() {
            UUID userId = UUID.randomUUID();

            workoutService.deleteAllOf(userId);

            verify(workoutHeartRateRepository).deleteAllByUserId(userId);
            verify(workoutRepository).deleteAllByUserId(userId);
            verify(routineRepository).deleteAllByUserId(userId);
            verify(eventPublisher).publishEvent(new WorkoutChangedEvent(userId));
        }
    }
}
