package com.fitset.api.notification.inbox;

import com.fitset.core.domain.notification.NotificationRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetUnreadNotificationCountUseCase {

    private final NotificationRepository notificationRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            long count
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        long unreadCount = notificationRepository.countByRecipientIdAndReadAtIsNull(input.loginUserId());
        return new Output(unreadCount);
    }
}
