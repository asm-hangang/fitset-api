package com.fitset.admin.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.exercise.dto.EquipmentListResponse;
import com.fitset.admin.exercise.dto.ExerciseDetailResponse;
import com.fitset.admin.exercise.dto.ExerciseListResponse;
import com.fitset.admin.exercise.dto.MuscleListResponse;
import com.fitset.admin.exercise.dto.UpdateEquipmentRequest;
import com.fitset.admin.exercise.dto.UpdateExerciseRequest;
import com.fitset.admin.exercise.dto.UpdateMuscleRequest;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.infra.media.MediaProperties;
import com.fitset.core.infra.media.MediaStorage;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminExerciseServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) MuscleCategoryRepository muscleCategoryRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) EquipmentCategoryRepository equipmentCategoryRepository;
    @Mock MediaStorage mediaStorage;

    AdminExerciseService adminExerciseService;

    private final UUID benchPressId = UUID.randomUUID();
    private final UUID barbellId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();
    private final byte[] image = {1, 2, 3};

    @BeforeEach
    void setUp() {
        adminExerciseService = new AdminExerciseService(exerciseRepository, exerciseMuscleRepository,
                muscleCategoryRepository, equipmentCategoryRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET), mediaStorage);
    }

    @Nested
    class 관리자는_장비_목록을_조회할_수_있다 {

        @Test
        void 장비마다_CDN_주소가_붙은_썸네일로_나온다() {
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            EquipmentListResponse response = adminExerciseService.getEquipments();

            assertThat(response.items()).hasSize(1);
            EquipmentListResponse.EquipmentResponse barbell = response.items().getFirst();
            assertThat(barbell.id()).isEqualTo(barbellId);
            assertThat(barbell.name()).isEqualTo(EquipmentCategoryFixture.BARBELL_NAME);
            assertThat(barbell.thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
        }

        @Test
        void 장비가_없으면_빈_목록이다() {
            given(equipmentCategoryRepository.findAll()).willReturn(List.of());

            assertThat(adminExerciseService.getEquipments().items()).isEmpty();
        }
    }

    @Nested
    class 관리자는_장비를_수정할_수_있다 {

        private final UpdateEquipmentRequest request = new UpdateEquipmentRequest("올림픽 바벨", "20kg 표준 바.");

        @Test
        void 이름과_설명을_바꿔_저장한다() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));

            adminExerciseService.updateEquipment(barbellId, request);

            verify(equipmentCategoryRepository).save(barbell);
            assertThat(barbell.getName()).isEqualTo("올림픽 바벨");
            assertThat(barbell.getDescription()).isEqualTo("20kg 표준 바.");
        }

        @Test
        void 없는_장비면_EQUIPMENT_NOT_FOUND_예외() {
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateEquipment(barbellId, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }

    @Nested
    class 관리자는_장비_썸네일을_교체할_수_있다 {

        @Test
        void 새_키로_올려_행에_적고_이전_파일을_지운다() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));
            given(mediaStorage.upload("equipments", ImageType.PNG, image)).willReturn("equipments/new.png");

            adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image);

            assertThat(barbell.getThumbnailKey()).isEqualTo("equipments/new.png");
            verify(equipmentCategoryRepository).save(barbell);
            verify(mediaStorage).delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);
        }

        @Test
        void 이미지_형식이_아니면_INVALID_REQUEST_예외이고_올리지_않는다() {
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            assertThatThrownBy(() -> adminExerciseService.updateEquipmentThumbnail(barbellId, "image/gif", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }

        @Test
        void 없는_장비면_EQUIPMENT_NOT_FOUND_예외() {
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }

    @Nested
    class 관리자는_근육_목록을_조회할_수_있다 {

        @Test
        void 근육마다_회복_반감기와_CDN_썸네일이_붙는다() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findAll()).willReturn(List.of(chest));

            MuscleListResponse response = adminExerciseService.getMuscles();

            MuscleListResponse.MuscleResponse item = response.items().getFirst();
            assertThat(item.id()).isEqualTo(chestId);
            assertThat(item.recoveryHalfLifeHours()).isEqualTo(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS);
            assertThat(item.thumbnailUrl()).isEqualTo(ExerciseFixture.url(chest.getThumbnailKey()));
        }
    }

    @Nested
    class 관리자는_근육을_수정할_수_있다 {

        @Test
        void 이름_설명_회복_반감기를_바꿔_저장한다() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(chest));

            adminExerciseService.updateMuscle(chestId, new UpdateMuscleRequest("대흉근", "가슴 앞면.", 36));

            verify(muscleCategoryRepository).save(chest);
            assertThat(chest.getName()).isEqualTo("대흉근");
            assertThat(chest.getRecoveryHalfLifeHours()).isEqualTo(36);
        }

        @Test
        void 없는_근육이면_MUSCLE_NOT_FOUND_예외() {
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateMuscle(
                    chestId, new UpdateMuscleRequest("대흉근", "가슴 앞면.", 36)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
        }

        @Test
        void 반감기가_0_이하면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            given(muscleCategoryRepository.findById(chestId))
                    .willReturn(Optional.of(MuscleCategoryFixture.chestEntity(chestId)));

            assertThatThrownBy(() -> adminExerciseService.updateMuscle(
                    chestId, new UpdateMuscleRequest("대흉근", "가슴 앞면.", 0)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(muscleCategoryRepository, never()).save(any());
        }
    }

    @Nested
    class 관리자는_근육_썸네일을_교체할_수_있다 {

        @Test
        void muscles_디렉터리에_올려_행에_적고_이전_파일을_지운다() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(chest));
            given(mediaStorage.upload("muscles", ImageType.WEBP, image)).willReturn("muscles/new.webp");

            adminExerciseService.updateMuscleThumbnail(chestId, "image/webp", image);

            assertThat(chest.getThumbnailKey()).isEqualTo("muscles/new.webp");
            verify(muscleCategoryRepository).save(chest);
            verify(mediaStorage).delete("muscles/chest.webp");
        }

        @Test
        void 이미지_형식이_아니면_INVALID_REQUEST_예외이고_올리지_않는다() {
            given(muscleCategoryRepository.findById(chestId))
                    .willReturn(Optional.of(MuscleCategoryFixture.chestEntity(chestId)));

            assertThatThrownBy(() -> adminExerciseService.updateMuscleThumbnail(chestId, "image/gif", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }
    }

    @Nested
    class 관리자는_종목_목록을_조회할_수_있다 {

        @Test
        void 종목마다_역할별_근육과_기구와_CDN_주소가_붙는다() {
            UUID squatId = UUID.randomUUID();
            given(exerciseRepository.findAll()).willReturn(List.of(
                    ExerciseFixture.benchPressEntity(benchPressId, barbellId),
                    ExerciseFixture.squatEntity(squatId, barbellId)));
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of(
                    new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY))));
            given(muscleCategoryRepository.findAll()).willReturn(
                    List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            ExerciseListResponse response = adminExerciseService.getExercises();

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

            assertThat(adminExerciseService.getExercises().items()).isEmpty();
        }
    }

    @Nested
    class 관리자는_종목_상세를_조회할_수_있다 {

        private void 벤치프레스가_있다() {
            given(exerciseRepository.findById(benchPressId))
                    .willReturn(Optional.of(ExerciseFixture.benchPressEntity(benchPressId, barbellId)));
        }

        @Test
        void 존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.getExercise(benchPressId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 종목의_기구가_없으면_EQUIPMENT_NOT_FOUND_예외() {
            벤치프레스가_있다();
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.getExercise(benchPressId))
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
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchPressId)))
                    .willReturn(new ExerciseMuscles(List.of(
                            new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY),
                            new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByIdIn(any())).willReturn(
                    List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            ExerciseDetailResponse response = adminExerciseService.getExercise(benchPressId);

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
    class 관리자는_종목을_수정할_수_있다 {

        private final Exercise bench = ExerciseFixture.benchPressEntity(benchPressId, barbellId);

        private UpdateExerciseRequest 요청(List<UUID> primaryIds, List<UUID> secondaryIds) {
            return new UpdateExerciseRequest("인클라인 벤치프레스", Difficulty.ADVANCED, barbellId, primaryIds, secondaryIds,
                    List.of(new UpdateExerciseRequest.InstructionRequest(1, "벤치를 세우고 민다.")));
        }

        @Test
        void 종목을_갱신하고_근육_매핑을_지운_뒤_다시_만든다() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId))).willReturn(2L);

            adminExerciseService.updateExercise(benchPressId, 요청(List.of(chestId), List.of(tricepsId)));

            verify(exerciseRepository).save(bench);
            assertThat(bench.getName()).isEqualTo("인클라인 벤치프레스");
            assertThat(bench.getDifficulty()).isEqualTo(Difficulty.ADVANCED);
            assertThat(bench.getInstructions()).extracting("content").containsExactly("벤치를 세우고 민다.");
            verify(exerciseMuscleRepository).deleteAllByExerciseId(benchPressId);
            ArgumentCaptor<ExerciseMuscles> captor = ArgumentCaptor.captor();
            verify(exerciseMuscleRepository).saveAll(captor.capture());
            assertThat(captor.getValue().values())
                    .extracting(ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(tuple(chestId, MuscleRole.PRIMARY), tuple(tricepsId, MuscleRole.SECONDARY));
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateExercise(benchPressId, 요청(List.of(chestId), List.of())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 없는_장비면_EQUIPMENT_NOT_FOUND_예외() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(false);

            assertThatThrownBy(() -> adminExerciseService.updateExercise(benchPressId, 요청(List.of(chestId), List.of())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        void 없는_근육이_섞이면_MUSCLE_NOT_FOUND_예외이고_매핑을_건드리지_않는다() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(anyCollection())).willReturn(1L);

            assertThatThrownBy(() -> adminExerciseService.updateExercise(
                    benchPressId, 요청(List.of(chestId), List.of(tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            verify(exerciseMuscleRepository, never()).deleteAllByExerciseId(any());
        }

        @Test
        void 주동근과_협력근이_겹치면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId))).willReturn(1L);

            assertThatThrownBy(() -> adminExerciseService.updateExercise(
                    benchPressId, 요청(List.of(chestId), List.of(chestId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(exerciseRepository, never()).save(any());
        }
    }

    @Nested
    class 관리자는_종목_썸네일을_교체할_수_있다 {

        @Test
        void thumbnails_디렉터리에_올려_행에_적고_이전_파일을_지운다() {
            Exercise bench = ExerciseFixture.benchPressEntity(benchPressId, barbellId);
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(mediaStorage.upload("thumbnails", ImageType.JPEG, image)).willReturn("thumbnails/new.jpg");

            adminExerciseService.updateExerciseThumbnail(benchPressId, "image/jpeg", image);

            assertThat(bench.getThumbnailKey()).isEqualTo("thumbnails/new.jpg");
            verify(exerciseRepository).save(bench);
            verify(mediaStorage).delete(ExerciseFixture.BENCH_PRESS_THUMBNAIL_KEY);
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외이고_올리지_않는다() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateExerciseThumbnail(benchPressId, "image/jpeg", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }
    }
}
