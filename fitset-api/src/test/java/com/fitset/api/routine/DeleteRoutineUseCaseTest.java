package com.fitset.api.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteRoutineUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) RoutineRepository routineRepository;
    @Mock WorkoutRepository workoutRepository;
    @InjectMocks DeleteRoutineUseCase deleteRoutineUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final Routine routine = RoutineFixture.chestTemplate(owner, routineId, UUID.randomUUID());
    private final DeleteRoutineUseCase.Input input = new DeleteRoutineUseCase.Input(owner, routineId);

    @BeforeEach
    void setUp() {
        given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.of(routine));
    }

    private Workout 이_루틴으로_한_기록이_있다() {
        Workout workout = WorkoutFixture.benchWorkoutEntity(owner, routineId, UUID.randomUUID());
        given(workoutRepository.findAllByRoutineId(routineId)).willReturn(List.of(workout));

        return workout;
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 삭제하면_deletedAt_이_찍힌다() {
            deleteRoutineUseCase.execute(input);

            assertThat(routine.getDeletedAt()).isNotNull();
        }

        @Test
        void 이_루틴으로_한_기록들의_루틴_참조를_지운다() {
            Workout workout = 이_루틴으로_한_기록이_있다();

            deleteRoutineUseCase.execute(input);

            assertThat(workout.getRoutineId()).isNull();
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> deleteRoutineUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외이고_지우지_않는다() {
            assertThatThrownBy(() -> deleteRoutineUseCase.execute(new DeleteRoutineUseCase.Input(UUID.randomUUID(), routineId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getDeletedAt()).isNull();
            verify(workoutRepository, never()).findAllByRoutineId(routineId);
        }
    }
}
