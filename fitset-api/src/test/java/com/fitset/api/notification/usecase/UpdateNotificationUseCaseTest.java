package com.fitset.api.notification.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.notification.NotificationFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.Follow;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateNotificationUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) NotificationRepository notificationRepository;
    @InjectMocks UpdateNotificationUseCase updateNotificationUseCase;

    private final UUID follower = UUID.randomUUID();
    private final UUID recipient = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final Notification notification =
            NotificationFixture.withId(Notification.follow(new Follow(follower, recipient)));

    private void 알림이_있다() {
        given(notificationRepository.findById(notification.getId())).willReturn(Optional.of(notification));
    }

    private void 읽음_처리(UUID loginUserId) {
        updateNotificationUseCase.execute(new UpdateNotificationUseCase.Input(loginUserId, notification.getId()));
    }

    @Nested
    class 사용자는_받은_알림을_읽음_처리할_수_있다 {

        @Test
        void 존재하지_않는_알림이면_NOTIFICATION_NOT_FOUND_예외() {
            UUID unknownId = UUID.randomUUID();
            given(notificationRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> updateNotificationUseCase.execute(
                    new UpdateNotificationUseCase.Input(recipient, unknownId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_NOT_FOUND);
        }

        @Test
        void 수신자가_아니면_NOTIFICATION_FORBIDDEN_예외이고_읽음으로_바뀌지_않는다() {
            알림이_있다();

            assertThatThrownBy(() -> 읽음_처리(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_FORBIDDEN);
            assertThat(notification.isRead()).isFalse();
        }

        @Test
        void 수신자가_요청하면_읽음으로_바뀐다() {
            알림이_있다();

            읽음_처리(recipient);

            assertThat(notification.isRead()).isTrue();
        }

        @Test
        void 이미_읽은_알림은_처음_읽은_시각을_유지한다() {
            Instant firstReadAt = Instant.parse("2026-07-03T09:00:00Z");
            notification.read(firstReadAt);
            알림이_있다();

            읽음_처리(recipient);

            assertThat(notification.getReadAt()).isEqualTo(firstReadAt);
        }
    }
}
