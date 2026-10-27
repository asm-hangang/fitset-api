package com.fitset.core.domain.social.service;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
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
    NotificationRepository notificationRepository;

    @InjectMocks
    FeedService feedService;

    @Nested
    class 피드를_지우면_딸린_데이터를_먼저_지운다 {

        @Test
        void 알림_댓글_좋아요_댓글_피드_좋아요를_지운_다음에_피드를_지운다() {
            // given
            UUID feedId = UUID.randomUUID();
            Feed feed = mock(Feed.class);
            given(feed.getId()).willReturn(feedId);

            // when
            feedService.deleteFeed(feed);

            // then
            InOrder order = inOrder(
                    notificationRepository, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(notificationRepository).deleteAllByFeedId(feedId);
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feedId);
            order.verify(feedCommentRepository).deleteAllByFeedId(feedId);
            order.verify(feedLikeRepository).deleteAllByFeedId(feedId);
            order.verify(feedRepository).delete(feed);
        }
    }

    @Nested
    class 댓글을_지우면_딸린_데이터를_먼저_지운다 {

        @Test
        void 댓글_좋아요와_알림을_지운_다음에_댓글을_지운다() {
            // given
            UUID commentId = UUID.randomUUID();
            FeedComment comment = mock(FeedComment.class);
            given(comment.getId()).willReturn(commentId);

            // when
            feedService.deleteComment(comment);

            // then
            InOrder order = inOrder(feedCommentLikeRepository, notificationRepository, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(notificationRepository).deleteAllByCommentId(commentId);
            order.verify(feedCommentRepository).delete(comment);
        }
    }
}
