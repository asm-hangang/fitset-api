package com.fitset.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.client.OAuthTokenVerifier;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset.fixture.user.UserPersister;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class AuthApiIntegrationTest extends ApiIntegrationTestSupport {

    // 구현체는 runtimeOnly 라 참조할 수 없다. 포트 타입 + 빈 이름으로 교체한다.
    @MockitoBean(name = "kakaoTokenVerifier")
    OAuthTokenVerifier kakaoTokenVerifier;

    @BeforeEach
    void setUp() {
        BDDMockito.given(kakaoTokenVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
        BDDMockito.given(kakaoTokenVerifier.verify(BDDMockito.anyString()))
                .willReturn(new SocialIdentity("kakao-123", "user@example.com"));
    }

    private String login() throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                .andReturn().getResponse().getContentAsString();
    }

    @Nested
    class 사용자는_소셜_로그인을_할_수_있다 {

        @Test
        void 최초_로그인이면_200과_토큰_및_사용자_요약이고_isNewUser_가_true() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                    .andExpect(jsonPath("$.isNewUser").value(true))
                    .andExpect(jsonPath("$.user.provider").value("KAKAO"))
                    .andExpect(jsonPath("$.user.email").value("user@example.com"));
        }

        @Test
        void 필수값이_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","agreedToPrivacyPolicy":true}"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 개인정보_미동의면_403_PRIVACY_CONSENT_REQUIRED() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":false}"""))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("PRIVACY_CONSENT_REQUIRED"));
        }
    }

    @Nested
    class 클라이언트는_로그인_응답으로_온보딩_완료_여부를_알_수_있다 {

        @Test
        void 프로필이_없으면_hasProfile은_false() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(jsonPath("$.hasProfile").value(false));
        }

        @Test
        void 프로필이_있으면_hasProfile은_true() throws Exception {
            // given — 가입만 시켜 둔 뒤 프로필을 만들고 다시 로그인한다
            UUID userId = UUID.fromString(JsonPath.read(login(), "$.user.id"));
            UserPersister.persistProfile(em, userId);

            // when & then
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(jsonPath("$.isNewUser").value(false))
                    .andExpect(jsonPath("$.hasProfile").value(true));
        }

        @Test
        void 온보딩_중_이탈한_사용자는_isNewUser가_false여도_hasProfile은_false() throws Exception {
            // given — 가입만 하고 프로필은 만들지 않은 상태
            login();

            // when & then
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(jsonPath("$.isNewUser").value(false))
                    .andExpect(jsonPath("$.hasProfile").value(false));
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 유효한_refresh_토큰이면_200과_새_토큰() throws Exception {
            // given
            String refreshToken = JsonPath.read(login(), "$.refreshToken");

            // when & then
            mockMvc.perform(post("/api/v1/auth/token/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"));
        }
    }

    @Nested
    class 사용자는_로그아웃할_수_있다 {

        @Test
        void 유효한_access_토큰이면_204() throws Exception {
            // given
            String accessToken = JsonPath.read(login(), "$.accessToken");

            // when & then
            mockMvc.perform(post("/api/v1/auth/logout")
                            .header("Authorization", "Bearer " + accessToken))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 로그아웃하면_등록한_푸시_토큰이_지워진다() throws Exception {
            // given
            String accessToken = JsonPath.read(login(), "$.accessToken");
            mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header("Authorization", "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"fcm-token-1\"}"))
                    .andExpect(status().isNoContent());

            // when
            mockMvc.perform(post("/api/v1/auth/logout")
                            .header("Authorization", "Bearer " + accessToken))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            assertThat(em.createQuery("select count(p) from PushToken p", Long.class).getSingleResult())
                    .isZero();
        }

        @Test
        void 토큰이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/auth/logout"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
