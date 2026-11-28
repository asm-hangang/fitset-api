package com.fitset.domain.social.feed;

import static org.mockito.Mockito.inOrder;

import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.like.FeedLikeRepository;
import com.fitset.fixture.social.FeedFixture;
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
@DisplayName("피드 리무버")
class FeedRemoverTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks FeedRemover feedRemover;

    @Nested
    @DisplayName("피드를 지울 때")
    class Remove {

        @Test
        @DisplayName("삭제 예고 이벤트를 먼저 발행하고 댓글 좋아요·댓글·피드 좋아요를 지운 다음에 피드를 지우고 카드 캐시 무효화 이벤트를 발행한다")
        void removesDependentsBeforeFeed() {
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(UUID.randomUUID()));

            feedRemover.remove(feed);

            InOrder order = inOrder(
                    eventPublisher, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletingEvent(feed.getId()));
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            order.verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }
    }
}
