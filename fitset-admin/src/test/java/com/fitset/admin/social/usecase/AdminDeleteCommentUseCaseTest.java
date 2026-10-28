package com.fitset.admin.social.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.fixture.social.FeedFixture;
import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.comment.FeedComment;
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
class AdminDeleteCommentUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedDeletionService feedDeletionService;
    @InjectMocks AdminDeleteCommentUseCase adminDeleteCommentUseCase;

    private final UUID commentId = UUID.randomUUID();
    private final AdminDeleteCommentUseCase.Input input = new AdminDeleteCommentUseCase.Input(commentId);

    @Nested
    class 관리자는_누구의_댓글이든_삭제할_수_있다 {

        @Test
        void 댓글이_없으면_COMMENT_NOT_FOUND_예외이고_삭제하지_않는다() {
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminDeleteCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedDeletionService, never()).deleteComment(any());
        }

        @Test
        void 댓글이_있으면_삭제한다() {
            FeedComment comment = new FeedComment(UUID.randomUUID(), UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.of(comment));

            adminDeleteCommentUseCase.execute(input);

            verify(feedDeletionService).deleteComment(comment);
        }
    }
}
