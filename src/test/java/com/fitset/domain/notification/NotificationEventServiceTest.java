package com.fitset.domain.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.domain.social.comment.CommentCreatedEvent;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.CommentLikedEvent;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedLikedEvent;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("알림 이벤트 서비스")
class NotificationEventServiceTest {

    @Mock NotificationRepository notificationRepository;
    @Mock PushTokenRepository pushTokenRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks NotificationEventService notificationEventService;

    private final UUID author = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    private Notification savedNotification() {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        verify(eventPublisher).publishEvent(new NotificationCreatedEvent(captor.getValue()));

        return captor.getValue();
    }

    @Nested
    @DisplayName("댓글이 달렸을 때")
    class NotifyCommentCreated {

        private final Feed feed = FeedFixture.benchFeed(author);

        private FeedComment commentBy(UUID userId) {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), userId, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            return comment;
        }

        @Test
        @DisplayName("다른 사용자의 댓글이면 작성자 앞으로 댓글 알림을 저장한다")
        void savesCommentNotificationForAuthor() {
            FeedComment comment = commentBy(actor);

            notificationEventService.notifyCommentCreated(new CommentCreatedEvent(feed, comment));

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        @DisplayName("자기 피드에 자기가 단 댓글이면 알림을 만들지 않는다")
        void skipsWhenSelfComment() {
            FeedComment comment = commentBy(author);

            notificationEventService.notifyCommentCreated(new CommentCreatedEvent(feed, comment));

            verify(notificationRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("댓글에 좋아요가 눌렸을 때")
    class NotifyCommentLiked {

        private final UUID feedId = UUID.randomUUID();
        private final FeedComment comment = new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT);

        @Test
        @DisplayName("다른 사용자가 누르면 댓글 작성자 앞으로 댓글 좋아요 알림을 저장한다")
        void savesCommentLikeNotificationForCommenter() {
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            notificationEventService.notifyCommentLiked(new CommentLikedEvent(comment, actor));

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feedId);
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        @DisplayName("자기 댓글에 자기가 누르면 알림을 만들지 않는다")
        void skipsWhenSelfCommentLike() {
            notificationEventService.notifyCommentLiked(new CommentLikedEvent(comment, author));

            verify(notificationRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("피드에 좋아요가 눌렸을 때")
    class NotifyFeedLiked {

        private final Feed feed = FeedFixture.benchFeed(author);

        @Test
        @DisplayName("다른 사용자가 누르면 작성자 앞으로 피드 좋아요 알림을 저장한다")
        void savesFeedLikeNotificationForAuthor() {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

            notificationEventService.notifyFeedLiked(new FeedLikedEvent(feed, actor));

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.FEED_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isNull();
        }

        @Test
        @DisplayName("자기 피드에 자기가 누르면 알림을 만들지 않는다")
        void skipsWhenSelfFeedLike() {
            notificationEventService.notifyFeedLiked(new FeedLikedEvent(feed, author));

            verify(notificationRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("팔로우됐을 때")
    class NotifyFollowed {

        @Test
        @DisplayName("팔로우당한 사용자 앞으로 팔로워를 행위자로 한 팔로우 알림을 저장한다")
        void savesFollowNotificationForFollowee() {
            notificationEventService.notifyFollowed(new FollowedEvent(new Follow(actor, author)));

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.FOLLOW);
            assertThat(saved.getFeedId()).isNull();
            assertThat(saved.getCommentId()).isNull();
        }
    }

    @Nested
    @DisplayName("다른 곳의 삭제 이벤트를 받을 때")
    class DeleteOnEvents {

        private final UUID id = UUID.randomUUID();

        @Test
        @DisplayName("피드가 지워지면 그 피드의 알림을 지운다")
        void deletesNotificationsOfFeed() {
            notificationEventService.deleteFeedNotifications(new FeedDeletingEvent(id));

            verify(notificationRepository).deleteAllByFeedId(id);
        }

        @Test
        @DisplayName("댓글이 지워지면 그 댓글의 알림을 지운다")
        void deletesNotificationsOfComment() {
            notificationEventService.deleteCommentNotifications(new CommentDeletingEvent(id));

            verify(notificationRepository).deleteAllByCommentId(id);
        }

        @Test
        @DisplayName("로그아웃하면 푸시 토큰을 모두 지운다")
        void deletesPushTokensOnLogout() {
            notificationEventService.deletePushTokens(new UserLoggedOutEvent(id));

            verify(pushTokenRepository).deleteAllByUserId(id);
        }

        @Test
        @DisplayName("탈퇴하면 관련 알림과 푸시 토큰을 모두 지운다")
        void deletesAllOnWithdrawal() {
            notificationEventService.deleteAllOf(new UserWithdrawnEvent(id));

            verify(notificationRepository).deleteAllInvolvingUser(id);
            verify(pushTokenRepository).deleteAllByUserId(id);
        }
    }
}
