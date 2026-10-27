package com.fitset.api.social.service;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

import com.fitset.core.domain.social.CommentDeletedEvent;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.FeedDeletedEvent;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class FeedServiceTest {

    @Mock
    FeedRepository feedRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    BlockRepository blockRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FeedService feedService;

    @Nested
    class 피드를_지우면_딸린_데이터를_먼저_지운다 {

        @Test
        void 피드_삭제_이벤트_발행과_댓글_좋아요_댓글_피드_좋아요_삭제_다음에_피드를_지운다() {
            // given
            UUID feedId = UUID.randomUUID();
            Feed feed = mock(Feed.class);
            given(feed.getId()).willReturn(feedId);

            // when
            feedService.deleteFeed(feed);

            // then
            InOrder order = inOrder(
                    eventPublisher, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletedEvent(feedId));
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feedId);
            order.verify(feedCommentRepository).deleteAllByFeedId(feedId);
            order.verify(feedLikeRepository).deleteAllByFeedId(feedId);
            order.verify(feedRepository).delete(feed);
        }
    }

    @Nested
    class 댓글을_지우면_딸린_데이터를_먼저_지운다 {

        @Test
        void 댓글_좋아요_삭제와_댓글_삭제_이벤트_발행_다음에_댓글을_지운다() {
            // given
            UUID commentId = UUID.randomUUID();
            FeedComment comment = mock(FeedComment.class);
            given(comment.getId()).willReturn(commentId);

            // when
            feedService.deleteComment(comment);

            // then
            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(eventPublisher).publishEvent(new CommentDeletedEvent(commentId));
            order.verify(feedCommentRepository).delete(comment);
        }
    }
}
