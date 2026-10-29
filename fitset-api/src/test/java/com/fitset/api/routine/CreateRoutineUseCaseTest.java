package com.fitset.api.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CreateRoutineUseCaseTest {

    @Mock RoutineRepository routineRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks CreateRoutineUseCase createRoutineUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final CreateRoutineUseCase.Input input = RoutineFixture.chestTemplateRequest(exerciseId).toInput(owner);

    private void 처음_보내는_요청이다() {
        given(routineRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.empty());
        given(routineRepository.save(any())).willAnswer(invocation -> {
            Routine routine = invocation.getArgument(0);
            ReflectionTestUtils.setField(routine, "id", routineId);
            return routine;
        });
    }

    private Routine 같은_clientId_로_이미_저장된_루틴이_있다() {
        Routine saved = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
        given(routineRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.of(saved));

        return saved;
    }

    @Nested
    class 사용자는_루틴을_만들_수_있다 {

        @Test
        void 처음_요청이면_저장하고_id_를_돌려준다() {
            처음_보내는_요청이다();

            CreateRoutineUseCase.Output output = createRoutineUseCase.execute(input);

            assertThat(output.routineId()).isEqualTo(routineId);
        }

        @Test
        void 저장_전에_종목이_있는지_확인한다() {
            처음_보내는_요청이다();

            createRoutineUseCase.execute(input);

            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(exerciseId));
        }

        @Test
        void 없는_종목이_있으면_EXERCISE_NOT_FOUND_예외이고_저장하지_않는다() {
            given(routineRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.empty());
            willThrow(new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseRepository).verifyAllExistByIdIn(Set.of(exerciseId));

            assertThatThrownBy(() -> createRoutineUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(routineRepository, never()).save(any());
        }
    }

    @Nested
    class 같은_요청을_다시_보내도_루틴이_중복되지_않는다 {

        @Test
        void 같은_clientId_가_있으면_저장하지_않고_기존_id_를_돌려준다() {
            같은_clientId_로_이미_저장된_루틴이_있다();

            CreateRoutineUseCase.Output output = createRoutineUseCase.execute(input);

            assertThat(output.routineId()).isEqualTo(routineId);
            verify(routineRepository, never()).save(any());
        }

        @Test
        void 같은_clientId_의_루틴이_삭제됐으면_ROUTINE_DELETED_예외() {
            같은_clientId_로_이미_저장된_루틴이_있다().delete();

            assertThatThrownBy(() -> createRoutineUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_DELETED);
            verify(routineRepository, never()).save(any());
        }
    }
}
