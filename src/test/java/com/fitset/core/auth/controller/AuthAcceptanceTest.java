package com.fitset.core.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.infra.oauth.KakaoTokenVerifier;
import com.jayway.jsonpath.JsonPath;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("인증 관련 기능")
class AuthAcceptanceTest extends AcceptanceTestSupport {

    // 구현체는 runtimeOnly 라 참조할 수 없다. 포트 타입 + 빈 이름으로 교체한다.
    @MockitoBean
    KakaoTokenVerifier kakaoTokenVerifier;

    @Autowired
    MeterRegistry meterRegistry;

    @BeforeEach
    void setUp() {
        BDDMockito.given(kakaoTokenVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
        BDDMockito.given(kakaoTokenVerifier.verify(BDDMockito.anyString()))
                .willReturn(new SocialIdentity("kakao-123", "user@example.com"));
    }

    private String login() throws Exception {
        return mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token","consent":{"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}}"""))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    @Test
    @DisplayName("최초 소셜 로그인이면 200과 토큰 및 사용자 요약을 응답하고 isNewUser 가 true 다")
    void loginFirstTime() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token","consent":{"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.isNewUser").value(true))
                .andExpect(jsonPath("$.consentRequired").value(false))
                .andExpect(jsonPath("$.user.provider").value("KAKAO"))
                .andExpect(jsonPath("$.user.email").value("user@example.com"));
    }

    @Test
    @DisplayName("가입하면 신규 계정 지표가 하나 오르고 다시 로그인해도 오르지 않는다")
    void loginCountsAccountCreatedOnce() throws Exception {
        // given
        double before = meterRegistry.counter("fitset.account.created").count();

        // when
        login();
        login();

        // then
        assertThat(meterRegistry.counter("fitset.account.created").count()).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("가입하면 항목별 동의가 네 건 남는다")
    void loginLeavesConsents() throws Exception {
        // when
        UUID userId = UUID.fromString(JsonPath.read(login(), "$.user.id"));

        // then
        em.flush();
        em.clear();
        assertThat(em.createQuery("select c from UserConsent c where c.userId = :userId", UserConsent.class)
                        .setParameter("userId", userId)
                        .getResultList())
                .extracting(UserConsent::getType, UserConsent::isAgreed, UserConsent::getVersion)
                .containsExactlyInAnyOrder(
                        tuple(ConsentType.AGE_OVER_14, true, "2026-10-23"),
                        tuple(ConsentType.TERMS, true, "2026-10-23"),
                        tuple(ConsentType.SENSITIVE_HEALTH, true, "2026-10-23"),
                        tuple(ConsentType.ANALYTICS, false, "2026-10-23"));
    }

    @Test
    @DisplayName("이미 가입한 계정은 동의 없이 로그인된다")
    void loginAgainWithoutConsent() throws Exception {
        // given
        login();

        // when & then
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isNewUser").value(false))
                .andExpect(jsonPath("$.consentRequired").value(false));
    }

    @Test
    @DisplayName("필수값이 없으면 400 INVALID_REQUEST 를 응답한다")
    void loginWithoutRequiredFields() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"kakao"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("처음 보는 계정이 동의 없이 오면 403 CONSENT_REQUIRED 를 응답하고 계정을 만들지 않는다")
    void loginNewAccountWithoutConsent() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token"}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));

        assertThat(em.createQuery("select count(u) from SocialUser u", Long.class)
                        .getSingleResult())
                .isZero();
    }

    @Test
    @DisplayName("옛 버전에만 동의한 사용자면 로그인 응답의 consentRequired 가 true 다")
    void loginWithOutdatedConsent() throws Exception {
        // given
        UUID userId = UUID.fromString(JsonPath.read(login(), "$.user.id"));
        em.createQuery("delete from UserConsent c where c.userId = :userId")
                .setParameter("userId", userId)
                .executeUpdate();
        userConsentRepository.saveAll(ConsentFixture.consents(userId, ConsentFixture.allAgreed("2026-01-01")));

        // when & then
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentRequired").value(true));
    }

    @Test
    @DisplayName("프로필이 없으면 로그인 응답의 hasProfile 이 false 다")
    void loginWithoutProfile() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token","consent":{"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}}"""))
                .andExpect(jsonPath("$.hasProfile").value(false));
    }

    @Test
    @DisplayName("프로필이 있으면 로그인 응답의 hasProfile 이 true 다")
    void loginWithProfile() throws Exception {
        // given — 가입만 시켜 둔 뒤 프로필을 만들고 다시 로그인한다
        UUID userId = UUID.fromString(JsonPath.read(login(), "$.user.id"));
        userProfileRepository.save(UserProfileFixture.profile(userId));

        // when & then
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token","consent":{"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}}"""))
                .andExpect(jsonPath("$.isNewUser").value(false))
                .andExpect(jsonPath("$.hasProfile").value(true));
    }

    @Test
    @DisplayName("온보딩 중 이탈한 사용자는 isNewUser 가 false 여도 hasProfile 이 false 다")
    void loginAfterAbandonedOnboarding() throws Exception {
        // given — 가입만 하고 프로필은 만들지 않은 상태
        login();

        // when & then
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"provider":"kakao","providerToken":"social-token","consent":{"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}}"""))
                .andExpect(jsonPath("$.isNewUser").value(false))
                .andExpect(jsonPath("$.hasProfile").value(false));
    }

    @Test
    @DisplayName("유효한 refresh 토큰이면 200과 새 토큰을 응답한다")
    void refreshToken() throws Exception {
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

    @Test
    @DisplayName("유효한 access 토큰으로 로그아웃하면 204 를 응답한다")
    void logout() throws Exception {
        // given
        String accessToken = JsonPath.read(login(), "$.accessToken");

        // when & then
        mockMvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("로그아웃하면 등록한 푸시 토큰이 지워진다")
    void logoutRemovesPushTokens() throws Exception {
        // given
        String accessToken = JsonPath.read(login(), "$.accessToken");
        mockMvc.perform(put("/api/v1/users/me/push-tokens")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"fcm-token-1\"}"))
                .andExpect(status().isNoContent());

        // when
        mockMvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());

        // then
        em.flush();
        em.clear();
        assertThat(em.createQuery("select count(p) from PushToken p", Long.class)
                        .getSingleResult())
                .isZero();
    }

    @Test
    @DisplayName("토큰이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isUnauthorized());
    }
}
