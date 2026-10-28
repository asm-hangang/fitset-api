package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUpdateExerciseUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) MuscleCategoryRepository muscleCategoryRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) EquipmentCategoryRepository equipmentCategoryRepository;
    @InjectMocks AdminUpdateExerciseUseCase adminUpdateExerciseUseCase;

    private final UUID exerciseId = UUID.randomUUID();
    private final UUID equipmentId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();
    private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, equipmentId);

    private AdminUpdateExerciseUseCase.Input input(List<UUID> primaryIds, List<UUID> secondaryIds) {
        return new AdminUpdateExerciseUseCase.Input(exerciseId, "인클라인 벤치프레스", Difficulty.ADVANCED,
                ExerciseType.WEIGHT_AND_REPS, equipmentId, primaryIds, secondaryIds,
                List.of(new AdminUpdateExerciseUseCase.Input.Instruction(1, "벤치를 세우고 민다.")));
    }

    @Nested
    class 관리자는_종목을_수정할_수_있다 {

        @Test
        void 종목을_갱신하고_근육_매핑을_지운_뒤_다시_만든다() {
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(equipmentId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId))).willReturn(2L);

            adminUpdateExerciseUseCase.execute(input(List.of(chestId), List.of(tricepsId)));

            verify(exerciseRepository).save(bench);
            assertThat(bench.getName()).isEqualTo("인클라인 벤치프레스");
            assertThat(bench.getDifficulty()).isEqualTo(Difficulty.ADVANCED);
            assertThat(bench.getInstructions()).extracting("content").containsExactly("벤치를 세우고 민다.");
            verify(exerciseMuscleRepository).deleteAllByExerciseId(exerciseId);
            ArgumentCaptor<List<ExerciseMuscle>> captor = ArgumentCaptor.captor();
            verify(exerciseMuscleRepository).saveAll(captor.capture());
            assertThat(captor.getValue())
                    .extracting(ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple(chestId, MuscleRole.PRIMARY),
                            org.assertj.core.groups.Tuple.tuple(tricepsId, MuscleRole.SECONDARY));
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외() {
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUpdateExerciseUseCase.execute(input(List.of(chestId), List.of())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 없는_장비면_EQUIPMENT_NOT_FOUND_예외() {
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(equipmentId)).willReturn(false);

            assertThatThrownBy(() -> adminUpdateExerciseUseCase.execute(input(List.of(chestId), List.of())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        void 없는_근육이_섞이면_MUSCLE_NOT_FOUND_예외이고_매핑을_건드리지_않는다() {
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(equipmentId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(anyCollection())).willReturn(1L);

            assertThatThrownBy(() -> adminUpdateExerciseUseCase.execute(input(List.of(chestId), List.of(tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            verify(exerciseMuscleRepository, never()).deleteAllByExerciseId(any());
        }

        @Test
        void 주동근과_협력근이_겹치면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(equipmentId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId))).willReturn(1L);

            assertThatThrownBy(() -> adminUpdateExerciseUseCase.execute(input(List.of(chestId), List.of(chestId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(exerciseRepository, never()).save(any());
        }

        @Test
        void 주동근이_비면_INVALID_REQUEST_예외() {
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(equipmentId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(tricepsId))).willReturn(1L);

            assertThatThrownBy(() -> adminUpdateExerciseUseCase.execute(input(List.of(), List.of(tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
