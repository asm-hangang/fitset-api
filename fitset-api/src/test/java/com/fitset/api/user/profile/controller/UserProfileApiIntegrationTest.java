package com.fitset.api.user.profile.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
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
                  "weight": 72.4,
                  "workoutGoal": "HYPERTROPHY",
                  "level": "INTERMEDIATE"
                }""";
    }

    private String updateBody() {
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
            userProfileRepository.save(UserProfileFixture.profile(userId));

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.profileImageUrl").value("https://cdn.fitset.app/profiles/p1.webp"))
                    .andExpect(jsonPath("$.gender").value("MALE"))
                    .andExpect(jsonPath("$.birthDate").value("1998-03-21"))
                    .andExpect(jsonPath("$.height").value(175.5))
                    .andExpect(jsonPath("$.workoutGoal").value("HYPERTROPHY"))
                    .andExpect(jsonPath("$.level").value("INTERMEDIATE"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 타인의_프로필은_보이지_않고_404_PROFILE_NOT_FOUND() throws Exception {
            // given
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID()));

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/profile"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        @Test
        void 관리자_토큰이면_401_UNAUTHORIZED() throws Exception {
            // given
            UUID adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    class 사용자는_온보딩에서_프로필을_생성할_수_있다 {

        @Test
        void 함께_보낸_체중은_체중_기록으로_남는다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();

            // when
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isCreated());

            // then
            mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].weight").value(72.4));
        }

        @Test
        void 체중이_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody().replace("\"weight\": 72.4", "\"weight\": null")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 유효한_요청이면_201과_만들어진_식별자만_응답() throws Exception {
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.profileId").exists())
                    .andExpect(jsonPath("$.nickname").doesNotExist());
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
                    .andExpect(jsonPath("$.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.height").value(175.5));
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
            userProfileRepository.save(UserProfileFixture.profile(userId));

            // when & then
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PROFILE_ALREADY_EXISTS"));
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
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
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
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_프로필을_전체_수정할_수_있다 {

        @Test
        void 프로필이_있으면_204_이고_본문이_없다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(userId));
            String body = updateBody().replace("\"헬창러\"", "\"벌크왕\"");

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
            userProfileRepository.save(UserProfileFixture.profile(userId));
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(updateBody().replace("\"헬창러\"", "\"벌크왕\"")))
                    .andExpect(status().isNoContent());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nickname").value("벌크왕"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(updateBody()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void nickname이_비면_400_INVALID_REQUEST() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(userId));
            String body = updateBody().replace("\"헬창러\"", "\"\"");

            // when & then
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }
}
