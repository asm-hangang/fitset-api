package com.fitset.domain.notification.push;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.notification.Notification;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("푸시 메시지")
class PushMessageTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID actorId = UUID.randomUUID();
    private final UserProfile actor = UserProfileFixture.profile(actorId, "이주한");

    @Nested
    @DisplayName("문구를 만들 때")
    class TitleAndBody {

        @Test
        @DisplayName("응원은 피드 제목을 본문에 담는다")
        void feedLikeBodyHasFeedTitle() {
            // given
            Feed feed = FeedFixture.benchFeed(owner);
            Notification notification = NotificationFixture.withId(Notification.feedLike(feed, actorId));

            // when
            PushMessage message = PushMessage.of(notification, actor, null, FeedFixture.BENCH_FEED_TITLE, null);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 응원했어요");
            assertThat(message.body()).isEqualTo(FeedFixture.BENCH_FEED_TITLE + " 기록에 응원을 보냈어요");
        }

        @Test
        @DisplayName("댓글은 댓글 내용을 본문에 담는다")
        void commentBodyHasCommentContent() {
            // given
            Feed feed = FeedFixture.benchFeed(owner);
            FeedComment comment = new FeedComment(UUID.randomUUID(), actorId, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.comment(feed, comment));

            // when
            PushMessage message = PushMessage.of(notification, actor, null, null, comment);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 댓글을 남겼어요");
            assertThat(message.body()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        @DisplayName("댓글 좋아요는 좋아한 댓글 내용을 본문에 담는다")
        void commentLikeBodyHasLikedComment() {
            // given
            FeedComment comment = new FeedComment(UUID.randomUUID(), owner, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.commentLike(comment, actorId));

            // when
            PushMessage message = PushMessage.of(notification, actor, null, null, comment);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 내 댓글을 좋아해요");
            assertThat(message.body()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        @DisplayName("팔로우는 프로필로 안내한다")
        void followGuidesToProfile() {
            // given
            Notification notification = NotificationFixture.withId(Notification.follow(new Follow(actorId, owner)));

            // when
            PushMessage message = PushMessage.of(notification, actor, null, null, null);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 나를 팔로우했어요");
            assertThat(message.body()).isEqualTo("프로필을 둘러보세요");
        }
    }

    @Nested
    @DisplayName("데이터를 만들 때")
    class Data {

        @Test
        @DisplayName("알림 식별자와 종류, 반응한 사람과 있는 대상만 담는다")
        void containsIdTypeActorAndPresentTargets() {
            // given
            UUID feedId = UUID.randomUUID();
            FeedComment comment = new FeedComment(feedId, owner, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.commentLike(comment, actorId));

            // when
            PushMessage message = PushMessage.of(notification, actor, null, null, comment);

            // then
            assertThat(message.data())
                    .containsEntry("notificationId", notification.getId().toString())
                    .containsEntry("type", "COMMENT_LIKE")
                    .containsEntry("actorId", actorId.toString())
                    .containsEntry("feedId", feedId.toString())
                    .doesNotContainKey("commentId");
        }

        @Test
        @DisplayName("피드 알림은 운동 기록 식별자도 담는다")
        void feedNotificationContainsWorkoutId() {
            // given
            Feed feed = FeedFixture.benchFeed(owner);
            Notification notification = NotificationFixture.withId(Notification.feedLike(feed, actorId));
            UUID workoutId = UUID.randomUUID();

            // when
            PushMessage message = PushMessage.of(notification, actor, workoutId, FeedFixture.BENCH_FEED_TITLE, null);

            // then
            assertThat(message.data()).containsEntry("workoutId", workoutId.toString());
        }
    }
}
