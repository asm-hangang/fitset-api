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
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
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
class NotifyCommentCreatedUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks NotifyCommentCreatedUseCase notifyCommentCreatedUseCase;

    private final UUID author = UUID.randomUUID();
    private final UUID commenter = UUID.randomUUID();
    private final Feed feed = FeedFixture.benchFeed(author);

    private FeedComment 댓글(UUID userId) {
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
        FeedComment comment = new FeedComment(feed.getId(), userId, FeedFixture.COMMENT_CONTENT);
        ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

        return comment;
    }

    @Nested
    class 피드_작성자는_댓글이_달리면_알림을_받는다 {

        @Test
        void 다른_사용자의_댓글이면_작성자_앞으로_댓글_알림을_저장한다() {
            FeedComment comment = 댓글(commenter);

            notifyCommentCreatedUseCase.execute(new CommentCreatedEvent(feed, comment));

            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationRepository).save(captor.capture());
            Notification saved = captor.getValue();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(commenter);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        void 자기_피드에_자기가_단_댓글이면_알림을_만들지_않는다() {
            FeedComment comment = 댓글(author);

            notifyCommentCreatedUseCase.execute(new CommentCreatedEvent(feed, comment));

            verify(notificationRepository, never()).save(any());
        }
    }
}
