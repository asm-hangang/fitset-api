package com.fitset.api.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.BDDMockito.given;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetRoutineUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) RoutineRepository routineRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks GetRoutineUseCase getRoutineUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    @Nested
    class 사용자는_루틴_상세를_볼_수_있다 {

        @Test
        void 종목_이름과_종류_세트가_순서대로_붙는다() {
            Routine routine = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
            given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.of(routine));
            given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));

            GetRoutineUseCase.Output output = getRoutineUseCase.execute(new GetRoutineUseCase.Input(owner, routineId));

            assertThat(output.id()).isEqualTo(routineId);
            assertThat(output.name()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
            assertThat(output.isAiGenerated()).isFalse();
            assertThat(output.exercises()).singleElement()
                    .satisfies(exercise -> {
                        assertThat(exercise.exerciseId()).isEqualTo(exerciseId);
                        assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                        assertThat(exercise.exerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
                        assertThat(exercise.sets()).extracting(GetRoutineUseCase.Output.Exercise.Set::sortOrder, GetRoutineUseCase.Output.Exercise.Set::targetReps)
                                .containsExactly(tuple(0, 10), tuple(1, 8));
                        assertThat(exercise.sets()).extracting(GetRoutineUseCase.Output.Exercise.Set::defaultWeight)
                                .containsOnly(new BigDecimal("60.00"));
                    });
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> getRoutineUseCase.execute(new GetRoutineUseCase.Input(owner, routineId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            given(routineRepository.findByIdAndDeletedAtIsNull(routineId))
                    .willReturn(Optional.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));

            assertThatThrownBy(() -> getRoutineUseCase.execute(new GetRoutineUseCase.Input(UUID.randomUUID(), routineId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}
