package com.fitset.core.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.user.domain.UserProfile;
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
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(owner));
            Notification notification = NotificationFixture.withId(Notification.feedLike(feed, actorId));

            // when
            PushMessage message = PushMessage.createIfPresent(notification, actor, feed, null);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 응원했어요");
            assertThat(message.body()).isEqualTo(FeedFixture.BENCH_FEED_TITLE + " 기록에 응원을 보냈어요");
        }

        @Test
        @DisplayName("댓글은 댓글 내용을 본문에 담는다")
        void commentBodyHasCommentContent() {
            // given
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(owner));
            FeedComment comment = new FeedComment(feed.getId(), actorId, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.comment(feed, comment));

            // when
            PushMessage message = PushMessage.createIfPresent(notification, actor, feed, comment);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 댓글을 남겼어요");
            assertThat(message.body()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        @DisplayName("댓글 좋아요는 좋아한 댓글 내용을 본문에 담는다")
        void commentLikeBodyHasLikedComment() {
            // given
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(owner));
            FeedComment comment = new FeedComment(feed.getId(), owner, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.commentLike(comment, actorId));

            // when
            PushMessage message = PushMessage.createIfPresent(notification, actor, feed, comment);

            // then
            assertThat(message.title()).isEqualTo("이주한님이 내 댓글을 좋아해요");
            assertThat(message.body()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        @DisplayName("좋아요를 받은 댓글이나 해당 피드가 삭제되면 메시지를 만들지 않는다")
        void skipsMissingCommentLikeTarget() {
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(owner));
            FeedComment comment = new FeedComment(feed.getId(), owner, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.commentLike(comment, actorId));

            assertThat(PushMessage.createIfPresent(notification, actor, feed, null))
                    .isNull();
            assertThat(PushMessage.createIfPresent(notification, actor, null, comment))
                    .isNull();
        }

        @Test
        @DisplayName("팔로우는 프로필로 안내한다")
        void followGuidesToProfile() {
            // given
            Notification notification = NotificationFixture.withId(Notification.follow(new Follow(actorId, owner)));

            // when
            PushMessage message = PushMessage.createIfPresent(notification, actor, null, null);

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
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(owner));
            UUID feedId = feed.getId();
            FeedComment comment = new FeedComment(feedId, owner, FeedFixture.COMMENT_CONTENT);
            Notification notification = NotificationFixture.withId(Notification.commentLike(comment, actorId));

            // when
            PushMessage message = PushMessage.createIfPresent(notification, actor, feed, comment);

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
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(owner));
            Notification notification = NotificationFixture.withId(Notification.feedLike(feed, actorId));
            UUID workoutId = feed.getWorkoutId();

            // when
            PushMessage message = PushMessage.createIfPresent(notification, actor, feed, null);

            // then
            assertThat(message.data()).containsEntry("workoutId", workoutId.toString());
        }
    }
}
