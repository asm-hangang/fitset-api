package com.fitset.core.notification.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.NotificationType;
import com.fitset.core.notification.domain.PushToken;
import com.fitset.core.notification.event.NotificationCreatedEvent;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

@RecordApplicationEvents
@DisplayName("푸시 토큰 관련 기능")
class PushTokenAcceptanceTest extends AcceptanceTestSupport {

    private List<PushToken> pushTokens() {
        em.flush();
        em.clear();
        return em.createQuery("select p from PushToken p", PushToken.class).getResultList();
    }

    @Test
    @DisplayName("푸시 토큰을 등록하면 204 이고 토큰이 사용자에게 저장된다")
    void registerPushToken() throws Exception {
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
    @DisplayName("같은 토큰을 다시 등록해도 한 건만 남는다")
    void registerSameTokenTwice() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        pushTokenRepository.save(new PushToken(me, "fcm-token-1"));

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
    @DisplayName("다른 사용자에게 등록된 토큰이면 로그인 사용자로 옮겨진다")
    void registerTokenOfOtherUser() throws Exception {
        // given
        UUID previousUser = UUID.randomUUID();
        UUID me = UUID.randomUUID();
        pushTokenRepository.save(new PushToken(previousUser, "fcm-token-1"));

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
    @DisplayName("한 사용자가 여러 기기의 토큰을 가질 수 있다")
    void registerTokensOfMultipleDevices() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        pushTokenRepository.save(new PushToken(me, "fcm-token-phone"));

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
    @DisplayName("토큰이 비어 있으면 400 INVALID_REQUEST 를 응답한다")
    void registerBlankToken() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/push-tokens")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("내 피드에 응원하면 작성자에게 갈 알림이 푸시 발송 대상으로 발행된다")
    void publishNotificationOnFeedLike(ApplicationEvents events) throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(actor, "이주한"));
        UUID feedId = saveBenchFeed(owner);

        // when
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(actor)))
                .andExpect(status().isNoContent());

        // then
        assertThat(events.stream(NotificationCreatedEvent.class).map(NotificationCreatedEvent::notification))
                .extracting(Notification::getRecipientId, Notification::getActorId, Notification::getType)
                .containsExactly(tuple(owner, actor, NotificationType.FEED_LIKE));
    }

    @Test
    @DisplayName("내 피드에 내가 응원하면 알림이 발행되지 않는다")
    void noPublishWhenLikingOwnFeed(ApplicationEvents events) throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        UUID feedId = saveBenchFeed(owner);

        // when
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isNoContent());

        // then
        assertThat(events.stream(NotificationCreatedEvent.class).map(NotificationCreatedEvent::notification))
                .isEmpty();
    }
}
