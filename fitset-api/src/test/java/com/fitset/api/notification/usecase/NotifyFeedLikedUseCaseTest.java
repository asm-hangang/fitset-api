package com.fitset.api.notification.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedLikedEvent;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class NotifyFeedLikedUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @InjectMocks NotifyFeedLikedUseCase notifyFeedLikedUseCase;

    private final UUID author = UUID.randomUUID();
    private final UUID liker = UUID.randomUUID();
    private final Feed feed = FeedFixture.benchFeed(author);

    @Nested
    class 피드_작성자는_피드에_좋아요가_눌리면_알림을_받는다 {

        @Test
        void 다른_사용자가_누르면_작성자_앞으로_피드_좋아요_알림을_저장한다() {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

            notifyFeedLikedUseCase.execute(new FeedLikedEvent(feed, liker));

            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationRepository).save(captor.capture());
            Notification saved = captor.getValue();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(liker);
            assertThat(saved.getType()).isEqualTo(NotificationType.FEED_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isNull();
        }

        @Test
        void 자기_피드에_자기가_누르면_알림을_만들지_않는다() {
            notifyFeedLikedUseCase.execute(new FeedLikedEvent(feed, author));

            verify(notificationRepository, never()).save(any());
        }
    }
}
