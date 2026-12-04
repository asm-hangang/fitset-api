package com.fitset.core.training.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 파사드")
class WorkoutFacadeTest {

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    WorkoutFacade workoutFacade;

    private final UUID owner = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    @Nested
    @DisplayName("운동 기록을 저장할 때")
    class CreateWorkout {

        private final CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId);

        @Test
        @DisplayName("처음 요청이면 프로필·루틴·종목을 확인한 뒤 저장한다")
        void verifiesDependenciesAndCreatesOnFirstRequest() {
            List<Exercise> exercises = List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID()));
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(null);
            given(exerciseService.getRequiredExercisesByIds(Set.of(exerciseId))).willReturn(exercises);
            given(workoutService.createWorkout(owner, request, exercises))
                    .willReturn(new CreateWorkoutResponse(workoutId));

            CreateWorkoutResponse response = workoutFacade.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(profileService).verifyMyProfileExists(owner);
            verify(workoutService).verifyLinkedRoutineExists(routineId);
        }

        @Test
        @DisplayName("없는 종목이 있으면 EXERCISE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void exerciseNotFoundAndNotSaved() {
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(null);
            willThrow(new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseService)
                    .getRequiredExercisesByIds(Set.of(exerciseId));

            assertThatThrownBy(() -> workoutFacade.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(workoutService, never()).createWorkout(any(), any(), any());
        }

        @Test
        @DisplayName("같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다")
        void returnsExistingIdWhenSameClientId() {
            Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(saved);

            CreateWorkoutResponse response = workoutFacade.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(profileService, never()).verifyMyProfileExists(any());
            verify(workoutService, never()).createWorkout(any(), any(), any());
        }

        @Test
        @DisplayName("같은 clientId 의 기록이 삭제됐으면 WORKOUT_DELETED 예외가 발생한다")
        void workoutDeletedWhenSameClientIdDeleted() {
            Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
            saved.delete();
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(saved);

            assertThatThrownBy(() -> workoutFacade.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
            verify(workoutService, never()).createWorkout(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("운동 기록을 수정할 때")
    class UpdateWorkout {

        private final UUID newExerciseId = UUID.randomUUID();
        private final UUID newRoutineId = UUID.randomUUID();
        private final UpdateWorkoutRequest request = new UpdateWorkoutRequest(
                newRoutineId,
                Instant.parse("2026-07-04T09:00:00Z"),
                Instant.parse("2026-07-04T09:30:00Z"),
                1200,
                List.of(new UpdateWorkoutRequest.ExerciseRequest(
                        newExerciseId,
                        List.of(new UpdateWorkoutRequest.SetRequest(new BigDecimal("100.00"), 5, null, 60)))));

        @Test
        @DisplayName("소유권·루틴·종목을 확인한 뒤 기록을 수정한다")
        void verifiesDependenciesBeforeUpdate() {
            List<Exercise> exercises = List.of(ExerciseFixture.benchPressEntity(newExerciseId, UUID.randomUUID()));
            given(exerciseService.getRequiredExercisesByIds(Set.of(newExerciseId)))
                    .willReturn(exercises);

            workoutFacade.updateWorkout(owner, workoutId, request);

            verify(workoutService).getOwnedWorkout(owner, workoutId);
            verify(workoutService).verifyLinkedRoutineExists(newRoutineId);
            verify(workoutService).updateWorkout(owner, workoutId, request, exercises);
        }
    }
}
