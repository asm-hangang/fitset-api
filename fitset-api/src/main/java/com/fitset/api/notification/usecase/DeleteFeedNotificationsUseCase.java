package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.FeedDeletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteFeedNotificationsUseCase {

    private final NotificationRepository notificationRepository;

    @EventListener
    public void execute(FeedDeletedEvent event) {
        notificationRepository.deleteAllByFeedId(event.feedId());
    }
}
