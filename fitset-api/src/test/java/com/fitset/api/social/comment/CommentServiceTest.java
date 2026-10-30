package com.fitset.api.social.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.social.comment.dto.CreateCommentResponse;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock FeedVisibilityService feedVisibilityService;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks CommentService commentService;

    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();

    @Nested
    class 사용자는_보이는_피드에_댓글을_달_수_있다 {

        private final UUID writer = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

        private void 피드가_보인다() {
            given(feedVisibilityService.getVisibleFeed(writer, feedId)).willReturn(feed);
        }

        private void 저장하면_id_가_생긴다() {
            given(feedCommentRepository.save(any())).willAnswer(invocation -> {
                FeedComment comment = invocation.getArgument(0);
                ReflectionTestUtils.setField(comment, "id", commentId);
                return comment;
            });
        }

        @Test
        void 작성한_내용으로_댓글을_저장하고_id_를_돌려준다() {
            피드가_보인다();
            저장하면_id_가_생긴다();

            CreateCommentResponse response = commentService.createComment(writer, feedId, FeedFixture.commentRequest());

            ArgumentCaptor<FeedComment> captor = ArgumentCaptor.forClass(FeedComment.class);
            verify(feedCommentRepository).save(captor.capture());
            assertThat(response.commentId()).isEqualTo(commentId);
            assertThat(captor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(captor.getValue().getUserId()).isEqualTo(writer);
            assertThat(captor.getValue().getContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        void 피드와_댓글을_담은_댓글_작성_이벤트를_발행한다() {
            피드가_보인다();
            저장하면_id_가_생긴다();

            commentService.createComment(writer, feedId, FeedFixture.commentRequest());

            ArgumentCaptor<CommentCreatedEvent> captor = ArgumentCaptor.forClass(CommentCreatedEvent.class);
            verify(eventPublisher).publishEvent(captor.capture());
            assertThat(captor.getValue().feed()).isSameAs(feed);
            assertThat(captor.getValue().comment().getId()).isEqualTo(commentId);
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(writer);

            assertThatThrownBy(() -> commentService.createComment(writer, feedId, FeedFixture.commentRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
        }

        @Test
        void 볼_수_없는_피드면_FEED_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND))
                    .given(feedVisibilityService).getVisibleFeed(writer, feedId);

            assertThatThrownBy(() -> commentService.createComment(writer, feedId, FeedFixture.commentRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        private final UUID feedOwner = UUID.randomUUID();
        private final UUID commentWriter = UUID.randomUUID();
        private final UUID stranger = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(feedOwner);
        private final FeedComment comment = new FeedComment(feedId, commentWriter, FeedFixture.COMMENT_CONTENT);

        private void 피드가_있다() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
        }

        private void 댓글이_있다() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));
        }

        @Test
        void 피드가_없으면_FEED_NOT_FOUND_예외() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.deleteComment(commentWriter, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        void 그_피드에_댓글이_없으면_COMMENT_NOT_FOUND_예외() {
            피드가_있다();
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.deleteComment(commentWriter, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        void 댓글_작성자도_피드_주인도_아니면_COMMENT_FORBIDDEN_예외이고_삭제하지_않는다() {
            피드가_있다();
            댓글이_있다();

            assertThatThrownBy(() -> commentService.deleteComment(stranger, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
            verify(feedCommentRepository, never()).delete(any());
        }

        @Test
        void 댓글_작성자가_요청하면_댓글_좋아요와_알림을_지운_다음에_댓글을_지운다() {
            피드가_있다();
            댓글이_있다();

            commentService.deleteComment(commentWriter, feedId, commentId);

            InOrder order = inOrder(feedCommentLikeRepository, notificationRepository, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(notificationRepository).deleteAllByCommentId(commentId);
            order.verify(feedCommentRepository).delete(comment);
        }

        @Test
        void 피드_주인이_요청하면_남의_댓글도_삭제한다() {
            피드가_있다();
            댓글이_있다();

            commentService.deleteComment(feedOwner, feedId, commentId);

            verify(feedCommentRepository).delete(comment);
        }
    }

    @Nested
    class 사용자는_댓글에_좋아요를_누를_수_있다 {

        private final UUID liker = UUID.randomUUID();

        private FeedComment 댓글이_있다() {
            FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", commentId);
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));

            return comment;
        }

        @Test
        void 그_피드에_댓글이_없으면_COMMENT_NOT_FOUND_예외() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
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
            commentService.likeComment(liker, feedId, commentId);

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
            commentService.likeComment(liker, feedId, commentId);

            // then
            verify(feedCommentLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(liker);

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).save(any());
        }

        @Test
        void 볼_수_없는_피드의_댓글이면_FEED_FORBIDDEN_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN))
                    .given(feedVisibilityService).getVisibleFeed(liker, feedId);

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedCommentLikeRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_댓글_좋아요를_취소할_수_있다 {

        private final UUID liker = UUID.randomUUID();

        @Test
        void 그_피드에_댓글이_없으면_COMMENT_NOT_FOUND_예외이고_지우지_않는다() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.unlikeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).deleteByCommentIdAndUserId(any(), any());
        }

        @Test
        void 댓글이_있으면_내_좋아요를_지운다() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId))
                    .willReturn(Optional.of(new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT)));

            commentService.unlikeComment(liker, feedId, commentId);

            verify(feedCommentLikeRepository).deleteByCommentIdAndUserId(commentId, liker);
        }
    }
}
