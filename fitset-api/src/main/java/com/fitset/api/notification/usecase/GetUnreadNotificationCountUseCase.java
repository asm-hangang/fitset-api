package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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

    public Output execute(Input input) {
        long unreadCount = notificationRepository.countByRecipientIdAndReadAtIsNull(input.loginUserId());
        return new Output(unreadCount);
    }
}
