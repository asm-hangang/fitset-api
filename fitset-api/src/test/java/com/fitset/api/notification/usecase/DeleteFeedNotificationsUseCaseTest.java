package com.fitset.api.notification.usecase;

import static org.mockito.Mockito.verify;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.FeedDeletedEvent;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteFeedNotificationsUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks DeleteFeedNotificationsUseCase deleteFeedNotificationsUseCase;

    @Nested
    class 피드가_삭제되면_그_피드_알림도_함께_지워진다 {

        @Test
        void 삭제된_피드_id_의_알림을_모두_지운다() {
            UUID feedId = UUID.randomUUID();

            deleteFeedNotificationsUseCase.execute(new FeedDeletedEvent(feedId));

            verify(notificationRepository).deleteAllByFeedId(feedId);
        }
    }
}
