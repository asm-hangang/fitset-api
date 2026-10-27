package com.fitset.notification.usecase;

import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.FollowedEvent;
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
        notificationRepository.save(Notification.follow(event.follow()));
    }
}
