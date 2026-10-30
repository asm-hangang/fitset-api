package com.fitset.api.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.api.exercise.dto.EquipmentListResponse;
import com.fitset.api.exercise.dto.ExerciseDetailResponse;
import com.fitset.api.exercise.dto.ExerciseListResponse;
import com.fitset.api.exercise.dto.MuscleListResponse;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.infra.media.MediaProperties;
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
class ExerciseServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) EquipmentCategoryRepository equipmentCategoryRepository;

    ExerciseService exerciseService;

    private final UUID benchPressId = UUID.randomUUID();
    private final UUID barbellId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        exerciseService = new ExerciseService(exerciseRepository, exerciseMuscleRepository, muscleCategoryRepository,
                equipmentCategoryRepository, new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 종목마다_역할별_근육과_기구와_CDN_주소가_붙는다() {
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

            ExerciseListResponse response = exerciseService.getExercises();

            assertThat(response.items()).extracting(ExerciseListResponse.ExerciseResponse::id)
                    .containsExactly(benchPressId, squatId);
            ExerciseListResponse.ExerciseResponse benchPress = response.items().getFirst();
            assertThat(benchPress.primaryMuscles()).extracting(ExerciseListResponse.MuscleResponse::id)
                    .containsExactly(chestId);
            assertThat(benchPress.secondaryMuscles()).extracting(ExerciseListResponse.MuscleResponse::id)
                    .containsExactly(tricepsId);
            assertThat(benchPress.equipment().id()).isEqualTo(barbellId);
            assertThat(benchPress.equipment().thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
            assertThat(benchPress.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(benchPress.videoUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_VIDEO_URL);
            ExerciseListResponse.ExerciseResponse squat = response.items().get(1);
            assertThat(squat.primaryMuscles()).isEmpty();
            assertThat(squat.secondaryMuscles()).isEmpty();
        }

        @Test
        void 종목이_없으면_빈_목록이다() {
            given(exerciseRepository.findAll()).willReturn(List.of());

            assertThat(exerciseService.getExercises().items()).isEmpty();
        }
    }

    @Nested
    class 사용자는_종목_상세를_조회할_수_있다 {

        private void 벤치프레스가_있다() {
            given(exerciseRepository.findById(benchPressId))
                    .willReturn(Optional.of(ExerciseFixture.benchPressEntity(benchPressId, barbellId)));
        }

        @Test
        void 존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> exerciseService.getExercise(benchPressId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 종목의_기구가_없으면_EQUIPMENT_NOT_FOUND_예외() {
            벤치프레스가_있다();
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> exerciseService.getExercise(benchPressId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        void 역할별_근육과_기구와_순서대로_정렬된_설명이_붙는다() {
            // given
            벤치프레스가_있다();
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(EquipmentCategoryFixture.barbellEntity(barbellId)));
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchPressId))).willReturn(new ExerciseMuscles(List.of(
                    new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByIdIn(any()))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            ExerciseDetailResponse response = exerciseService.getExercise(benchPressId);

            // then
            assertThat(response.id()).isEqualTo(benchPressId);
            assertThat(response.name()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(response.primaryMuscles()).extracting(ExerciseDetailResponse.MuscleResponse::id)
                    .containsExactly(chestId);
            assertThat(response.secondaryMuscles()).extracting(ExerciseDetailResponse.MuscleResponse::id)
                    .containsExactly(tricepsId);
            assertThat(response.equipment().id()).isEqualTo(barbellId);
            assertThat(response.equipment().thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
            assertThat(response.instructions()).extracting(ExerciseDetailResponse.InstructionResponse::stepOrder)
                    .containsExactly(1, 2);
            assertThat(response.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(response.videoUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_VIDEO_URL);
        }
    }

    @Nested
    class 사용자는_근육_목록을_조회할_수_있다 {

        @Test
        void 근육마다_CDN_주소가_붙은_썸네일로_나온다() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findAll()).willReturn(List.of(chest));

            MuscleListResponse response = exerciseService.getMuscles();

            assertThat(response.items()).hasSize(1);
            MuscleListResponse.MuscleResponse item = response.items().getFirst();
            assertThat(item.id()).isEqualTo(chestId);
            assertThat(item.name()).isEqualTo(chest.getName());
            assertThat(item.thumbnailUrl()).isEqualTo(ExerciseFixture.url(chest.getThumbnailKey()));
        }

        @Test
        void 근육이_없으면_빈_목록이다() {
            given(muscleCategoryRepository.findAll()).willReturn(List.of());

            assertThat(exerciseService.getMuscles().items()).isEmpty();
        }
    }

    @Nested
    class 사용자는_기구_목록을_조회할_수_있다 {

        @Test
        void 기구마다_CDN_주소가_붙은_썸네일로_나온다() {
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            EquipmentListResponse response = exerciseService.getEquipments();

            assertThat(response.items()).hasSize(1);
            EquipmentListResponse.EquipmentResponse barbell = response.items().getFirst();
            assertThat(barbell.id()).isEqualTo(barbellId);
            assertThat(barbell.name()).isEqualTo(EquipmentCategoryFixture.BARBELL_NAME);
            assertThat(barbell.thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
        }

        @Test
        void 기구가_없으면_빈_목록이다() {
            given(equipmentCategoryRepository.findAll()).willReturn(List.of());

            assertThat(exerciseService.getEquipments().items()).isEmpty();
        }
    }
}
