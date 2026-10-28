package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.exercise.usecase.output.InstructionOutput;
import com.fitset.admin.exercise.usecase.output.MuscleSummaryOutput;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminGetExerciseUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    EquipmentCategoryRepository equipmentCategoryRepository;

    AdminGetExerciseUseCase adminGetExerciseUseCase;

    private final UUID benchPressId = UUID.randomUUID();
    private final UUID barbellId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adminGetExerciseUseCase = new AdminGetExerciseUseCase(exerciseRepository, exerciseMuscleRepository, muscleCategoryRepository,
                equipmentCategoryRepository, new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    private AdminGetExerciseUseCase.Output 조회() {
        return adminGetExerciseUseCase.execute(new AdminGetExerciseUseCase.Input(benchPressId));
    }

    private void 벤치프레스가_있다() {
        given(exerciseRepository.findById(benchPressId))
                .willReturn(Optional.of(ExerciseFixture.benchPressEntity(benchPressId, barbellId)));
    }

    @Nested
    class 사용자는_종목_상세를_조회할_수_있다 {

        @Test
        void 존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 조회())
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 종목의_기구가_없으면_EQUIPMENT_NOT_FOUND_예외() {
            벤치프레스가_있다();
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 조회())
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        void 역할별_근육과_기구와_순서대로_정렬된_설명이_붙는다() {
            // given
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            벤치프레스가_있다();
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(EquipmentCategoryFixture.barbellEntity(barbellId)));
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchPressId))).willReturn(List.of(
                    new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY)));
            given(muscleCategoryRepository.findAllByIdIn(any()))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            AdminGetExerciseUseCase.Output output = 조회();

            // then
            assertThat(output.id()).isEqualTo(benchPressId);
            assertThat(output.name()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(output.primaryMuscles()).extracting(MuscleSummaryOutput::id).containsExactly(chestId);
            assertThat(output.secondaryMuscles()).extracting(MuscleSummaryOutput::id).containsExactly(tricepsId);
            assertThat(output.equipment().id()).isEqualTo(barbellId);
            assertThat(output.equipment().thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
            assertThat(output.instructions()).extracting(InstructionOutput::stepOrder).containsExactly(1, 2);
            assertThat(output.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(output.videoUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_VIDEO_URL);
        }
    }
}
