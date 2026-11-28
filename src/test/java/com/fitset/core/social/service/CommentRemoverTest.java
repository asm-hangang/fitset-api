package com.fitset.core.social.service;

import static org.mockito.Mockito.inOrder;

import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("댓글 리무버")
class CommentRemoverTest {

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    CommentRemover commentRemover;

    @Nested
    @DisplayName("댓글을 지울 때")
    class Remove {

        @Test
        @DisplayName("댓글 좋아요를 지우고 삭제 예고 이벤트를 발행한 다음에 댓글을 지우고 댓글 수를 하나 줄인다")
        void removesLikesBeforeComment() {
            UUID feedId = UUID.randomUUID();
            FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            commentRemover.remove(comment);

            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(comment.getId());
            order.verify(eventPublisher).publishEvent(new CommentDeletingEvent(comment.getId()));
            order.verify(feedCommentRepository).delete(comment);
            order.verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -1));
        }
    }
}
