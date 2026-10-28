package com.fitset.api.workout.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.workout.service.WorkoutOwnershipService;
import com.fitset.api.workout.usecase.input.ExerciseInput;
import com.fitset.api.workout.usecase.input.SetInput;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateWorkoutUseCaseTest {

    private static final Instant NEW_STARTED_AT = Instant.parse("2026-07-04T09:00:00Z");
    private static final Instant NEW_ENDED_AT = Instant.parse("2026-07-04T09:30:00Z");

    @Mock WorkoutOwnershipService workoutOwnershipService;
    @Mock RoutineRepository routineRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks UpdateWorkoutUseCase updateWorkoutUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID oldExerciseId = UUID.randomUUID();
    private final UUID newExerciseId = UUID.randomUUID();
    private final UUID newRoutineId = UUID.randomUUID();
    private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, oldExerciseId);

    @BeforeEach
    void setUp() {
        given(workoutOwnershipService.getOwnedWorkout(owner, workoutId)).willReturn(workout);
    }

    private UpdateWorkoutUseCase.Input 새_내용(Instant startedAt, Instant endedAt) {
        return new UpdateWorkoutUseCase.Input(owner, workoutId, newRoutineId, startedAt, endedAt, 1200,
                List.of(new ExerciseInput(newExerciseId, List.of(new SetInput(new BigDecimal("100.00"), 5, null, 60)))));
    }

    @Nested
    class 사용자는_운동_기록을_수정할_수_있다 {

        @Test
        void 소유한_기록을_새_내용으로_교체한다() {
            UUID clientId = workout.getClientId();

            updateWorkoutUseCase.execute(새_내용(NEW_STARTED_AT, NEW_ENDED_AT));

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
        void 교체_전에_루틴과_종목이_있는지_확인한다() {
            updateWorkoutUseCase.execute(새_내용(NEW_STARTED_AT, NEW_ENDED_AT));

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(newRoutineId);
            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(newExerciseId));
        }

        @Test
        void 종료가_시작보다_앞서면_INVALID_REQUEST_예외이고_기록은_그대로다() {
            assertThatThrownBy(() -> updateWorkoutUseCase.execute(새_내용(NEW_ENDED_AT, NEW_STARTED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(workout.exerciseIds()).containsExactly(oldExerciseId);
            assertThat(workout.getStartedAt()).isEqualTo(WorkoutFixture.STARTED_AT);
        }
    }
}
