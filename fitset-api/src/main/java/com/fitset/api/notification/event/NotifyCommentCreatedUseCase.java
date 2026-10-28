package com.fitset.api.notification.event;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class NotifyCommentCreatedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    @Transactional
    public void execute(CommentCreatedEvent event) {
        Notification notification = Notification.comment(event.feed(), event.comment());

        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }
}
