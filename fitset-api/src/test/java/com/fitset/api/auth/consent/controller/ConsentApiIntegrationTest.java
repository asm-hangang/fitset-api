package com.fitset.api.auth.consent.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.fixture.user.UserFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ConsentApiIntegrationTest extends ApiIntegrationTestSupport {

    private static final String ALL_AGREED = """
            {"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":true}""";
    private static final String ANALYTICS_OFF = """
            {"version":"2026-10-23","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":false}""";

    private UUID me;

    @BeforeEach
    void setUpUser() {
        me = userRepository.save(UserFixture.userEntity()).getId();
    }

    @Nested
    class 사용자는_동의_상태를_조회할_수_있다 {

        @Test
        void 동의_기록이_없으면_모두_거짓이고_재동의가_필요하다() throws Exception {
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
        void 현재_버전에_동의했으면_항목별_최신_동의를_준다() throws Exception {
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
        void 옛_버전에만_동의했으면_재동의가_필요하다() throws Exception {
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
        void 토큰이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/consents"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    class 사용자는_동의를_변경할_수_있다 {

        @Test
        void 선택_항목을_끄면_204이고_그_항목만_이력에_더해진다() throws Exception {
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
        void 옛_버전에_동의한_사용자가_다시_동의하면_재동의가_필요하지_않다() throws Exception {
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
        void 필수_항목을_거부하면_403_CONSENT_REQUIRED() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/consents")
                            .header("Authorization", bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"version":"2026-10-23","ageOver14":true,"terms":false,"sensitiveHealth":true,"analytics":true}"""))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));

            assertThat(consentCount()).isZero();
        }

        @Test
        void 버전이_현재와_다르면_409_CONSENT_VERSION_OUTDATED() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/consents")
                            .header("Authorization", bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"version":"2026-01-01","ageOver14":true,"terms":true,"sensitiveHealth":true,"analytics":true}"""))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CONSENT_VERSION_OUTDATED"));
        }

        @Test
        void 항목이_빠지면_400_INVALID_REQUEST() throws Exception {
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
}
