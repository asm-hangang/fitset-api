package com.fitset.api.notification.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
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
class NotifyCommentLikedUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks NotifyCommentLikedUseCase notifyCommentLikedUseCase;

    private final UUID commenter = UUID.randomUUID();
    private final UUID liker = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final FeedComment comment = new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT);

    @Nested
    class 댓글_작성자는_댓글에_좋아요가_눌리면_알림을_받는다 {

        @Test
        void 다른_사용자가_누르면_댓글_작성자_앞으로_댓글_좋아요_알림을_저장한다() {
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            notifyCommentLikedUseCase.execute(new CommentLikedEvent(comment, liker));

            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationRepository).save(captor.capture());
            Notification saved = captor.getValue();
            assertThat(saved.getRecipientId()).isEqualTo(commenter);
            assertThat(saved.getActorId()).isEqualTo(liker);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feedId);
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        void 자기_댓글에_자기가_누르면_알림을_만들지_않는다() {
            notifyCommentLikedUseCase.execute(new CommentLikedEvent(comment, commenter));

            verify(notificationRepository, never()).save(any());
        }
    }
}
