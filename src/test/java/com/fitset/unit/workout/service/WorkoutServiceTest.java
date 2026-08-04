package com.fitset.unit.workout.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.service.ExerciseQueryService;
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

    @InjectMocks
    WorkoutService service;

    private WorkoutCommitRequest request(UUID exerciseId) {
        return new WorkoutCommitRequest(
                Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"),
                3600,
                List.of(new InnerExerciseRequest(
                        exerciseId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90)))));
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
                    Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"),
                    3600);
            given(workoutRepository.findById(any())).willReturn(Optional.of(workout));

            service.deleteWorkout(ownerId, UUID.randomUUID());

            then(workoutRepository).should().delete(workout);
        }
    }
}
