package com.fitset.notification.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.fixture.notification.PushTokenPersister;
import com.fitset.notification.domain.PushToken;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class NotificationApiIntegrationTest extends ApiIntegrationTestSupport {

    private List<PushToken> pushTokens() {
        em.flush();
        em.clear();
        return em.createQuery("select p from PushToken p", PushToken.class).getResultList();
    }

    @Nested
    class 사용자는_기기의_푸시_토큰을_등록할_수_있다 {

        @Test
        void 등록하면_204이고_토큰이_사용자에게_저장된다() throws Exception {
            // given
            UUID me = UUID.randomUUID();

            // when
            mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"fcm-token-1\"}"))
                    .andExpect(status().isNoContent());

            // then
            assertThat(pushTokens())
                    .extracting(PushToken::getUserId, PushToken::getToken)
                    .containsExactly(tuple(me, "fcm-token-1"));
        }

        @Test
        void 같은_토큰을_다시_등록해도_한_건만_남는다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            PushTokenPersister.persistPushToken(em, me, "fcm-token-1");

            // when
            mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"fcm-token-1\"}"))
                    .andExpect(status().isNoContent());

            // then
            assertThat(pushTokens()).hasSize(1);
        }

        @Test
        void 다른_사용자에게_등록된_토큰이면_로그인_사용자로_옮겨진다() throws Exception {
            // given
            UUID previousUser = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            PushTokenPersister.persistPushToken(em, previousUser, "fcm-token-1");

            // when
            mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"fcm-token-1\"}"))
                    .andExpect(status().isNoContent());

            // then
            assertThat(pushTokens())
                    .extracting(PushToken::getUserId)
                    .containsExactly(me);
        }

        @Test
        void 한_사용자가_여러_기기의_토큰을_가질_수_있다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            PushTokenPersister.persistPushToken(em, me, "fcm-token-phone");

            // when
            mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"fcm-token-tablet\"}"))
                    .andExpect(status().isNoContent());

            // then
            assertThat(pushTokens())
                    .extracting(PushToken::getToken)
                    .containsExactlyInAnyOrder("fcm-token-phone", "fcm-token-tablet");
        }

        @Test
        void 토큰이_비어_있으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/push-tokens")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\" \"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }
}
