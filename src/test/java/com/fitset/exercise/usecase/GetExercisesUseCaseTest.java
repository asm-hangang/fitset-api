package com.fitset.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.exercise.usecase.output.ExerciseOutput;
import com.fitset.exercise.usecase.output.MuscleSummaryOutput;
import com.fitset.fixture.exercise.EquipmentFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetExercisesUseCaseTest {

    @Mock
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleRepository muscleRepository;

    @Mock
    EquipmentRepository equipmentRepository;

    GetExercisesUseCase getExercisesUseCase;

    private final UUID barbellId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        getExercisesUseCase = new GetExercisesUseCase(exerciseRepository, exerciseMuscleRepository, muscleRepository,
                equipmentRepository, new MediaProperties(ExerciseFixture.CDN_BASE_URL));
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
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(List.of(
                    new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY)));
            given(muscleRepository.findAll())
                    .willReturn(List.of(MuscleFixture.chestEntity(chestId), MuscleFixture.tricepsEntity(tricepsId)));
            given(equipmentRepository.findAll()).willReturn(List.of(EquipmentFixture.barbellEntity(barbellId)));

            GetExercisesUseCase.Output output = getExercisesUseCase.execute();

            assertThat(output.items()).extracting(ExerciseOutput::id).containsExactly(benchPressId, squatId);
            ExerciseOutput benchPress = output.items().getFirst();
            assertThat(benchPress.primaryMuscles()).extracting(MuscleSummaryOutput::id).containsExactly(chestId);
            assertThat(benchPress.secondaryMuscles()).extracting(MuscleSummaryOutput::id).containsExactly(tricepsId);
            assertThat(benchPress.equipment().id()).isEqualTo(barbellId);
            assertThat(benchPress.equipment().thumbnailUrl()).isEqualTo(EquipmentFixture.BARBELL_THUMBNAIL_URL);
            assertThat(benchPress.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(benchPress.videoUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_VIDEO_URL);
            ExerciseOutput squat = output.items().get(1);
            assertThat(squat.primaryMuscles()).isEmpty();
            assertThat(squat.secondaryMuscles()).isEmpty();
        }

        @Test
        void 종목이_없으면_빈_목록이다() {
            given(exerciseRepository.findAll()).willReturn(List.of());

            assertThat(getExercisesUseCase.execute().items()).isEmpty();
        }
    }
}
