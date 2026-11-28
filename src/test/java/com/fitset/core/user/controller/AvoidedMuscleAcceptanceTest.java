package com.fitset.core.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.core.user.domain.UserAvoidedMuscle;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("기피 근육 관련 기능")
class AvoidedMuscleAcceptanceTest extends AcceptanceTestSupport {

    private String replaceBody(UUID... muscleIds) {
        String ids = String.join(
                ",",
                java.util.Arrays.stream(muscleIds).map(id -> "\"" + id + "\"").toList());
        return "{\"muscleIds\": [" + ids + "]}";
    }

    @Test
    @DisplayName("기피 근육 설정이 있으면 200과 목록을 응답한다")
    void getAvoidedMuscles() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        userAvoidedMuscleRepository.save(
                new UserAvoidedMuscle(userId, muscles.getFirst().getId()));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].muscleId")
                        .value(muscles.getFirst().getId().toString()))
                .andExpect(jsonPath("$.items[0].name").value("가슴"));
    }

    @Test
    @DisplayName("타인의 설정은 보이지 않고 빈 배열을 응답한다")
    void getAvoidedMusclesExcludesOthers() throws Exception {
        // given
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        userAvoidedMuscleRepository.save(
                new UserAvoidedMuscle(UUID.randomUUID(), muscles.getFirst().getId()));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("기피 근육을 전체 교체하면 204 이고 본문이 없다")
    void replaceAvoidedMuscles() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        em.flush();
        em.clear();

        // when & then
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceBody(
                                muscles.get(0).getId(), muscles.get(1).getId())))
                .andExpect(status().isNoContent());

        // 설정한 결과는 조회로 확인한다
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    @DisplayName("기존 설정은 요청받은 집합으로 대체된다")
    void replaceAvoidedMusclesOverwrites() throws Exception {
        // given — 가슴만 설정된 상태에서 등으로 교체
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        userAvoidedMuscleRepository.save(
                new UserAvoidedMuscle(userId, muscles.getFirst().getId()));

        // when
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceBody(muscles.get(1).getId())))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("등"));
    }

    @Test
    @DisplayName("기존 근육을 유지한 채 다른 근육을 더할 수 있다")
    void replaceAvoidedMusclesKeepingExisting() throws Exception {
        // given — 가슴 설정 상태에서 가슴은 두고 등을 더한다
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        userAvoidedMuscleRepository.save(
                new UserAvoidedMuscle(userId, muscles.getFirst().getId()));

        // when
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceBody(
                                muscles.get(0).getId(), muscles.get(1).getId())))
                .andExpect(status().isNoContent());
        em.flush();

        // then
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    @DisplayName("빈 배열이면 전체 해제된다")
    void replaceAvoidedMusclesWithEmpty() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        userAvoidedMuscleRepository.save(
                new UserAvoidedMuscle(userId, muscles.getFirst().getId()));

        // when & then
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"muscleIds\": []}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("중복된 muscleId 는 한 번만 반영된다")
    void replaceAvoidedMusclesWithDuplicates() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        em.flush();
        em.clear();

        // when & then
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceBody(
                                muscles.getFirst().getId(), muscles.getFirst().getId())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    @DisplayName("존재하지 않는 id 가 섞이면 기존 설정이 유지된다")
    void replaceAvoidedMusclesWithUnknownId() throws Exception {
        // given — 가슴 설정 상태에서 유효 id + 없는 id 를 함께 보낸다
        UUID userId = UUID.randomUUID();
        List<MuscleCategory> muscles = muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        userAvoidedMuscleRepository.save(
                new UserAvoidedMuscle(userId, muscles.getFirst().getId()));

        // when
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceBody(muscles.get(1).getId(), UUID.randomUUID())))
                .andExpect(status().isNotFound());

        // then — 교체가 일어나지 않아 기존 설정 그대로다
        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("가슴"));
    }

    @Test
    @DisplayName("muscleIds 가 없으면 400 INVALID_REQUEST 를 응답한다")
    void replaceAvoidedMusclesWithoutMuscleIds() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
