package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminGetExercisesUseCaseTest {

    @Mock
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    EquipmentCategoryRepository equipmentCategoryRepository;

    AdminGetExercisesUseCase adminGetExercisesUseCase;

    private final UUID barbellId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adminGetExercisesUseCase = new AdminGetExercisesUseCase(exerciseRepository, exerciseMuscleRepository, muscleCategoryRepository,
                equipmentCategoryRepository, new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 종목마다_역할별_근육과_기구와_CDN_주소가_붙는다() {
            UUID benchPressId = UUID.randomUUID();
            UUID squatId = UUID.randomUUID();
            given(exerciseRepository.findAll()).willReturn(List.of(
                    ExerciseFixture.benchPressEntity(benchPressId, barbellId),
                    ExerciseFixture.squatEntity(squatId, barbellId)));
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of(
                    new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY))));
            given(muscleCategoryRepository.findAll())
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            AdminGetExercisesUseCase.Output output = adminGetExercisesUseCase.execute();

            assertThat(output.items()).extracting(AdminGetExercisesUseCase.Output.Exercise::id).containsExactly(benchPressId, squatId);
            AdminGetExercisesUseCase.Output.Exercise benchPress = output.items().getFirst();
            assertThat(benchPress.primaryMuscles()).extracting(AdminGetExercisesUseCase.Output.Exercise.Muscle::id).containsExactly(chestId);
            assertThat(benchPress.secondaryMuscles()).extracting(AdminGetExercisesUseCase.Output.Exercise.Muscle::id).containsExactly(tricepsId);
            assertThat(benchPress.equipment().id()).isEqualTo(barbellId);
            assertThat(benchPress.equipment().thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
            assertThat(benchPress.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(benchPress.videoUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_VIDEO_URL);
            AdminGetExercisesUseCase.Output.Exercise squat = output.items().get(1);
            assertThat(squat.primaryMuscles()).isEmpty();
            assertThat(squat.secondaryMuscles()).isEmpty();
        }

        @Test
        void 종목이_없으면_빈_목록이다() {
            given(exerciseRepository.findAll()).willReturn(List.of());

            assertThat(adminGetExercisesUseCase.execute().items()).isEmpty();
        }
    }
}
