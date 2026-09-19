package com.fitset.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.fixture.user.UserPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class UserProfileApiIntegrationTest extends ApiIntegrationTestSupport {

    private String profileBody() {
        return """
                {
                  "nickname": "헬창러",
                  "profileImageUrl": "https://cdn.fitset.app/profiles/p1.webp",
                  "gender": "MALE",
                  "birthDate": "1998-03-21",
                  "height": 175.5,
                  "workoutGoal": "HYPERTROPHY",
                  "level": "INTERMEDIATE"
                }""";
    }

    @Nested
    class 사용자는_내_프로필을_조회할_수_있다 {

        @Test
        void 프로필이_있으면_200과_프로필_응답() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.data.profileImageUrl").value("https://cdn.fitset.app/profiles/p1.webp"))
                    .andExpect(jsonPath("$.data.gender").value("MALE"))
                    .andExpect(jsonPath("$.data.birthDate").value("1998-03-21"))
                    .andExpect(jsonPath("$.data.height").value(175.5))
                    .andExpect(jsonPath("$.data.workoutGoal").value("HYPERTROPHY"))
                    .andExpect(jsonPath("$.data.level").value("INTERMEDIATE"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 타인의_프로필은_보이지_않고_404_PROFILE_NOT_FOUND() throws Exception {
            // given
            UserPersister.persistProfile(em, UUID.randomUUID());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/profile"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_온보딩에서_프로필을_생성할_수_있다 {

        @Test
        void 유효한_요청이면_201과_만들어진_식별자만_응답() throws Exception {
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.profileId").exists())
                    .andExpect(jsonPath("$.data.nickname").doesNotExist());
        }

        @Test
        void 만든_프로필은_조회로_다시_읽힌다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isCreated());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.data.height").value(175.5));
        }

        @Test
        void 운동목적이나_수준을_생략하면_400() throws Exception {
            // given
            String body = profileBody()
                    .replace("\"workoutGoal\": \"HYPERTROPHY\"", "\"workoutGoal\": null")
                    .replace("\"level\": \"INTERMEDIATE\"", "\"level\": null");

            // when & then
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void 이미_프로필이_있으면_409_PROFILE_ALREADY_EXISTS() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);

            // when & then
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("PROFILE_ALREADY_EXISTS"));
        }

        @Test
        void nickname이_비면_400_INVALID_REQUEST() throws Exception {
            // given
            String body = profileBody().replace("\"헬창러\"", "\"\"");

            // when & then
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void height가_없으면_400_INVALID_REQUEST() throws Exception {
            // given
            String body = profileBody().replace("\"height\": 175.5", "\"height\": null");

            // when & then
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_프로필을_전체_수정할_수_있다 {

        @Test
        void 프로필이_있으면_204_이고_본문이_없다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            String body = profileBody().replace("\"헬창러\"", "\"벌크왕\"");

            // when & then
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 교체한_프로필은_조회로_다시_읽힌다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody().replace("\"헬창러\"", "\"벌크왕\"")))
                    .andExpect(status().isNoContent());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nickname").value("벌크왕"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void nickname이_비면_400_INVALID_REQUEST() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            String body = profileBody().replace("\"헬창러\"", "\"\"");

            // when & then
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }
    }
}
