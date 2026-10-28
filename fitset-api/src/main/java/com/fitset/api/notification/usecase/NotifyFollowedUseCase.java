package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.FollowedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class NotifyFollowedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    public void execute(FollowedEvent event) {
        Notification notification = Notification.follow(event.follow());

        notificationRepository.save(notification);
    }
}
