package com.fitset.api.notification.inbox;

import com.fitset.core.domain.notification.NotificationRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateNotificationsUseCase {

    private final NotificationRepository notificationRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        notificationRepository.readAllByRecipientId(input.loginUserId(), Instant.now());
    }
}
