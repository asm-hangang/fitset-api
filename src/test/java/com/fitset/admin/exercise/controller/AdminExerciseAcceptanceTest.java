package com.fitset.admin.exercise.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.auth.repository.AdminAccessLogRepository;
import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.core.exercise.domain.Difficulty;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.global.infra.media.ImageType;
import com.fitset.global.infra.media.MediaStorage;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@DisplayName("관리자 종목 관련 기능")
class AdminExerciseAcceptanceTest extends AcceptanceTestSupport {

    @Autowired
    AdminAccessLogRepository adminAccessLogRepository;

    @MockitoBean
    MediaStorage mediaStorage;

    private UUID adminId;

    private final MockMultipartFile webp =
            new MockMultipartFile("file", "band.webp", "image/webp", new byte[] {1, 2, 3});

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    @Test
    @DisplayName("장비 목록을 조회하면 200과 썸네일 URL 을 응답한다")
    void getEquipments() throws Exception {
        // given
        equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/admin/equipments").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].thumbnailUrl").value(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL));
    }

    @Test
    @DisplayName("장비를 수정하면 204 이고 이름·설명이 바뀐다")
    void updateEquipment() throws Exception {
        // given
        EquipmentCategory barbell = equipmentCategoryRepository
                .saveAll(EquipmentCategoryFixture.defaultEntities())
                .getFirst();

        // when
        mockMvc.perform(put("/api/v1/admin/equipments/{equipmentId}", barbell.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"name": "올림픽 바벨", "description": "20kg 표준 바."}"""))
                .andExpect(status().isNoContent());

        // then
        em.flush();
        em.clear();
        EquipmentCategory updated = em.find(EquipmentCategory.class, barbell.getId());
        assertThat(updated.getName()).isEqualTo("올림픽 바벨");
        assertThat(updated.getDescription()).isEqualTo("20kg 표준 바.");
    }

    @Test
    @DisplayName("장비 이름이 공백뿐이면 400 INVALID_REQUEST 를 응답한다")
    void updateEquipmentWithBlankName() throws Exception {
        EquipmentCategory barbell = equipmentCategoryRepository
                .saveAll(EquipmentCategoryFixture.defaultEntities())
                .getFirst();

        mockMvc.perform(put("/api/v1/admin/equipments/{equipmentId}", barbell.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": " ", "description": "20kg 표준 바."}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details[0].field").value("name"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("썸네일 파일은 트랜잭션 밖에서 올리고 새 키가 커밋된 후에 이전 파일을 지운다")
    void updateEquipmentThumbnail() throws Exception {
        EquipmentCategory barbell = equipmentCategoryRepository.save(EquipmentCategoryFixture.barbellEntity());
        try {
            given(mediaStorage.upload(eq("equipments"), eq(ImageType.WEBP), any()))
                    .willAnswer(invocation -> {
                        assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                                .isFalse();
                        return "equipments/new.webp";
                    });
            doAnswer(invocation -> {
                        assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                                .isFalse();
                        EquipmentCategory saved = equipmentCategoryRepository
                                .findById(barbell.getId())
                                .orElseThrow();
                        assertThat(saved.getThumbnailKey()).isEqualTo("equipments/new.webp");
                        return null;
                    })
                    .when(mediaStorage)
                    .delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);

            mockMvc.perform(multipart(
                                    HttpMethod.PUT, "/api/v1/admin/equipments/{equipmentId}/thumbnail", barbell.getId())
                            .file(webp)
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNoContent());

            verify(mediaStorage).delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);
        } finally {
            equipmentCategoryRepository.deleteById(barbell.getId());
            adminAccessLogRepository.deleteAll(adminAccessLogRepository.findAll().stream()
                    .filter(log -> log.getAdminId().equals(adminId))
                    .toList());
            adminAccountRepository.deleteById(adminId);
        }
    }

    @Test
    @DisplayName("근육 목록을 조회하면 200과 회복 반감기를 응답한다")
    void getMuscles() throws Exception {
        // given
        muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/admin/muscles").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].recoveryHalfLifeHours")
                        .value(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS));
    }

    @Test
    @DisplayName("근육을 수정하면 204 이고 반감기까지 바뀐다")
    void updateMuscle() throws Exception {
        // given
        MuscleCategory chest = muscleCategoryRepository
                .saveAll(MuscleCategoryFixture.defaultEntities())
                .getFirst();

        // when
        mockMvc.perform(
                        put("/api/v1/admin/muscles/{muscleId}", chest.getId())
                                .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"name": "대흉근", "description": "가슴 앞면.", "recoveryHalfLifeHours": 36}"""))
                .andExpect(status().isNoContent());

        // then
        em.flush();
        em.clear();
        MuscleCategory updated = em.find(MuscleCategory.class, chest.getId());
        assertThat(updated.getName()).isEqualTo("대흉근");
        assertThat(updated.getRecoveryHalfLifeHours()).isEqualTo(36);
    }

    @Test
    @DisplayName("종목 상세를 조회하면 200과 동작 설명을 응답한다")
    void getExercise() throws Exception {
        // given
        Exercise bench = saveBenchPress();

        // when & then
        mockMvc.perform(get("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructions.length()").value(2))
                .andExpect(jsonPath("$.primaryMuscles[0].name").value("가슴"));
    }

    @Test
    @DisplayName("종목을 수정하면 204 이고 근육 매핑이 통째로 바뀐다")
    void updateExercise() throws Exception {
        // given
        Exercise bench = saveBenchPress();
        MuscleCategory shoulder = muscleCategoryRepository.save(
                MuscleCategoryFixture.defaultEntities().getLast());
        UUID chestId = em.createQuery("select m.id from MuscleCategory m where m.name = '가슴'", UUID.class)
                .getSingleResult();

        // when
        mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "name": "인클라인 벤치프레스",
                                  "difficulty": "ADVANCED",
                                  "equipmentId": "%s",
                                  "primaryMuscleIds": ["%s"],
                                  "secondaryMuscleIds": ["%s"],
                                  "instructions": [{ "stepOrder": 1, "content": "벤치를 세우고 민다." }]
                                }"""
                                        .formatted(bench.getEquipmentId(), chestId, shoulder.getId())))
                .andExpect(status().isNoContent());

        // then
        em.flush();
        em.clear();
        Exercise updated = em.find(Exercise.class, bench.getId());
        assertThat(updated.getName()).isEqualTo("인클라인 벤치프레스");
        assertThat(updated.getDifficulty()).isEqualTo(Difficulty.ADVANCED);
        assertThat(updated.getInstructions()).hasSize(1);
        List<ExerciseMuscle> mappings = em.createQuery(
                        "select em from ExerciseMuscle em where em.exercise.id = :id", ExerciseMuscle.class)
                .setParameter("id", bench.getId())
                .getResultList();
        assertThat(mappings).hasSize(2);
        assertThat(mappings)
                .filteredOn(mapping -> mapping.getRole() == MuscleRole.SECONDARY)
                .extracting(ExerciseMuscle::getMuscleId)
                .containsExactly(shoulder.getId());
    }

    @Test
    @DisplayName("종목 기록 방식은 보내도 바뀌지 않는다")
    void updateExerciseKeepsExerciseType() throws Exception {
        // given
        Exercise bench = saveBenchPress();
        UUID chestId = em.createQuery("select m.id from MuscleCategory m where m.name = '가슴'", UUID.class)
                .getSingleResult();

        // when
        mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "name": "벤치프레스",
                                  "difficulty": "ADVANCED",
                                  "exerciseType": "DURATION",
                                  "equipmentId": "%s",
                                  "primaryMuscleIds": ["%s"],
                                  "secondaryMuscleIds": [],
                                  "instructions": [{ "stepOrder": 1, "content": "민다." }]
                                }"""
                                        .formatted(bench.getEquipmentId(), chestId)))
                .andExpect(status().isNoContent());

        // then
        em.flush();
        em.clear();
        assertThat(em.find(Exercise.class, bench.getId()).getExerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
    }

    @Test
    @DisplayName("주동근이 비면 400 INVALID_REQUEST 를 응답한다")
    void updateExerciseWithEmptyPrimaryMuscles() throws Exception {
        Exercise bench = saveBenchPress();

        mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "name": "벤치프레스",
                                  "difficulty": "ADVANCED",
                                  "equipmentId": "%s",
                                  "primaryMuscleIds": [],
                                  "secondaryMuscleIds": [],
                                  "instructions": [{ "stepOrder": 1, "content": "민다." }]
                                }"""
                                        .formatted(bench.getEquipmentId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details[0].field").value("primaryMuscleIds"));
    }

    @Test
    @DisplayName("없는 근육을 넣으면 404 MUSCLE_NOT_FOUND 이고 매핑을 건드리지 않는다")
    void updateExerciseWithUnknownMuscle() throws Exception {
        // given
        Exercise bench = saveBenchPress();

        // when
        mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "name": "벤치프레스",
                                  "difficulty": "ADVANCED",
                                  "equipmentId": "%s",
                                  "primaryMuscleIds": ["%s"],
                                  "secondaryMuscleIds": [],
                                  "instructions": [{ "stepOrder": 1, "content": "민다." }]
                                }"""
                                        .formatted(bench.getEquipmentId(), UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MUSCLE_NOT_FOUND"));

        // then
        assertThat(em.createQuery("select count(em) from ExerciseMuscle em where em.exercise.id = :id", Long.class)
                        .setParameter("id", bench.getId())
                        .getSingleResult())
                .isEqualTo(2);
    }
}
