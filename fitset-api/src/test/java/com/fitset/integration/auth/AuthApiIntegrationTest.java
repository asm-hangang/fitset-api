package com.fitset.integration.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.oauth.OAuthTokenVerifier;
import com.fitset.auth.web.JwtAuthenticationFilter;
import com.fitset.fixture.user.UserPersister;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.util.UUID;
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

    // 구현체는 runtimeOnly 라 참조할 수 없다. 포트 타입 + 빈 이름으로 교체한다.
    @MockitoBean(name = "kakaoTokenVerifier")
    OAuthTokenVerifier kakaoTokenVerifier;

    @Autowired
    EntityManager em;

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
                    .andExpect(jsonPath("$.data.user.provider").value("KAKAO"))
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
    class 클라이언트는_로그인_응답으로_온보딩_완료_여부를_알_수_있다 {

        @Test
        void 프로필이_없으면_hasProfile은_false() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(jsonPath("$.data.hasProfile").value(false));
        }

        @Test
        void 프로필이_있으면_hasProfile은_true() throws Exception {
            // given — 가입만 시켜 둔 뒤 프로필을 만들고 다시 로그인한다
            UUID userId = UUID.fromString(JsonPath.read(login(), "$.data.user.id"));
            UserPersister.persistProfile(em, userId);

            // when & then
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"provider":"kakao","providerToken":"social-token","agreedToPrivacyPolicy":true}"""))
                    .andExpect(jsonPath("$.data.isNewUser").value(false))
                    .andExpect(jsonPath("$.data.hasProfile").value(true));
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
                    .andExpect(jsonPath("$.data.isNewUser").value(false))
                    .andExpect(jsonPath("$.data.hasProfile").value(false));
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 유효한_refresh_토큰이면_200과_새_토큰() throws Exception {
            // given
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
            // given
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
