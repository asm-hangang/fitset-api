package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.CommentDeletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteCommentNotificationsUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    public void execute(CommentDeletedEvent event) {
        notificationRepository.deleteAllByCommentId(event.commentId());
    }
}
