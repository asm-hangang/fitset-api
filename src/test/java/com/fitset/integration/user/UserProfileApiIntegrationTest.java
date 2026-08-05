package com.fitset.integration.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.auth.token.JwtProvider;
import com.fitset.auth.web.JwtAuthenticationFilter;
import com.fitset.fixture.user.UserProfileFixture;
import jakarta.persistence.EntityManager;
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
class UserProfileApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    JwtProvider jwtProvider;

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

    private String profileBody() {
        return """
                {
                  "nickname": "헬창러",
                  "profileImageUrl": "https://cdn.fitset.app/profiles/p1.webp",
                  "gender": "MALE",
                  "birthDate": "1998-03-21",
                  "heightCm": 175.5,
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
            UserProfileFixture.persistProfile(em, userId);

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.data.profileImageUrl").value("https://cdn.fitset.app/profiles/p1.webp"))
                    .andExpect(jsonPath("$.data.gender").value("MALE"))
                    .andExpect(jsonPath("$.data.birthDate").value("1998-03-21"))
                    .andExpect(jsonPath("$.data.heightCm").value(175.5))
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
            UserProfileFixture.persistProfile(em, UUID.randomUUID());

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
        void 유효한_요청이면_201과_생성된_프로필() throws Exception {
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileBody()))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.data.heightCm").value(175.5));
        }

        @Test
        void 선택값을_생략해도_201이고_null로_응답한다() throws Exception {
            // given
            String body = profileBody()
                    .replace("\"workoutGoal\": \"HYPERTROPHY\"", "\"workoutGoal\": null")
                    .replace("\"level\": \"INTERMEDIATE\"", "\"level\": null");

            // when & then
            mockMvc.perform(post("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.workoutGoal").doesNotExist())
                    .andExpect(jsonPath("$.data.level").doesNotExist());
        }

        @Test
        void 이미_프로필이_있으면_409_PROFILE_ALREADY_EXISTS() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserProfileFixture.persistProfile(em, userId);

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
        void heightCm이_없으면_400_INVALID_REQUEST() throws Exception {
            // given
            String body = profileBody().replace("\"heightCm\": 175.5", "\"heightCm\": null");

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
        void 프로필이_있으면_200과_교체된_프로필() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserProfileFixture.persistProfile(em, userId);
            String body = profileBody().replace("\"헬창러\"", "\"벌크왕\"");

            // when & then
            mockMvc.perform(put("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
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
            UserProfileFixture.persistProfile(em, userId);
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
