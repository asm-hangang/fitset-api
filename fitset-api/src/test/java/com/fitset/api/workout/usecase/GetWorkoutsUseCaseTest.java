package com.fitset.api.workout.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.workout.usecase.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutQueryDslRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class GetWorkoutsUseCaseTest {

    @Mock WorkoutQueryDslRepository workoutQueryDslRepository;
    @Mock RoutineRepository routineRepository;
    @InjectMocks GetWorkoutsUseCase getWorkoutsUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private GetWorkoutsUseCase.Output 조회(int page, int limit) {
        return getWorkoutsUseCase.execute(new GetWorkoutsUseCase.Input(owner, null, null, null, page, limit));
    }

    private void 조회된_기록이(List<Workout> workouts, boolean hasNext) {
        given(workoutQueryDslRepository.findPage(eq(owner), any(), any(), any(), any()))
                .willReturn(new SliceImpl<>(workouts, PageRequest.of(0, 20), hasNext));
    }

    @Nested
    class 사용자는_운동_기록_목록을_조회할_수_있다 {

        @Test
        void 기록이_없으면_빈_목록이다() {
            조회된_기록이(List.of(), false);

            GetWorkoutsUseCase.Output output = 조회(0, 20);

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 루틴_이름이_붙고_루틴_없는_기록은_비어_있다() {
            Workout fromRoutine = CreateWorkoutMapper.toWorkout(WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner));
            Workout freeWorkout = CreateWorkoutMapper.toWorkout(WorkoutFixture.benchWorkoutRequest(null, exerciseId).toInput(owner));
            조회된_기록이(List.of(fromRoutine, freeWorkout), true);
            given(routineRepository.findAllByIdIn(List.of(routineId)))
                    .willReturn(List.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));

            GetWorkoutsUseCase.Output output = 조회(0, 20);

            assertThat(output.items()).extracting(GetWorkoutsUseCase.Output.Workout::routineName)
                    .containsExactly(RoutineFixture.CHEST_TEMPLATE_NAME, null);
            assertThat(output.items()).extracting(GetWorkoutsUseCase.Output.Workout::exerciseCount).containsExactly(1, 1);
            assertThat(output.hasNext()).isTrue();
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 조회(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
