package com.fitset.api.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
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

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 삭제하면_deletedAt_이_찍힌다() {
            deleteRoutineUseCase.execute(input);

            assertThat(routine.getDeletedAt()).isNotNull();
        }

        @Test
        void 이_루틴으로_한_기록들의_루틴_참조를_지운다() {
            deleteRoutineUseCase.execute(input);

            verify(workoutRepository).clearRoutineId(routineId);
        }
    }
}
