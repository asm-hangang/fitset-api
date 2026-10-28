package com.fitset.api.notification.push;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.notification.NotificationFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PushMessageTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID actorId = UUID.randomUUID();
    private final UserProfile actor = UserProfileFixture.profile(actorId, "이주한");

    @Nested
    class 푸시_문구는_알림_종류마다_다르다 {

        @Test
        void 응원은_피드_제목을_본문에_담는다() {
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
        void 댓글은_댓글_내용을_본문에_담는다() {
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
        void 댓글_좋아요는_좋아한_댓글_내용을_본문에_담는다() {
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
        void 팔로우는_프로필로_안내한다() {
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
    class 푸시_데이터로_눌렀을_때_이동할_곳을_알려_준다 {

        @Test
        void 알림_식별자와_종류_반응한_사람과_있는_대상만_담는다() {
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
        void 피드_알림은_운동_기록_식별자도_담는다() {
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
