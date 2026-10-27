package com.fitset.notification.usecase;

import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.CommentCreatedEvent;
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
