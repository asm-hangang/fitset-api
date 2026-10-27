package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.CommentLikedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class NotifyCommentLikedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    public void execute(CommentLikedEvent event) {
        Notification notification = Notification.commentLike(event.comment(), event.userId());
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }
}
