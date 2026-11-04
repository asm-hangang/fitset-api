package com.fitset.domain.social.comment;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.social.feed.reaction.FeedReaction;
import com.fitset.domain.social.feed.reaction.FeedReactionChangedEvent;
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
@DisplayName("댓글 쓰기")
class CommentWriterTest {

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    NotificationRepository notificationRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    CommentWriter commentWriter;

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
            commentWriter.delete(comment);

            // then
            InOrder order = inOrder(feedCommentLikeRepository, notificationRepository, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(notificationRepository).deleteAllByCommentId(commentId);
            order.verify(feedCommentRepository).delete(comment);
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -1));
        }
    }
}
