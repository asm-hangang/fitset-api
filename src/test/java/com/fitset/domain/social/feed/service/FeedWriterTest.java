package com.fitset.domain.social.feed.service;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 쓰기")
class FeedWriterTest {

    @Mock
    FeedRepository feedRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    NotificationRepository notificationRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FeedWriter feedWriter;

    @Nested
    @DisplayName("피드를 지울 때")
    class DeleteFeed {

        @Test
        @DisplayName("알림·댓글 좋아요·댓글·피드 좋아요를 지운 다음에 피드를 지우고 카드 캐시 무효화 이벤트를 발행한다")
        void deletesDependentsThenFeed() {
            // given
            UUID feedId = UUID.randomUUID();
            Feed feed = mock(Feed.class);
            given(feed.getId()).willReturn(feedId);

            // when
            feedWriter.delete(feed);

            // then
            InOrder order = inOrder(
                    notificationRepository, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(notificationRepository).deleteAllByFeedId(feedId);
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feedId);
            order.verify(feedCommentRepository).deleteAllByFeedId(feedId);
            order.verify(feedLikeRepository).deleteAllByFeedId(feedId);
            order.verify(feedRepository).delete(feed);
            verify(eventPublisher).publishEvent(FeedChangedEvent.of(feedId));
        }
    }
}
