package com.fitset.notification.usecase;

import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.FeedLikedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class NotifyFeedLikedUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    public void execute(FeedLikedEvent event) {
        Notification notification = Notification.feedLike(event.feed(), event.userId());
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }
}
