package com.fitset.admin.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.exercise.dto.EquipmentListResponse;
import com.fitset.admin.exercise.dto.ExerciseDetailResponse;
import com.fitset.admin.exercise.dto.ExerciseListResponse;
import com.fitset.admin.exercise.dto.MuscleListResponse;
import com.fitset.admin.exercise.dto.UpdateEquipmentRequest;
import com.fitset.admin.exercise.dto.UpdateExerciseRequest;
import com.fitset.admin.exercise.dto.UpdateMuscleRequest;
import com.fitset.core.exercise.domain.Difficulty;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.core.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.infra.media.ImageType;
import com.fitset.global.infra.media.MediaProperties;
import com.fitset.global.infra.media.MediaStorage;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 종목 서비스")
class AdminExerciseServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    ExerciseRepository exerciseRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    EquipmentCategoryRepository equipmentCategoryRepository;

    @Mock
    MediaStorage mediaStorage;

    @Mock
    PlatformTransactionManager transactions;

    AdminExerciseService adminExerciseService;

    private final UUID benchPressId = UUID.randomUUID();
    private final UUID barbellId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();
    private final byte[] image = {1, 2, 3};

    @BeforeEach
    void setUp() {
        adminExerciseService = new AdminExerciseService(
                exerciseRepository,
                muscleCategoryRepository,
                equipmentCategoryRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET),
                mediaStorage,
                new TransactionTemplate(transactions));
    }

    @Nested
    @DisplayName("장비 목록을 조회할 때")
    class GetEquipments {

        @Test
        @DisplayName("장비마다 CDN 주소가 붙은 썸네일로 나온다")
        void attachesCdnThumbnailPerEquipment() {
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
        @DisplayName("장비가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoEquipment() {
            given(equipmentCategoryRepository.findAll()).willReturn(List.of());

            assertThat(adminExerciseService.getEquipments().items()).isEmpty();
        }
    }

    @Nested
    @DisplayName("장비를 수정할 때")
    class UpdateEquipment {

        private final UpdateEquipmentRequest request = new UpdateEquipmentRequest("올림픽 바벨", "20kg 표준 바.");

        @Test
        @DisplayName("이름과 설명을 바꿔 저장한다")
        void updatesNameAndDescription() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));

            adminExerciseService.updateEquipment(barbellId, request);

            verify(equipmentCategoryRepository).save(barbell);
            assertThat(barbell.getName()).isEqualTo("올림픽 바벨");
            assertThat(barbell.getDescription()).isEqualTo("20kg 표준 바.");
        }

        @Test
        @DisplayName("없는 장비면 EQUIPMENT_NOT_FOUND 예외가 발생한다")
        void equipmentNotFoundWhenMissing() {
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateEquipment(barbellId, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("장비 썸네일을 교체할 때")
    class UpdateEquipmentThumbnail {

        @Test
        @DisplayName("커밋에 실패하고 기존 키가 유지되면 새 파일만 정리한다")
        void cleansUpUploadOnRollback() {
            EquipmentCategory before = EquipmentCategoryFixture.barbellEntity(barbellId);
            EquipmentCategory updated = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(updated))
                    .willReturn(Optional.of(before));
            given(mediaStorage.upload("equipments", ImageType.PNG, image)).willReturn("equipments/new.png");
            RuntimeException failure = new IllegalStateException("commit failed");
            doThrow(failure).when(transactions).commit(any());

            assertThatThrownBy(() -> adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image))
                    .isSameAs(failure);

            verify(mediaStorage).delete("equipments/new.png");
            verify(mediaStorage, never()).delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);
        }

        @Test
        @DisplayName("커밋 결과가 불분명하고 새 키가 저장되어 있으면 새 파일을 유지한다")
        void keepsReferencedUpload() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));
            given(mediaStorage.upload("equipments", ImageType.PNG, image)).willReturn("equipments/new.png");
            RuntimeException failure = new IllegalStateException("commit result unknown");
            doThrow(failure).when(transactions).commit(any());

            assertThatThrownBy(() -> adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image))
                    .isSameAs(failure);

            verify(mediaStorage, never()).delete(any());
        }

        @Test
        @DisplayName("커밋 후 이전 파일 삭제가 실패해도 새 키는 유지한다")
        void keepsCommittedThumbnailOnCleanupFailure() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));
            given(mediaStorage.upload("equipments", ImageType.PNG, image)).willReturn("equipments/new.png");
            doThrow(new IllegalStateException("delete failed"))
                    .when(mediaStorage)
                    .delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);

            adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image);

            assertThat(barbell.getThumbnailKey()).isEqualTo("equipments/new.png");
            verify(mediaStorage, never()).delete("equipments/new.png");
        }

        @Test
        @DisplayName("새 키로 올려 행에 적고 이전 파일을 지운다")
        void uploadsNewKeyAndDeletesOld() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));
            given(mediaStorage.upload("equipments", ImageType.PNG, image)).willReturn("equipments/new.png");

            adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image);

            assertThat(barbell.getThumbnailKey()).isEqualTo("equipments/new.png");
            InOrder order = inOrder(transactions, mediaStorage);
            order.verify(mediaStorage).upload(any(), any(), any());
            order.verify(transactions).getTransaction(any());
            order.verify(transactions).commit(any());
            order.verify(mediaStorage).delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);
        }

        @Test
        @DisplayName("이미지 형식이 아니면 INVALID_REQUEST 예외가 발생하고 올리지 않는다")
        void invalidRequestAndNotUploadedWhenNotImage() {
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);

            assertThatThrownBy(() -> adminExerciseService.updateEquipmentThumbnail(barbellId, "image/gif", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }

        @Test
        @DisplayName("없는 장비면 EQUIPMENT_NOT_FOUND 예외가 발생한다")
        void equipmentNotFoundWhenMissing() {
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(false);

            assertThatThrownBy(() -> adminExerciseService.updateEquipmentThumbnail(barbellId, "image/png", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("근육 목록을 조회할 때")
    class GetMuscles {

        @Test
        @DisplayName("근육마다 회복 반감기와 CDN 썸네일이 붙는다")
        void attachesHalfLifeAndCdnThumbnailPerMuscle() {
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
    @DisplayName("근육을 수정할 때")
    class UpdateMuscle {

        @Test
        @DisplayName("이름·설명·회복 반감기를 바꿔 저장한다")
        void updatesNameDescriptionAndHalfLife() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(chest));

            adminExerciseService.updateMuscle(chestId, new UpdateMuscleRequest("대흉근", "가슴 앞면.", 36));

            verify(muscleCategoryRepository).save(chest);
            assertThat(chest.getName()).isEqualTo("대흉근");
            assertThat(chest.getRecoveryHalfLifeHours()).isEqualTo(36);
        }

        @Test
        @DisplayName("없는 근육이면 MUSCLE_NOT_FOUND 예외가 발생한다")
        void muscleNotFoundWhenMissing() {
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.empty());

            assertThatThrownBy(() ->
                            adminExerciseService.updateMuscle(chestId, new UpdateMuscleRequest("대흉근", "가슴 앞면.", 36)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
        }

        @Test
        @DisplayName("반감기가 0 이하면 INVALID_REQUEST 예외가 발생하고 저장하지 않는다")
        void invalidRequestAndNotSavedWhenHalfLifeNotPositive() {
            given(muscleCategoryRepository.findById(chestId))
                    .willReturn(Optional.of(MuscleCategoryFixture.chestEntity(chestId)));

            assertThatThrownBy(() ->
                            adminExerciseService.updateMuscle(chestId, new UpdateMuscleRequest("대흉근", "가슴 앞면.", 0)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(muscleCategoryRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("근육 썸네일을 교체할 때")
    class UpdateMuscleThumbnail {

        @Test
        @DisplayName("muscles 디렉터리에 올려 행에 적고 이전 파일을 지운다")
        void uploadsToMusclesDirAndDeletesOld() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.existsById(chestId)).willReturn(true);
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(chest));
            given(mediaStorage.upload("muscles", ImageType.WEBP, image)).willReturn("muscles/new.webp");

            adminExerciseService.updateMuscleThumbnail(chestId, "image/webp", image);

            assertThat(chest.getThumbnailKey()).isEqualTo("muscles/new.webp");
            InOrder order = inOrder(transactions, mediaStorage);
            order.verify(mediaStorage).upload(any(), any(), any());
            order.verify(transactions).getTransaction(any());
            order.verify(transactions).commit(any());
            order.verify(mediaStorage).delete("muscles/chest.webp");
        }

        @Test
        @DisplayName("이미지 형식이 아니면 INVALID_REQUEST 예외가 발생하고 올리지 않는다")
        void invalidRequestAndNotUploadedWhenNotImage() {
            given(muscleCategoryRepository.existsById(chestId)).willReturn(true);

            assertThatThrownBy(() -> adminExerciseService.updateMuscleThumbnail(chestId, "image/gif", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }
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
                            ExerciseFixture.benchPressWithMuscles(benchPressId, barbellId, chestId, tricepsId),
                            ExerciseFixture.squatEntity(squatId, barbellId)));
            given(muscleCategoryRepository.findAll())
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            ExerciseListResponse response = adminExerciseService.getExercises();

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

            assertThat(adminExerciseService.getExercises().items()).isEmpty();
        }
    }

    @Nested
    @DisplayName("종목 상세를 조회할 때")
    class GetExercise {

        private void benchPressExists() {
            given(exerciseRepository.findById(benchPressId))
                    .willReturn(Optional.of(
                            ExerciseFixture.benchPressWithMuscles(benchPressId, barbellId, chestId, tricepsId)));
        }

        @Test
        @DisplayName("존재하지 않는 종목이면 EXERCISE_NOT_FOUND 예외가 발생한다")
        void exerciseNotFoundWhenMissing() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.getExercise(benchPressId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        @DisplayName("종목의 기구가 없으면 EQUIPMENT_NOT_FOUND 예외가 발생한다")
        void equipmentNotFoundWhenExerciseEquipmentMissing() {
            benchPressExists();
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.getExercise(benchPressId))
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
            given(muscleCategoryRepository.findAllByIdIn(any()))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            ExerciseDetailResponse response = adminExerciseService.getExercise(benchPressId);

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
    @DisplayName("종목을 수정할 때")
    class UpdateExercise {

        private final Exercise bench = ExerciseFixture.benchPressEntity(benchPressId, barbellId);

        private UpdateExerciseRequest updateRequest(List<UUID> primaryIds, List<UUID> secondaryIds) {
            return new UpdateExerciseRequest(
                    "인클라인 벤치프레스",
                    Difficulty.ADVANCED,
                    barbellId,
                    primaryIds,
                    secondaryIds,
                    List.of(new UpdateExerciseRequest.InstructionRequest(1, "벤치를 세우고 민다.")));
        }

        @Test
        @DisplayName("종목을 갱신하고 근육 매핑을 요청대로 바꾼다")
        void updatesAndReplacesMuscleMappings() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId)))
                    .willReturn(2L);

            adminExerciseService.updateExercise(benchPressId, updateRequest(List.of(chestId), List.of(tricepsId)));

            verify(exerciseRepository).save(bench);
            assertThat(bench.getName()).isEqualTo("인클라인 벤치프레스");
            assertThat(bench.getDifficulty()).isEqualTo(Difficulty.ADVANCED);
            assertThat(bench.getInstructions()).extracting("content").containsExactly("벤치를 세우고 민다.");
            assertThat(bench.getMuscles())
                    .extracting(ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(tuple(chestId, MuscleRole.PRIMARY), tuple(tricepsId, MuscleRole.SECONDARY));
        }

        @Test
        @DisplayName("없는 종목이면 EXERCISE_NOT_FOUND 예외가 발생한다")
        void exerciseNotFoundWhenMissing() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminExerciseService.updateExercise(
                            benchPressId, updateRequest(List.of(chestId), List.of())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        @DisplayName("없는 장비면 EQUIPMENT_NOT_FOUND 예외가 발생한다")
        void equipmentNotFoundWhenMissing() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(false);

            assertThatThrownBy(() -> adminExerciseService.updateExercise(
                            benchPressId, updateRequest(List.of(chestId), List.of())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        @DisplayName("없는 근육이 섞이면 MUSCLE_NOT_FOUND 예외가 발생하고 매핑을 건드리지 않는다")
        void muscleNotFoundAndMappingsUntouched() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(anyCollection())).willReturn(1L);

            assertThatThrownBy(() -> adminExerciseService.updateExercise(
                            benchPressId, updateRequest(List.of(chestId), List.of(tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            assertThat(bench.getMuscles()).isEmpty();
        }

        @Test
        @DisplayName("주동근과 협력근이 겹치면 INVALID_REQUEST 예외가 발생하고 저장하지 않는다")
        void invalidRequestAndNotSavedWhenMusclesOverlap() {
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(equipmentCategoryRepository.existsById(barbellId)).willReturn(true);
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId))).willReturn(1L);

            assertThatThrownBy(() -> adminExerciseService.updateExercise(
                            benchPressId, updateRequest(List.of(chestId), List.of(chestId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(exerciseRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("종목 썸네일을 교체할 때")
    class UpdateExerciseThumbnail {

        @Test
        @DisplayName("thumbnails 디렉터리에 올려 행에 적고 이전 파일을 지운다")
        void uploadsToThumbnailsDirAndDeletesOld() {
            Exercise bench = ExerciseFixture.benchPressEntity(benchPressId, barbellId);
            given(exerciseRepository.existsById(benchPressId)).willReturn(true);
            given(exerciseRepository.findById(benchPressId)).willReturn(Optional.of(bench));
            given(mediaStorage.upload("thumbnails", ImageType.JPEG, image)).willReturn("thumbnails/new.jpg");

            adminExerciseService.updateExerciseThumbnail(benchPressId, "image/jpeg", image);

            assertThat(bench.getThumbnailKey()).isEqualTo("thumbnails/new.jpg");
            InOrder order = inOrder(transactions, mediaStorage);
            order.verify(mediaStorage).upload(any(), any(), any());
            order.verify(transactions).getTransaction(any());
            order.verify(transactions).commit(any());
            order.verify(mediaStorage).delete(ExerciseFixture.BENCH_PRESS_THUMBNAIL_KEY);
        }

        @Test
        @DisplayName("없는 종목이면 EXERCISE_NOT_FOUND 예외가 발생하고 올리지 않는다")
        void exerciseNotFoundAndNotUploaded() {
            given(exerciseRepository.existsById(benchPressId)).willReturn(false);

            assertThatThrownBy(() -> adminExerciseService.updateExerciseThumbnail(benchPressId, "image/jpeg", image))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }
    }
}
