package com.fitset.integration.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.oauth.KakaoTokenVerifier;
import com.fitset.auth.web.JwtAuthenticationFilter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class AuthApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    KakaoTokenVerifier kakaoTokenVerifier;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .build();
        BDDMockito.given(kakaoTokenVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
        BDDMockito.given(kakaoTokenVerifier.verify(BDDMockito.anyString()))
                .willReturn(new SocialUser("kakao-123", "user@example.com"));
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
        void 최초_로그인이면_201과_토큰_및_사용자_요약() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.isNewUser").value(true))
                    .andExpect(jsonPath("$.data.user.provider").value("kakao"))
                    .andExpect(jsonPath("$.data.user.email").value("user@example.com"));
        }

        @Test
        void 필수값이_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","agreedToPrivacyPolicy":true}"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 개인정보_미동의면_403_PRIVACY_CONSENT_REQUIRED() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":false}"""))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("PRIVACY_CONSENT_REQUIRED"));
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 유효한_refresh_토큰이면_200과_새_토큰() throws Exception {
            // given: 로그인으로 발급받은 refresh 토큰
            String refreshToken = JsonPath.read(login(), "$.data.refreshToken");

            // when & then
            mockMvc.perform(post("/api/v1/auth/token/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
        }
    }

    @Nested
    class 사용자는_로그아웃할_수_있다 {

        @Test
        void 유효한_access_토큰이면_204() throws Exception {
            // given: 로그인으로 발급받은 access 토큰
            String accessToken = JsonPath.read(login(), "$.data.accessToken");

            // when & then
            mockMvc.perform(post("/api/v1/auth/logout")
                            .header("Authorization", "Bearer " + accessToken))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 토큰이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/auth/logout"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
