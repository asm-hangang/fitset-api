package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateNotificationsUseCase {

    private final NotificationRepository notificationRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public void execute(Input input) {
        notificationRepository.readAllByRecipientId(input.loginUserId(), Instant.now());
    }
}
