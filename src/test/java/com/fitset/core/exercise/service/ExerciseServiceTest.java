package com.fitset.core.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.core.exercise.dto.EquipmentListResponse;
import com.fitset.core.exercise.dto.ExerciseDetailResponse;
import com.fitset.core.exercise.dto.ExerciseListResponse;
import com.fitset.core.exercise.dto.MuscleListResponse;
import com.fitset.core.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.infra.media.MediaProperties;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("종목 서비스")
class ExerciseServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    EquipmentCategoryRepository equipmentCategoryRepository;

    ExerciseService exerciseService;

    private final UUID benchPressId = UUID.randomUUID();
    private final UUID barbellId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        exerciseService = new ExerciseService(
                exerciseRepository,
                exerciseMuscleRepository,
                muscleCategoryRepository,
                equipmentCategoryRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    @DisplayName("종목 목록을 조회할 때")
    class GetExercises {

        @Test
        @DisplayName("종목마다 역할별 근육과 기구와 CDN 주소가 붙는다")
        void attachesMusclesEquipmentAndCdnPerExercise() {
            UUID squatId = UUID.randomUUID();
            given(exerciseRepository.findAll())
                    .willReturn(List.of(
                            ExerciseFixture.benchPressEntity(benchPressId, barbellId),
                            ExerciseFixture.squatEntity(squatId, barbellId)));
            given(exerciseMuscleRepository.findByExerciseIdIn(any()))
                    .willReturn(new ExerciseMuscles(List.of(
                            new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY),
                            new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY))));
            given(muscleCategoryRepository.findAll())
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            ExerciseListResponse response = exerciseService.getExercises();

            assertThat(response.items())
                    .extracting(ExerciseListResponse.ExerciseResponse::id)
                    .containsExactly(benchPressId, squatId);
            ExerciseListResponse.ExerciseResponse benchPress = response.items().getFirst();
            assertThat(benchPress.primaryMuscles())
                    .extracting(ExerciseListResponse.MuscleResponse::id)
                    .containsExactly(chestId);
            assertThat(benchPress.secondaryMuscles())
                    .extracting(ExerciseListResponse.MuscleResponse::id)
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
        @DisplayName("종목이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoExercise() {
            given(exerciseRepository.findAll()).willReturn(List.of());

            assertThat(exerciseService.getExercises().items()).isEmpty();
        }
    }

    @Nested
    @DisplayName("종목 상세를 조회할 때")
    class GetExercise {

        private void benchPressExists() {
            given(exerciseRepository.findById(benchPressId))
                    .willReturn(Optional.of(ExerciseFixture.benchPressEntity(benchPressId, barbellId)));
        }

        @Test
        @DisplayName("존재하지 않는 종목이면 EXERCISE_NOT_FOUND 예외가 발생한다")
        void exerciseNotFoundWhenMissing() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> exerciseService.getExercise(benchPressId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        @DisplayName("종목의 기구가 없으면 EQUIPMENT_NOT_FOUND 예외가 발생한다")
        void equipmentNotFoundWhenExerciseEquipmentMissing() {
            benchPressExists();
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> exerciseService.getExercise(benchPressId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        @DisplayName("역할별 근육과 기구와 순서대로 정렬된 설명이 붙는다")
        void attachesMusclesEquipmentAndSortedInstructions() {
            // given
            benchPressExists();
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(EquipmentCategoryFixture.barbellEntity(barbellId)));
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchPressId)))
                    .willReturn(new ExerciseMuscles(List.of(
                            new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY),
                            new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByIdIn(any()))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            ExerciseDetailResponse response = exerciseService.getExercise(benchPressId);

            // then
            assertThat(response.id()).isEqualTo(benchPressId);
            assertThat(response.name()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(response.primaryMuscles())
                    .extracting(ExerciseDetailResponse.MuscleResponse::id)
                    .containsExactly(chestId);
            assertThat(response.secondaryMuscles())
                    .extracting(ExerciseDetailResponse.MuscleResponse::id)
                    .containsExactly(tricepsId);
            assertThat(response.equipment().id()).isEqualTo(barbellId);
            assertThat(response.equipment().thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
            assertThat(response.instructions())
                    .extracting(ExerciseDetailResponse.InstructionResponse::stepOrder)
                    .containsExactly(1, 2);
            assertThat(response.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(response.videoUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_VIDEO_URL);
        }
    }

    @Nested
    @DisplayName("근육 목록을 조회할 때")
    class GetMuscles {

        @Test
        @DisplayName("근육마다 CDN 주소가 붙은 썸네일로 나온다")
        void attachesCdnThumbnailPerMuscle() {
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
        @DisplayName("근육이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoMuscle() {
            given(muscleCategoryRepository.findAll()).willReturn(List.of());

            assertThat(exerciseService.getMuscles().items()).isEmpty();
        }
    }

    @Nested
    @DisplayName("기구 목록을 조회할 때")
    class GetEquipments {

        @Test
        @DisplayName("기구마다 CDN 주소가 붙은 썸네일로 나온다")
        void attachesCdnThumbnailPerEquipment() {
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
        @DisplayName("기구가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoEquipment() {
            given(equipmentCategoryRepository.findAll()).willReturn(List.of());

            assertThat(exerciseService.getEquipments().items()).isEmpty();
        }
    }
}
