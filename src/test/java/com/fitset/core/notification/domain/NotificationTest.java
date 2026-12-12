package com.fitset.core.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.Follow;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("알림")
class NotificationTest {

    @Nested
    @DisplayName("알림을 만들 때")
    class Create {

        @Test
        @DisplayName("응원은 피드 작성자에게 간다")
        void feedLikeGoesToFeedAuthor() {
            // given
            UUID owner = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(owner);

            // when
            Notification notification = Notification.feedLike(feed, actor);

            // then
            assertThat(notification.getRecipientId()).isEqualTo(owner);
            assertThat(notification.getActorId()).isEqualTo(actor);
            assertThat(notification.getType()).isEqualTo(NotificationType.FEED_LIKE);
        }

        @Test
        @DisplayName("댓글은 피드 작성자에게 댓글 작성자가 보낸다")
        void commentGoesToFeedAuthorFromCommenter() {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(owner);
            FeedComment comment = new FeedComment(UUID.randomUUID(), commenter, FeedFixture.COMMENT_CONTENT);

            // when
            Notification notification = Notification.comment(feed, comment);

            // then
            assertThat(notification.getRecipientId()).isEqualTo(owner);
            assertThat(notification.getActorId()).isEqualTo(commenter);
            assertThat(notification.getType()).isEqualTo(NotificationType.COMMENT);
        }

        @Test
        @DisplayName("댓글 좋아요는 댓글 작성자에게 간다")
        void commentLikeGoesToCommenter() {
            // given
            UUID feedId = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            UUID actor = UUID.randomUUID();
            FeedComment comment = new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT);

            // when
            Notification notification = Notification.commentLike(comment, actor);

            // then
            assertThat(notification.getRecipientId()).isEqualTo(commenter);
            assertThat(notification.getActorId()).isEqualTo(actor);
            assertThat(notification.getFeedId()).isEqualTo(feedId);
            assertThat(notification.getType()).isEqualTo(NotificationType.COMMENT_LIKE);
        }

        @Test
        @DisplayName("팔로우는 팔로우된 사람에게 간다")
        void followGoesToFollowee() {
            // given
            UUID follower = UUID.randomUUID();
            UUID followee = UUID.randomUUID();

            // when
            Notification notification = Notification.follow(new Follow(follower, followee));

            // then
            assertThat(notification.getRecipientId()).isEqualTo(followee);
            assertThat(notification.getActorId()).isEqualTo(follower);
            assertThat(notification.getFeedId()).isNull();
            assertThat(notification.getType()).isEqualTo(NotificationType.FOLLOW);
        }

        @Test
        @DisplayName("내 피드에 내가 반응하면 자기 반응이다")
        void selfActionWhenReactingToOwnFeed() {
            // given
            UUID owner = UUID.randomUUID();

            // when
            Notification notification = Notification.feedLike(FeedFixture.benchFeed(owner), owner);

            // then
            assertThat(notification.isSelfAction()).isTrue();
        }
    }

    @Nested
    @DisplayName("알림을 읽을 때")
    class Read {

        @Test
        @DisplayName("읽으면 읽은 시각이 남는다")
        void recordsReadAt() {
            // given
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));
            Instant now = Instant.parse("2026-09-24T10:00:00Z");

            // when
            notification.readBy(notification.getRecipientId(), now);

            // then
            assertThat(notification.isRead()).isTrue();
            assertThat(notification.getReadAt()).isEqualTo(now);
        }

        @Test
        @DisplayName("이미 읽었으면 처음 읽은 시각을 지킨다")
        void keepsFirstReadAt() {
            // given
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));
            Instant first = Instant.parse("2026-09-24T10:00:00Z");
            notification.readBy(notification.getRecipientId(), first);

            // when
            notification.readBy(notification.getRecipientId(), first.plusSeconds(60));

            // then
            assertThat(notification.getReadAt()).isEqualTo(first);
        }

        @Test
        @DisplayName("읽기 전엔 안 읽은 알림이다")
        void unreadBeforeRead() {
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));

            assertThat(notification.isRead()).isFalse();
        }

        @Test
        @DisplayName("받는 사람이면 통과한다")
        void passesWhenRecipient() {
            UUID followeeId = UUID.randomUUID();
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), followeeId));

            assertThatCode(() -> notification.readBy(followeeId, Instant.EPOCH)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("받는 사람이 아니면 NOTIFICATION_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotRecipient() {
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));

            assertThatThrownBy(() -> notification.readBy(UUID.randomUUID(), Instant.EPOCH))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_FORBIDDEN);
            assertThat(notification.getReadAt()).isNull();
        }
    }
}
