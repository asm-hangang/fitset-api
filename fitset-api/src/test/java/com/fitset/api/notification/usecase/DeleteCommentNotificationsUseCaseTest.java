package com.fitset.api.notification.usecase;

import static org.mockito.Mockito.verify;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.CommentDeletedEvent;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteCommentNotificationsUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks DeleteCommentNotificationsUseCase deleteCommentNotificationsUseCase;

    @Nested
    class 댓글이_삭제되면_그_댓글_알림도_함께_지워진다 {

        @Test
        void 삭제된_댓글_id_의_알림을_모두_지운다() {
            UUID commentId = UUID.randomUUID();

            deleteCommentNotificationsUseCase.execute(new CommentDeletedEvent(commentId));

            verify(notificationRepository).deleteAllByCommentId(commentId);
        }
    }
}
