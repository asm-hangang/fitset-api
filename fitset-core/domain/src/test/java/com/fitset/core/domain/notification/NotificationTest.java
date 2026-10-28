package com.fitset.core.domain.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.follow.Follow;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NotificationTest {

    @Nested
    class 알림은_반응을_받은_사람에게_간다 {

        @Test
        void 응원은_피드_작성자에게_간다() {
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
        void 댓글은_피드_작성자에게_댓글_작성자가_보낸다() {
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
        void 댓글_좋아요는_댓글_작성자에게_간다() {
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
        void 팔로우는_팔로우된_사람에게_간다() {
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
        void 내_피드에_내가_반응하면_자기_반응이다() {
            // given
            UUID owner = UUID.randomUUID();

            // when
            Notification notification = Notification.feedLike(FeedFixture.benchFeed(owner), owner);

            // then
            assertThat(notification.isSelfAction()).isTrue();
        }
    }

    @Nested
    class 사용자는_받은_알림을_읽음으로_바꿀_수_있다 {

        @Test
        void 읽으면_읽은_시각이_남는다() {
            // given
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));
            Instant now = Instant.parse("2026-09-24T10:00:00Z");

            // when
            notification.read(now);

            // then
            assertThat(notification.isRead()).isTrue();
            assertThat(notification.getReadAt()).isEqualTo(now);
        }

        @Test
        void 이미_읽었으면_처음_읽은_시각을_지킨다() {
            // given
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));
            Instant first = Instant.parse("2026-09-24T10:00:00Z");
            notification.read(first);

            // when
            notification.read(first.plusSeconds(60));

            // then
            assertThat(notification.getReadAt()).isEqualTo(first);
        }

        @Test
        void 읽기_전엔_안_읽은_알림이다() {
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));

            assertThat(notification.isRead()).isFalse();
        }

        @Test
        void 받는_사람이면_통과한다() {
            UUID followeeId = UUID.randomUUID();
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), followeeId));

            assertThatCode(() -> notification.verifyRecipient(followeeId)).doesNotThrowAnyException();
        }

        @Test
        void 받는_사람이_아니면_NOTIFICATION_FORBIDDEN_예외() {
            Notification notification = Notification.follow(new Follow(UUID.randomUUID(), UUID.randomUUID()));

            assertThatThrownBy(() -> notification.verifyRecipient(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_FORBIDDEN);
        }
    }
}
