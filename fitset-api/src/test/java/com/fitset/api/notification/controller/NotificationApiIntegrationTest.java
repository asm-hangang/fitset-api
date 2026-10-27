package com.fitset.api.notification.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.social.FeedPersister;
import com.fitset.core.domain.fixture.notification.NotificationPersister;
import com.fitset.core.domain.fixture.notification.PushTokenPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.notification.PushToken;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

@RecordApplicationEvents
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

    @Nested
    class 사용자는_내가_받은_알림_목록을_볼_수_있다 {

        @Test
        void 내_피드에_응원하면_작성자에게_FEED_LIKE_알림이_간다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner, "김진호");
            UserPersister.persistProfile(em, actor, "이주한");
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(actor)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].type").value("FEED_LIKE"))
                    .andExpect(jsonPath("$.items[0].actor.userId").value(actor.toString()))
                    .andExpect(jsonPath("$.items[0].actor.nickname").value("이주한"))
                    .andExpect(jsonPath("$.items[0].feedId").value(feedId.toString()))
                    .andExpect(jsonPath("$.items[0].workoutId").value(em.find(Feed.class, feedId).getWorkoutId().toString()))
                    .andExpect(jsonPath("$.items[0].feedTitle").value(FeedFixture.BENCH_FEED_TITLE))
                    .andExpect(jsonPath("$.items[0].commentId").isEmpty())
                    .andExpect(jsonPath("$.items[0].read").value(false))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 댓글을_달면_작성자에게_COMMENT_알림이_댓글_내용과_함께_간다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, actor);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(actor))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"무게 많이 올랐네요\"}"))
                    .andExpect(status().isCreated());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(jsonPath("$.items[0].type").value("COMMENT"))
                    .andExpect(jsonPath("$.items[0].commentContent").value("무게 많이 올랐네요"));
        }

        @Test
        void 댓글에_좋아요하면_댓글_작성자에게_COMMENT_LIKE_알림이_간다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, commenter);
            UserPersister.persistProfile(em, actor);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            UUID commentId = FeedPersister.persistComment(em, feedId, commenter);

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(actor)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].type").value("COMMENT_LIKE"))
                    .andExpect(jsonPath("$.items[0].commentId").value(commentId.toString()))
                    .andExpect(jsonPath("$.items[0].commentContent").value(FeedFixture.COMMENT_CONTENT));
        }

        @Test
        void 팔로우하면_상대에게_FOLLOW_알림이_간다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target);

            // when
            mockMvc.perform(post("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(target)))
                    .andExpect(jsonPath("$.items[0].type").value("FOLLOW"))
                    .andExpect(jsonPath("$.items[0].actor.userId").value(me.toString()))
                    .andExpect(jsonPath("$.items[0].feedId").isEmpty());
        }

        @Test
        void 내_피드에_내가_응원하면_알림이_없다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 운동_기록을_지우면_그_피드의_알림도_지워진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, actor);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                    .header(HttpHeaders.AUTHORIZATION, bearer(actor)));

            // when
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", em.find(Feed.class, feedId).getWorkoutId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 타인_댓글이_달린_운동_기록을_지우면_댓글_알림도_함께_지워진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, actor);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            UUID commentId = FeedPersister.persistComment(em, feedId, actor);
            em.persist(Notification.comment(
                    em.find(Feed.class, feedId),
                    em.find(FeedComment.class, commentId)));
            em.flush();
            em.clear();

            // when
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", em.find(Feed.class, feedId).getWorkoutId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());
            em.flush();

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 댓글을_지우면_그_댓글의_알림도_지워진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, actor);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            UUID commentId = FeedPersister.persistComment(em, feedId, actor);
            em.persist(Notification.comment(
                    em.find(Feed.class, feedId),
                    em.find(FeedComment.class, commentId)));
            em.flush();
            em.clear();

            // when
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(actor)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }
    }

    @Nested
    class 사용자는_알림을_읽음으로_바꿀_수_있다 {

        @Test
        void 한_건을_읽으면_204이고_안_읽은_개수가_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, actor);
            UUID notificationId = NotificationPersister.persistFollowNotification(em, me, actor);
            NotificationPersister.persistFollowNotification(em, me, actor);

            // when
            mockMvc.perform(patch("/api/v1/notifications/{notificationId}", notificationId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"read\":true}"))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications/unread-count")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(1));
        }

        @Test
        void 모두_읽으면_안_읽은_개수가_0이다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, actor);
            NotificationPersister.persistFollowNotification(em, me, actor);
            NotificationPersister.persistFollowNotification(em, me, actor);

            // when
            mockMvc.perform(patch("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"read\":true}"))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/notifications/unread-count")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.count").value(0));
            mockMvc.perform(get("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.items[0].read").value(true))
                    .andExpect(jsonPath("$.items[1].read").value(true));
        }

        @Test
        void 남의_알림이면_403_NOTIFICATION_FORBIDDEN() throws Exception {
            UUID notificationId = NotificationPersister.persistFollowNotification(
                    em, UUID.randomUUID(), UUID.randomUUID());

            mockMvc.perform(patch("/api/v1/notifications/{notificationId}", notificationId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"read\":true}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("NOTIFICATION_FORBIDDEN"));
        }

        @Test
        void 없는_알림이면_404_NOTIFICATION_NOT_FOUND() throws Exception {
            mockMvc.perform(patch("/api/v1/notifications/{notificationId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"read\":true}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOTIFICATION_NOT_FOUND"));
        }

        @Test
        void read가_true가_아니면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(patch("/api/v1/notifications")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"read\":false}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 알림이_쌓이면_푸시_발송_대상으로_발행된다 {

        @Test
        void 내_피드에_응원하면_작성자에게_갈_알림이_발행된다(ApplicationEvents events) throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            UserPersister.persistProfile(em, owner, "김진호");
            UserPersister.persistProfile(em, actor, "이주한");
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(actor)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(events.stream(Notification.class))
                    .extracting(Notification::getRecipientId, Notification::getActorId, Notification::getType)
                    .containsExactly(tuple(owner, actor, NotificationType.FEED_LIKE));
        }

        @Test
        void 내_피드에_내가_응원하면_발행되지_않는다(ApplicationEvents events) throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(events.stream(Notification.class)).isEmpty();
        }
    }
}
