package com.fitset.api.notification.event;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class NotifyCommentLikedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    @Transactional
    public void execute(CommentLikedEvent event) {
        Notification notification = Notification.commentLike(event.comment(), event.userId());

        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }
}
