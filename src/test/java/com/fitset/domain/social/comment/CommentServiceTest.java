package com.fitset.domain.social.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.CreateCommentResponse;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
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
@DisplayName("댓글 서비스")
class CommentServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock BlockRepository blockRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks CommentService commentService;

    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();

    @Nested
    @DisplayName("댓글을 달 때")
    class CreateComment {

        private final UUID writer = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

        private void feedVisible() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
        }

        private void savedWithId() {
            given(feedCommentRepository.save(any())).willAnswer(invocation -> {
                FeedComment comment = invocation.getArgument(0);
                ReflectionTestUtils.setField(comment, "id", commentId);
                return comment;
            });
        }

        @Test
        @DisplayName("작성한 내용으로 댓글을 저장하고 id 를 돌려준다")
        void savesAndReturnsId() {
            feedVisible();
            savedWithId();

            CreateCommentResponse response = commentService.createComment(writer, feedId, FeedFixture.commentRequest());

            ArgumentCaptor<FeedComment> captor = ArgumentCaptor.forClass(FeedComment.class);
            verify(feedCommentRepository).save(captor.capture());
            assertThat(response.commentId()).isEqualTo(commentId);
            assertThat(captor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(captor.getValue().getUserId()).isEqualTo(writer);
            assertThat(captor.getValue().getContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        @DisplayName("피드와 댓글을 담은 댓글 작성 이벤트를 발행한다")
        void publishesCommentCreatedEvent() {
            feedVisible();
            savedWithId();

            commentService.createComment(writer, feedId, FeedFixture.commentRequest());

            ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
            verify(eventPublisher, times(2)).publishEvent(captor.capture());
            assertThat(captor.getAllValues()).first().isInstanceOfSatisfying(CommentCreatedEvent.class, event -> {
                assertThat(event.feed()).isSameAs(feed);
                assertThat(event.comment().getId()).isEqualTo(commentId);
            });
        }

        @Test
        @DisplayName("댓글 수를 하나 늘리는 이벤트를 발행한다")
        void publishesCommentCountIncrement() {
            feedVisible();
            savedWithId();

            commentService.createComment(writer, feedId, FeedFixture.commentRequest());

            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, 1));
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(writer);

            assertThatThrownBy(() -> commentService.createComment(writer, feedId, FeedFixture.commentRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
        }

        @Test
        @DisplayName("작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void feedNotFoundAndNotSaved() {
            feedVisible();
            given(blockRepository.existsBetween(writer, feed.getUserId())).willReturn(true);

            assertThatThrownBy(() -> commentService.createComment(writer, feedId, FeedFixture.commentRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("댓글을 삭제할 때")
    class DeleteComment {

        private final UUID feedOwner = UUID.randomUUID();
        private final UUID commenter = UUID.randomUUID();
        private final UUID stranger = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(feedOwner);
        private final FeedComment comment = new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT);

        private void feedExists() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
        }

        private void commentExists() {
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));
        }

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenMissing() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.deleteComment(commenter, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("그 피드에 댓글이 없으면 COMMENT_NOT_FOUND 예외가 발생한다")
        void commentNotFoundWhenMissing() {
            feedExists();
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.deleteComment(commenter, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        @DisplayName("댓글 작성자도 피드 주인도 아니면 COMMENT_FORBIDDEN 예외가 발생하고 삭제하지 않는다")
        void forbiddenWhenNeitherCommenterNorFeedOwner() {
            feedExists();
            commentExists();

            assertThatThrownBy(() -> commentService.deleteComment(stranger, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
            verify(feedCommentRepository, never()).delete(any());
        }

        @Test
        @DisplayName("댓글 작성자가 요청하면 댓글을 지운다")
        void deletesCommentWhenCommenter() {
            feedExists();
            commentExists();

            commentService.deleteComment(commenter, feedId, commentId);

            verify(feedCommentRepository).delete(comment);
        }

        @Test
        @DisplayName("댓글 좋아요를 지우고 삭제 예고 이벤트를 발행한 다음에 댓글을 지우고 댓글 수를 하나 줄인다")
        void deletesLikesAndPublishesDeletingThenComment() {
            feedExists();
            commentExists();

            commentService.deleteComment(commenter, feedId, commentId);

            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(comment.getId());
            order.verify(eventPublisher).publishEvent(new CommentDeletingEvent(comment.getId()));
            order.verify(feedCommentRepository).delete(comment);
            order.verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -1));
        }

        @Test
        @DisplayName("피드 주인이 요청하면 남의 댓글도 삭제한다")
        void deletesOthersCommentWhenFeedOwner() {
            feedExists();
            commentExists();

            commentService.deleteComment(feedOwner, feedId, commentId);

            verify(feedCommentRepository).delete(comment);
        }
    }

    @Nested
    @DisplayName("댓글에 좋아요를 누를 때")
    class LikeComment {

        private final UUID liker = UUID.randomUUID();

        private void feedVisible() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(FeedFixture.benchFeed(UUID.randomUUID())));
        }

        private FeedComment commentExists() {
            feedVisible();
            FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", commentId);
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));

            return comment;
        }

        @Test
        @DisplayName("그 피드에 댓글이 없으면 COMMENT_NOT_FOUND 예외가 발생한다")
        void commentNotFoundWhenMissing() {
            feedVisible();
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        @DisplayName("처음 누르면 좋아요를 저장하고 이벤트를 발행한다")
        void savesLikeAndPublishesEventOnFirstLike() {
            // given
            FeedComment comment = commentExists();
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
        @DisplayName("이미 눌렀으면 다시 저장하지 않고 이벤트도 발행하지 않는다")
        void doesNotSaveNorPublishWhenAlreadyLiked() {
            // given
            commentExists();
            given(feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, liker)).willReturn(true);

            // when
            commentService.likeComment(liker, feedId, commentId);

            // then
            verify(feedCommentLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(liker);

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("남의 비공개 피드의 댓글이면 FEED_FORBIDDEN 예외가 발생하고 저장하지 않는다")
        void feedForbiddenAndNotSaved() {
            given(feedRepository.findById(feedId))
                    .willReturn(Optional.of(FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PRIVATE, false)));

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedCommentLikeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("댓글 좋아요를 취소할 때")
    class UnlikeComment {

        private final UUID liker = UUID.randomUUID();

        @Test
        @DisplayName("그 피드에 댓글이 없으면 COMMENT_NOT_FOUND 예외가 발생하고 지우지 않는다")
        void commentNotFoundAndNotDeleted() {
            given(feedCommentRepository.existsByIdAndFeedId(commentId, feedId)).willReturn(false);

            assertThatThrownBy(() -> commentService.unlikeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).deleteByCommentIdAndUserId(any(), any());
        }

        @Test
        @DisplayName("댓글이 있으면 내 좋아요를 지운다")
        void deletesMyLikeWhenCommentExists() {
            given(feedCommentRepository.existsByIdAndFeedId(commentId, feedId)).willReturn(true);

            commentService.unlikeComment(liker, feedId, commentId);

            verify(feedCommentLikeRepository).deleteByCommentIdAndUserId(commentId, liker);
        }
    }
}
