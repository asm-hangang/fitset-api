package com.fitset.api.notification.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikedEvent;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowedEvent;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class NotificationEventServiceTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks NotificationEventService notificationEventService;

    private final UUID author = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    private Notification 저장된_알림() {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        return captor.getValue();
    }

    @Nested
    class 피드_작성자는_댓글이_달리면_알림을_받는다 {

        private final Feed feed = FeedFixture.benchFeed(author);

        private FeedComment 댓글(UUID userId) {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), userId, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            return comment;
        }

        @Test
        void 다른_사용자의_댓글이면_작성자_앞으로_댓글_알림을_저장한다() {
            FeedComment comment = 댓글(actor);

            notificationEventService.notifyCommentCreated(new CommentCreatedEvent(feed, comment));

            Notification saved = 저장된_알림();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        void 자기_피드에_자기가_단_댓글이면_알림을_만들지_않는다() {
            FeedComment comment = 댓글(author);

            notificationEventService.notifyCommentCreated(new CommentCreatedEvent(feed, comment));

            verify(notificationRepository, never()).save(any());
        }
    }

    @Nested
    class 댓글_작성자는_댓글에_좋아요가_눌리면_알림을_받는다 {

        private final UUID feedId = UUID.randomUUID();
        private final FeedComment comment = new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT);

        @Test
        void 다른_사용자가_누르면_댓글_작성자_앞으로_댓글_좋아요_알림을_저장한다() {
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            notificationEventService.notifyCommentLiked(new CommentLikedEvent(comment, actor));

            Notification saved = 저장된_알림();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feedId);
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        void 자기_댓글에_자기가_누르면_알림을_만들지_않는다() {
            notificationEventService.notifyCommentLiked(new CommentLikedEvent(comment, author));

            verify(notificationRepository, never()).save(any());
        }
    }

    @Nested
    class 피드_작성자는_피드에_좋아요가_눌리면_알림을_받는다 {

        private final Feed feed = FeedFixture.benchFeed(author);

        @Test
        void 다른_사용자가_누르면_작성자_앞으로_피드_좋아요_알림을_저장한다() {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

            notificationEventService.notifyFeedLiked(new FeedLikedEvent(feed, actor));

            Notification saved = 저장된_알림();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.FEED_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isNull();
        }

        @Test
        void 자기_피드에_자기가_누르면_알림을_만들지_않는다() {
            notificationEventService.notifyFeedLiked(new FeedLikedEvent(feed, author));

            verify(notificationRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_누가_팔로우하면_알림을_받는다 {

        @Test
        void 팔로우당한_사용자_앞으로_팔로워를_행위자로_한_팔로우_알림을_저장한다() {
            notificationEventService.notifyFollowed(new FollowedEvent(new Follow(actor, author)));

            Notification saved = 저장된_알림();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.FOLLOW);
            assertThat(saved.getFeedId()).isNull();
            assertThat(saved.getCommentId()).isNull();
        }
    }
}
