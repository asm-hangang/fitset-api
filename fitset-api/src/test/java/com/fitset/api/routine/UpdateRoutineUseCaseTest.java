package com.fitset.api.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
class UpdateRoutineUseCaseTest {

    private static final String NEW_NAME = "하체 루틴 B";

    @Mock(answer = Answers.CALLS_REAL_METHODS) RoutineRepository routineRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks UpdateRoutineUseCase updateRoutineUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID oldExerciseId = UUID.randomUUID();
    private final UUID newExerciseId = UUID.randomUUID();
    private final Routine routine = RoutineFixture.chestTemplate(owner, routineId, oldExerciseId);

    @BeforeEach
    void setUp() {
        given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.of(routine));
    }

    private UpdateRoutineUseCase.Input 새_내용(List<UpdateRoutineUseCase.Input.Exercise> exercises) {
        return new UpdateRoutineUseCase.Input(owner, routineId, NEW_NAME, true, exercises);
    }

    private UpdateRoutineUseCase.Input.Exercise 한_세트짜리_종목(UUID exerciseId) {
        return new UpdateRoutineUseCase.Input.Exercise(exerciseId, List.of(new UpdateRoutineUseCase.Input.Exercise.Set(new BigDecimal("100.00"), 5, null)));
    }

    @Nested
    class 사용자는_루틴을_수정할_수_있다 {

        @Test
        void 소유한_루틴을_새_내용으로_교체한다() {
            UUID clientId = routine.getClientId();

            updateRoutineUseCase.execute(새_내용(List.of(한_세트짜리_종목(newExerciseId))));

            assertThat(routine.getName()).isEqualTo(NEW_NAME);
            assertThat(routine.isAiGenerated()).isTrue();
            assertThat(routine.exerciseIds()).containsExactly(newExerciseId);
            assertThat(routine.setCount()).isEqualTo(1);
            assertThat(routine.getUserId()).isEqualTo(owner);
            assertThat(routine.getClientId()).isEqualTo(clientId);
        }

        @Test
        void 교체_전에_종목이_있는지_확인한다() {
            updateRoutineUseCase.execute(새_내용(List.of(한_세트짜리_종목(newExerciseId))));

            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(newExerciseId));
        }

        @Test
        void 종목이_백_개를_넘으면_INVALID_REQUEST_예외이고_루틴은_그대로다() {
            List<UpdateRoutineUseCase.Input.Exercise> tooMany = Collections.nCopies(101, 한_세트짜리_종목(newExerciseId));

            assertThatThrownBy(() -> updateRoutineUseCase.execute(새_내용(tooMany)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(routine.getName()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
            assertThat(routine.exerciseIds()).containsExactly(oldExerciseId);
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> updateRoutineUseCase.execute(새_내용(List.of(한_세트짜리_종목(newExerciseId)))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외이고_루틴은_그대로다() {
            assertThatThrownBy(() -> updateRoutineUseCase.execute(new UpdateRoutineUseCase.Input(UUID.randomUUID(), routineId, NEW_NAME, true, List.of(한_세트짜리_종목(newExerciseId)))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getName()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
        }
    }
}
