package com.fitset.integration.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.auth.token.AccessTokenProvider;
import com.fitset.auth.web.JwtAuthenticationFilter;
import com.fitset.exercise.domain.Muscle;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.user.UserPersister;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class AvoidedMuscleApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    AccessTokenProvider jwtProvider;

    @Autowired
    EntityManager em;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .build();
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtProvider.createAccessToken(userId);
    }

    private String replaceBody(UUID... muscleIds) {
        String ids = String.join(",", java.util.Arrays.stream(muscleIds)
                .map(id -> "\"" + id + "\"")
                .toList());
        return "{\"muscleIds\": [" + ids + "]}";
    }

    @Nested
    class 사용자는_기피_근육을_조회할_수_있다 {

        @Test
        void 설정이_있으면_200과_목록_응답() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            UserPersister.persistAvoided(em, userId, muscles.getFirst().getId());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].muscleId").value(muscles.getFirst().getId().toString()))
                    .andExpect(jsonPath("$.data.items[0].name").value("가슴"));
        }

        @Test
        void 타인의_설정은_보이지_않고_빈_배열() throws Exception {
            // given
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            UserPersister.persistAvoided(em, UUID.randomUUID(), muscles.getFirst().getId());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/avoided-muscles"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_기피_근육을_전체_교체할_수_있다 {

        @Test
        void 유효한_요청이면_200과_갱신된_목록() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            em.clear();

            // when & then
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(replaceBody(muscles.get(0).getId(), muscles.get(1).getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(2));
        }

        @Test
        void 기존_설정은_요청받은_집합으로_대체된다() throws Exception {
            // given — 가슴만 설정된 상태에서 등으로 교체
            UUID userId = UUID.randomUUID();
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            UserPersister.persistAvoided(em, userId, muscles.getFirst().getId());

            // when
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(replaceBody(muscles.get(1).getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].name").value("등"));

            // then
            mockMvc.perform(get("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].name").value("등"));
        }

        @Test
        void 빈_배열이면_전체_해제된다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            UserPersister.persistAvoided(em, userId, muscles.getFirst().getId());

            // when & then
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"muscleIds\": []}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void 중복된_muscleId는_한_번만_반영된다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            em.clear();

            // when & then
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(replaceBody(muscles.getFirst().getId(), muscles.getFirst().getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1));
        }

        @Test
        void 존재하지_않는_muscleId면_404_MUSCLE_NOT_FOUND() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(replaceBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("MUSCLE_NOT_FOUND"));
        }

        @Test
        void 존재하지_않는_id가_섞이면_기존_설정이_유지된다() throws Exception {
            // given — 가슴 설정 상태에서 유효 id + 없는 id 를 함께 보낸다
            UUID userId = UUID.randomUUID();
            List<Muscle> muscles = ExercisePersister.persistDefaultMuscles(em);
            UserPersister.persistAvoided(em, userId, muscles.getFirst().getId());

            // when
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(replaceBody(muscles.get(1).getId(), UUID.randomUUID())))
                    .andExpect(status().isNotFound());

            // then — 교체가 일어나지 않아 기존 설정 그대로다
            mockMvc.perform(get("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].name").value("가슴"));
        }

        @Test
        void muscleIds가_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"muscleIds\": []}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }
}
