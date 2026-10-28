package com.fitset.api.notification.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowedEvent;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotifyFollowedUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks NotifyFollowedUseCase notifyFollowedUseCase;

    @Nested
    class 사용자는_누가_팔로우하면_알림을_받는다 {

        @Test
        void 팔로우당한_사용자_앞으로_팔로워를_행위자로_한_팔로우_알림을_저장한다() {
            UUID follower = UUID.randomUUID();
            UUID followee = UUID.randomUUID();

            notifyFollowedUseCase.execute(new FollowedEvent(new Follow(follower, followee)));

            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationRepository).save(captor.capture());
            Notification saved = captor.getValue();
            assertThat(saved.getRecipientId()).isEqualTo(followee);
            assertThat(saved.getActorId()).isEqualTo(follower);
            assertThat(saved.getType()).isEqualTo(NotificationType.FOLLOW);
            assertThat(saved.getFeedId()).isNull();
            assertThat(saved.getCommentId()).isNull();
        }
    }
}
