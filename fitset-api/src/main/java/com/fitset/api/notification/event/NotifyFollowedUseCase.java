package com.fitset.api.notification.event;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.follow.FollowedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class NotifyFollowedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    @Transactional
    public void execute(FollowedEvent event) {
        Notification notification = Notification.follow(event.follow());

        notificationRepository.save(notification);
    }
}
