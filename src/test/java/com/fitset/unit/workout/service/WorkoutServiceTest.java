package com.fitset.unit.workout.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.routine.service.RoutineService;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerExerciseRequest;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerSetRequest;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workout.service.WorkoutService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutServiceTest {

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseQueryService exerciseQueryService;

    @Mock
    RoutineService routineService;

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

    private Exercise benchPress() {
        return Exercise.create(
                "바벨 벤치프레스",
                "barbell-bench-press",
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "벤치에 누워 바를 잡는다.")));
    }

    @Nested
    class 사용자는_세션을_커밋할_수_있다 {

        @Test
        void 존재하지_않는_exerciseId면_EXERCISE_NOT_FOUND_예외() {
            given(exerciseQueryService.getExerciseEntity(any()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            assertThatThrownBy(() -> service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void routineId가_없으면_루틴을_검증하지_않는다() {
            given(exerciseQueryService.getExerciseEntity(any())).willReturn(benchPress());

            service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID()));

            then(routineService).shouldHaveNoInteractions();
        }

        @Test
        void 존재하지_않는_routineId면_ROUTINE_NOT_FOUND_예외() {
            willThrow(new BusinessException(ErrorCode.ROUTINE_NOT_FOUND))
                    .given(routineService).verifyOwnedRoutine(any(), any());

            assertThatThrownBy(() ->
                            service.createWorkout(UUID.randomUUID(), request(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }

    @Nested
    class 사용자는_세션을_수정_삭제할_수_있다 {

        @Test
        void 존재하지_않는_세션이면_WORKOUT_NOT_FOUND_예외() {
            given(workoutRepository.findById(any())).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            Workout workout = Workout.create(
                    UUID.randomUUID(),
                    null,
                    Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"),
                    3600);
            given(workoutRepository.findById(any())).willReturn(Optional.of(workout));

            assertThatThrownBy(() -> service.deleteWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_세션이_삭제된다() {
            UUID ownerId = UUID.randomUUID();
            Workout workout = Workout.create(
                    ownerId,
                    null,
                    Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"),
                    3600);
            given(workoutRepository.findById(any())).willReturn(Optional.of(workout));

            service.deleteWorkout(ownerId, UUID.randomUUID());

            then(workoutRepository).should().delete(workout);
        }
    }
}
