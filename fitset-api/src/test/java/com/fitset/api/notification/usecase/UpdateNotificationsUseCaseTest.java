package com.fitset.api.notification.usecase;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateNotificationsUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks UpdateNotificationsUseCase updateNotificationsUseCase;

    @Nested
    class 사용자는_알림을_한꺼번에_읽음_처리할_수_있다 {

        @Test
        void 본인_앞으로_온_알림을_모두_읽음으로_바꾼다() {
            UUID loginUserId = UUID.randomUUID();

            updateNotificationsUseCase.execute(new UpdateNotificationsUseCase.Input(loginUserId));

            verify(notificationRepository).readAllByRecipientId(eq(loginUserId), any());
        }
    }
}
