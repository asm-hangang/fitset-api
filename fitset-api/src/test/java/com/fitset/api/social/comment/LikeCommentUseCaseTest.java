package com.fitset.api.social.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LikeCommentUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock FeedVisibilityService feedVisibilityService;
    @Mock UserProfileRepository userProfileRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks LikeCommentUseCase likeCommentUseCase;

    private final UUID liker = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();
    private final LikeCommentUseCase.Input input = new LikeCommentUseCase.Input(liker, feedId, commentId);

    private FeedComment 댓글이_있다() {
        FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
        ReflectionTestUtils.setField(comment, "id", commentId);
        given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));

        return comment;
    }

    @Nested
    class 사용자는_댓글에_좋아요를_누를_수_있다 {

        @Test
        void 그_피드에_댓글이_없으면_COMMENT_NOT_FOUND_예외() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> likeCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        void 처음_누르면_좋아요를_저장하고_이벤트를_발행한다() {
            // given
            FeedComment comment = 댓글이_있다();
            given(feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, liker)).willReturn(false);

            // when
            likeCommentUseCase.execute(input);

            // then
            ArgumentCaptor<FeedCommentLike> likeCaptor = ArgumentCaptor.forClass(FeedCommentLike.class);
            verify(feedCommentLikeRepository).save(likeCaptor.capture());
            assertThat(likeCaptor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(likeCaptor.getValue().getCommentId()).isEqualTo(commentId);
            assertThat(likeCaptor.getValue().getUserId()).isEqualTo(liker);
            verify(eventPublisher).publishEvent(new CommentLikedEvent(comment, liker));
        }

        @Test
        void 이미_눌렀으면_다시_저장하지_않고_이벤트도_발행하지_않는다() {
            // given
            댓글이_있다();
            given(feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, liker)).willReturn(true);

            // when
            likeCommentUseCase.execute(input);

            // then
            verify(feedCommentLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(liker);

            assertThatThrownBy(() -> likeCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).save(any());
        }

        @Test
        void 볼_수_없는_피드의_댓글이면_FEED_FORBIDDEN_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN))
                    .given(feedVisibilityService).getVisibleFeed(liker, feedId);

            assertThatThrownBy(() -> likeCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedCommentLikeRepository, never()).save(any());
        }
    }
}
