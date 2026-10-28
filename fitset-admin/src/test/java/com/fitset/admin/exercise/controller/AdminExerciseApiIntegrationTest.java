package com.fitset.admin.exercise.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.infra.media.MediaStorage;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class AdminExerciseApiIntegrationTest extends ApiIntegrationTestSupport {

    @MockitoBean
    MediaStorage mediaStorage;

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    @Nested
    class 관리자는_장비를_조회하고_수정할_수_있다 {

        @Test
        void 목록은_200과_썸네일_URL() throws Exception {
            // given
            equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

            // when & then
            mockMvc.perform(get("/api/v1/admin/equipments")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].thumbnailUrl").value(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL));
        }

        @Test
        void 수정하면_204_이고_이름_설명이_바뀐다() throws Exception {
            // given
            EquipmentCategory barbell = equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities()).getFirst();

            // when
            mockMvc.perform(put("/api/v1/admin/equipments/{equipmentId}", barbell.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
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
        void 이름이_공백뿐이면_400_INVALID_REQUEST() throws Exception {
            EquipmentCategory barbell = equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities()).getFirst();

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
        void 없는_장비를_수정하면_404_EQUIPMENT_NOT_FOUND() throws Exception {
            mockMvc.perform(put("/api/v1/admin/equipments/{equipmentId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name": "올림픽 바벨", "description": "20kg 표준 바."}"""))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EQUIPMENT_NOT_FOUND"));
        }
    }

    @Nested
    class 관리자는_썸네일을_교체할_수_있다 {

        private final MockMultipartFile webp =
                new MockMultipartFile("file", "band.webp", "image/webp", new byte[] {1, 2, 3});

        @Test
        void 새_키로_올리고_행을_갱신한_뒤_이전_파일을_지운다() throws Exception {
            // given
            EquipmentCategory barbell = equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities()).getFirst();
            given(mediaStorage.upload(eq("equipments"), eq(ImageType.WEBP), any())).willReturn("equipments/new.webp");

            // when
            mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/admin/equipments/{equipmentId}/thumbnail", barbell.getId())
                            .file(webp)
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            assertThat(em.find(EquipmentCategory.class, barbell.getId()).getThumbnailKey()).isEqualTo("equipments/new.webp");
            verify(mediaStorage).delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);
        }

        @Test
        void 이미지가_아니면_400_INVALID_REQUEST_이고_올리지_않는다() throws Exception {
            // given
            MuscleCategory chest = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities()).getFirst();

            // when & then
            mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/admin/muscles/{muscleId}/thumbnail", chest.getId())
                            .file(new MockMultipartFile("file", "chest.gif", "image/gif", new byte[] {1}))
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
            verify(mediaStorage, never()).upload(any(), any(), any());
        }

        @Test
        void 없는_종목이면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/admin/exercises/{exerciseId}/thumbnail", UUID.randomUUID())
                            .file(webp)
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }
    }

    @Nested
    class 관리자는_근육을_조회하고_수정할_수_있다 {

        @Test
        void 목록은_200과_회복_반감기() throws Exception {
            // given
            muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());

            // when & then
            mockMvc.perform(get("/api/v1/admin/muscles")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].recoveryHalfLifeHours").value(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS));
        }

        @Test
        void 수정하면_204_이고_반감기까지_바뀐다() throws Exception {
            // given
            MuscleCategory chest = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities()).getFirst();

            // when
            mockMvc.perform(put("/api/v1/admin/muscles/{muscleId}", chest.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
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
        void 반감기가_0_이하면_400_INVALID_REQUEST() throws Exception {
            MuscleCategory chest = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities()).getFirst();

            mockMvc.perform(put("/api/v1/admin/muscles/{muscleId}", chest.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name": "대흉근", "description": "가슴 앞면.", "recoveryHalfLifeHours": 0}"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 관리자는_종목을_조회하고_수정할_수_있다 {

        @Test
        void 상세는_200과_동작_설명() throws Exception {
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
        void 수정하면_204_이고_근육_매핑이_통째로_바뀐다() throws Exception {
            // given
            Exercise bench = saveBenchPress();
            MuscleCategory shoulder = muscleCategoryRepository.save(MuscleCategoryFixture.defaultEntities().getLast());
            UUID chestId = em.createQuery("select m.id from MuscleCategory m where m.name = '가슴'", UUID.class)
                    .getSingleResult();

            // when
            mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": "인클라인 벤치프레스",
                                      "difficulty": "ADVANCED",
                                      "equipmentId": "%s",
                                      "primaryMuscleIds": ["%s"],
                                      "secondaryMuscleIds": ["%s"],
                                      "instructions": [{ "stepOrder": 1, "content": "벤치를 세우고 민다." }]
                                    }""".formatted(bench.getEquipmentId(), chestId, shoulder.getId())))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            Exercise updated = em.find(Exercise.class, bench.getId());
            assertThat(updated.getName()).isEqualTo("인클라인 벤치프레스");
            assertThat(updated.getDifficulty()).isEqualTo(Difficulty.ADVANCED);
            assertThat(updated.getInstructions()).hasSize(1);
            List<ExerciseMuscle> mappings = em.createQuery(
                            "select em from ExerciseMuscle em where em.exerciseId = :id", ExerciseMuscle.class)
                    .setParameter("id", bench.getId())
                    .getResultList();
            assertThat(mappings).hasSize(2);
            assertThat(mappings).filteredOn(mapping -> mapping.getRole() == MuscleRole.SECONDARY)
                    .extracting(ExerciseMuscle::getMuscleId).containsExactly(shoulder.getId());
        }

        @Test
        void 기록_방식은_보내도_바뀌지_않는다() throws Exception {
            // given
            Exercise bench = saveBenchPress();
            UUID chestId = em.createQuery("select m.id from MuscleCategory m where m.name = '가슴'", UUID.class)
                    .getSingleResult();

            // when
            mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": "벤치프레스",
                                      "difficulty": "ADVANCED",
                                      "exerciseType": "DURATION",
                                      "equipmentId": "%s",
                                      "primaryMuscleIds": ["%s"],
                                      "secondaryMuscleIds": [],
                                      "instructions": [{ "stepOrder": 1, "content": "민다." }]
                                    }""".formatted(bench.getEquipmentId(), chestId)))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            assertThat(em.find(Exercise.class, bench.getId()).getExerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
        }

        @Test
        void 주동근이_비면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = saveBenchPress();

            mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": "벤치프레스",
                                      "difficulty": "ADVANCED",
                                      "equipmentId": "%s",
                                      "primaryMuscleIds": [],
                                      "secondaryMuscleIds": [],
                                      "instructions": [{ "stepOrder": 1, "content": "민다." }]
                                    }""".formatted(bench.getEquipmentId())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                    .andExpect(jsonPath("$.details[0].field").value("primaryMuscleIds"));
        }

        @Test
        void 없는_근육을_넣으면_404_MUSCLE_NOT_FOUND_이고_매핑을_건드리지_않는다() throws Exception {
            // given
            Exercise bench = saveBenchPress();

            // when
            mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": "벤치프레스",
                                      "difficulty": "ADVANCED",
                                      "equipmentId": "%s",
                                      "primaryMuscleIds": ["%s"],
                                      "secondaryMuscleIds": [],
                                      "instructions": [{ "stepOrder": 1, "content": "민다." }]
                                    }""".formatted(bench.getEquipmentId(), UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("MUSCLE_NOT_FOUND"));

            // then
            assertThat(em.createQuery("select count(em) from ExerciseMuscle em where em.exerciseId = :id", Long.class)
                    .setParameter("id", bench.getId())
                    .getSingleResult()).isEqualTo(2);
        }
    }
}
