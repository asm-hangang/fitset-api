package com.fitset.api.notification.usecase;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateNotificationUseCase {

    private final NotificationRepository notificationRepository;

    public record Input(
            UUID loginUserId,
            UUID notificationId
    ) {
    }

    public void execute(Input input) {
        Notification notification = notificationRepository.findById(input.notificationId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.NOTIFICATION_NOT_FOUND));
        notification.verifyRecipient(input.loginUserId());

        notification.read(Instant.now());
    }
}
