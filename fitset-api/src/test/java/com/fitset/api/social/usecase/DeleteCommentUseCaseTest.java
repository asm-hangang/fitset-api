package com.fitset.api.social.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteCommentUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock NotificationRepository notificationRepository;
    @InjectMocks DeleteCommentUseCase deleteCommentUseCase;

    private final UUID feedOwner = UUID.randomUUID();
    private final UUID commentWriter = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();
    private final Feed feed = FeedFixture.benchFeed(feedOwner);
    private final FeedComment comment = new FeedComment(feedId, commentWriter, FeedFixture.COMMENT_CONTENT);

    private void 피드가_있다() {
        given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
    }

    private void 댓글이_있다() {
        given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));
    }

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        @Test
        void 피드가_없으면_FEED_NOT_FOUND_예외() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(commentWriter, feedId, commentId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        void 그_피드에_댓글이_없으면_COMMENT_NOT_FOUND_예외() {
            피드가_있다();
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(commentWriter, feedId, commentId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        void 댓글_작성자도_피드_주인도_아니면_COMMENT_FORBIDDEN_예외이고_삭제하지_않는다() {
            피드가_있다();
            댓글이_있다();

            assertThatThrownBy(() -> deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(stranger, feedId, commentId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
            verify(feedCommentRepository, never()).delete(any());
        }

        @Test
        void 댓글_작성자가_요청하면_댓글_좋아요와_알림을_지운_다음에_댓글을_지운다() {
            피드가_있다();
            댓글이_있다();

            deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(commentWriter, feedId, commentId));

            InOrder order = inOrder(feedCommentLikeRepository, notificationRepository, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(notificationRepository).deleteAllByCommentId(commentId);
            order.verify(feedCommentRepository).delete(comment);
        }

        @Test
        void 피드_주인이_요청하면_남의_댓글도_삭제한다() {
            피드가_있다();
            댓글이_있다();

            deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(feedOwner, feedId, commentId));

            verify(feedCommentRepository).delete(comment);
        }
    }
}
