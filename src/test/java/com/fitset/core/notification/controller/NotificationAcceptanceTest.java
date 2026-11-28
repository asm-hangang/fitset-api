package com.fitset.core.notification.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("알림 관련 기능")
class NotificationAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("내 피드에 응원하면 작성자에게 FEED_LIKE 알림이 간다")
    void notifyFeedLike() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(actor, "이주한"));
        UUID feedId = saveBenchFeed(owner);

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
    @DisplayName("댓글을 달면 작성자에게 COMMENT 알림이 댓글 내용과 함께 간다")
    void notifyComment() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(actor));
        UUID feedId = saveBenchFeed(owner);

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
    @DisplayName("댓글에 좋아요하면 댓글 작성자에게 COMMENT_LIKE 알림이 간다")
    void notifyCommentLike() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID commenter = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(commenter));
        userProfileRepository.save(UserProfileFixture.profile(actor));
        UUID feedId = saveBenchFeed(owner);
        UUID commentId = feedCommentRepository.save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT)).getId();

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
    @DisplayName("팔로우하면 상대에게 FOLLOW 알림이 간다")
    void notifyFollow() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target));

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
    @DisplayName("내 피드에 내가 응원하면 알림이 없다")
    void noNotificationWhenLikingOwnFeed() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        UUID feedId = saveBenchFeed(owner);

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
    @DisplayName("운동 기록을 지우면 그 피드의 알림도 지워진다")
    void deleteWorkoutRemovesNotifications() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(actor));
        UUID feedId = saveBenchFeed(owner);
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
    @DisplayName("타인 댓글이 달린 운동 기록을 지우면 댓글 알림도 함께 지워진다")
    void deleteWorkoutRemovesCommentNotifications() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(actor));
        UUID feedId = saveBenchFeed(owner);
        UUID commentId = feedCommentRepository.save(new FeedComment(feedId, actor, FeedFixture.COMMENT_CONTENT)).getId();
        notificationRepository.save(Notification.comment(
                feedRepository.getById(feedId),
                feedCommentRepository.getById(commentId)));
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
    @DisplayName("댓글을 지우면 그 댓글의 알림도 지워진다")
    void deleteCommentRemovesNotifications() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(actor));
        UUID feedId = saveBenchFeed(owner);
        UUID commentId = feedCommentRepository.save(new FeedComment(feedId, actor, FeedFixture.COMMENT_CONTENT)).getId();
        notificationRepository.save(Notification.comment(
                feedRepository.getById(feedId),
                feedCommentRepository.getById(commentId)));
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

    @Test
    @DisplayName("알림 한 건을 읽으면 204 이고 안 읽은 개수가 준다")
    void readNotification() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(actor));
        UUID notificationId = notificationRepository.save(Notification.follow(new Follow(actor, me))).getId();
        notificationRepository.save(Notification.follow(new Follow(actor, me)));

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
    @DisplayName("알림을 모두 읽으면 안 읽은 개수가 0 이다")
    void readAllNotifications() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(actor));
        notificationRepository.save(Notification.follow(new Follow(actor, me)));
        notificationRepository.save(Notification.follow(new Follow(actor, me)));

        // when
        mockMvc.perform(patch("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"read\":true}"))
                .andExpect(status().isNoContent());
        em.flush();
        em.clear();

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
    @DisplayName("read 가 true 가 아니면 400 INVALID_REQUEST 를 응답한다")
    void readAllWithReadFalse() throws Exception {
        mockMvc.perform(patch("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"read\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
