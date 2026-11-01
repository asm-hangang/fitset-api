package com.fitset.domain.social.feed;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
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
@DisplayName("피드 삭제 서비스")
class FeedDeletionServiceTest {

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
    FeedDeletionService feedDeletionService;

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
            feedDeletionService.deleteFeed(feed);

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

    @Nested
    @DisplayName("댓글을 지울 때")
    class DeleteComment {

        @Test
        @DisplayName("댓글 좋아요와 알림을 지운 다음에 댓글을 지우고 댓글 수를 하나 줄인다")
        void deletesLikesAndNotificationsThenComment() {
            // given
            UUID commentId = UUID.randomUUID();
            UUID feedId = UUID.randomUUID();
            FeedComment comment = mock(FeedComment.class);
            given(comment.getId()).willReturn(commentId);
            given(comment.getFeedId()).willReturn(feedId);

            // when
            feedDeletionService.deleteComment(comment);

            // then
            InOrder order = inOrder(feedCommentLikeRepository, notificationRepository, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(notificationRepository).deleteAllByCommentId(commentId);
            order.verify(feedCommentRepository).delete(comment);
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -1));
        }
    }
}
