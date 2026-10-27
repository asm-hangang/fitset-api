package com.fitset.api.notification.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetUnreadNotificationCountUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks GetUnreadNotificationCountUseCase getUnreadNotificationCountUseCase;

    @Nested
    class 사용자는_안_읽은_알림_개수를_볼_수_있다 {

        @Test
        void 본인_앞으로_온_안_읽은_알림_수를_돌려준다() {
            UUID loginUserId = UUID.randomUUID();
            given(notificationRepository.countByRecipientIdAndReadAtIsNull(loginUserId)).willReturn(3L);

            GetUnreadNotificationCountUseCase.Output output =
                    getUnreadNotificationCountUseCase.execute(new GetUnreadNotificationCountUseCase.Input(loginUserId));

            assertThat(output.count()).isEqualTo(3L);
        }
    }
}
