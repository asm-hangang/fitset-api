package com.fitset.core.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.fixture.user.UserFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@DisplayName("동의 관련 기능")
class ConsentAcceptanceTest extends AcceptanceTestSupport {

    private static final String ALL_AGREED = """
            {"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":true}""";
    private static final String ANALYTICS_OFF = """
            {"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}""";

    private UUID me;

    @BeforeEach
    void setUpUser() {
        me = userRepository.save(UserFixture.userEntity()).getId();
    }

    @Test
    @DisplayName("동의 기록이 없으면 모두 거짓이고 재동의가 필요하다")
    void getConsentsWhenEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("2026-10-23"))
                .andExpect(jsonPath("$.consentRequired").value(true))
                .andExpect(jsonPath("$.ageOver14").value(false))
                .andExpect(jsonPath("$.terms").value(false))
                .andExpect(jsonPath("$.sensitiveHealth").value(false))
                .andExpect(jsonPath("$.analytics").value(false));
    }

    @Test
    @DisplayName("현재 버전에 동의했으면 항목별 최신 동의를 준다")
    void getConsents() throws Exception {
        // given
        userConsentRepository.saveAll(ConsentFixture.consents(me, ConsentFixture.requiredOnly()));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentRequired").value(false))
                .andExpect(jsonPath("$.ageOver14").value(true))
                .andExpect(jsonPath("$.terms").value(true))
                .andExpect(jsonPath("$.sensitiveHealth").value(true))
                .andExpect(jsonPath("$.analytics").value(false));
    }

    @Test
    @DisplayName("옛 버전에만 동의했으면 재동의가 필요하다")
    void getConsentsWithOutdatedVersion() throws Exception {
        // given
        userConsentRepository.saveAll(ConsentFixture.consents(me, ConsentFixture.allAgreed("2026-01-01")));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentRequired").value(true))
                .andExpect(jsonPath("$.terms").value(true));
    }

    @Test
    @DisplayName("토큰이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/consents"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("선택 항목을 끄면 204 이고 그 항목만 이력에 더해진다")
    void updateConsentsTurningOffOptional() throws Exception {
        // given
        userConsentRepository.saveAll(ConsentFixture.consents(me, ConsentFixture.allAgreed()));

        // when
        mockMvc.perform(put("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ANALYTICS_OFF))
                .andExpect(status().isNoContent());

        // then
        assertThat(consentCount()).isEqualTo(5);
        mockMvc.perform(get("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.analytics").value(false))
                .andExpect(jsonPath("$.terms").value(true));
    }

    @Test
    @DisplayName("옛 버전에 동의한 사용자가 다시 동의하면 재동의가 필요하지 않다")
    void updateConsentsToCurrentVersion() throws Exception {
        // given
        userConsentRepository.saveAll(ConsentFixture.consents(me, ConsentFixture.allAgreed("2026-01-01")));

        // when
        mockMvc.perform(put("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ALL_AGREED))
                .andExpect(status().isNoContent());

        // then
        assertThat(consentCount()).isEqualTo(8);
        mockMvc.perform(get("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.consentRequired").value(false));
    }

    @Test
    @DisplayName("항목이 빠지면 400 INVALID_REQUEST 를 응답한다")
    void updateConsentsWithMissingItem() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/consents")
                        .header("Authorization", bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    private long consentCount() {
        em.flush();
        em.clear();
        return em.createQuery("select count(c) from UserConsent c where c.userId = :userId", Long.class)
                .setParameter("userId", me)
                .getSingleResult();
    }
}
