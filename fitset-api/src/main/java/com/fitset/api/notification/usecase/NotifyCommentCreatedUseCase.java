package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.CommentCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class NotifyCommentCreatedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    public void execute(CommentCreatedEvent event) {
        Notification notification = Notification.comment(event.feed(), event.comment());
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }
}
