package com.fitset.notification.usecase;

import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.CommentDeletedEvent;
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
