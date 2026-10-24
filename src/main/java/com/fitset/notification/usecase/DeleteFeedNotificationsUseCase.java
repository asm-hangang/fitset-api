package com.fitset.notification.usecase;

import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.FeedDeletedEvent;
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
