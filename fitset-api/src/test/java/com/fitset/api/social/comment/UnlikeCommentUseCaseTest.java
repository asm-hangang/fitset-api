package com.fitset.api.social.comment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UnlikeCommentUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @InjectMocks UnlikeCommentUseCase unlikeCommentUseCase;

    private final UUID liker = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();
    private final UnlikeCommentUseCase.Input input = new UnlikeCommentUseCase.Input(liker, feedId, commentId);

    @Nested
    class 사용자는_댓글_좋아요를_취소할_수_있다 {

        @Test
        void 그_피드에_댓글이_없으면_COMMENT_NOT_FOUND_예외이고_지우지_않는다() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> unlikeCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).deleteByCommentIdAndUserId(any(), any());
        }

        @Test
        void 댓글이_있으면_내_좋아요를_지운다() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId))
                    .willReturn(Optional.of(new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT)));

            unlikeCommentUseCase.execute(input);

            verify(feedCommentLikeRepository).deleteByCommentIdAndUserId(commentId, liker);
        }
    }
}
