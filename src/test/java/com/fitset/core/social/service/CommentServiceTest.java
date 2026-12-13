package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.CommentLikeCount;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.CommentListResponse;
import com.fitset.core.social.dto.CreateCommentResponse;
import com.fitset.core.social.event.CommentCreatedEvent;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.CommentLikedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    @org.junit.jupiter.api.BeforeEach
    void existingReferences() {
        org.mockito.Mockito.lenient()
                .when(userProfileRepository.existsByUserId(org.mockito.ArgumentMatchers.any()))
                .thenReturn(true);
    }

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedRepository feedRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    BlockRepository blockRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    CommentService commentService;

    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();

    @Nested
    @DisplayName("피드 댓글 목록을 조회할 때")
    class GetComments {

        private final UUID viewer = UUID.randomUUID();
        private final UUID commenter = UUID.randomUUID();

        private Feed feedExists(FeedVisibility visibility) {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), visibility, false);
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));

            return feed;
        }

        private FeedComment commentBy(UUID userId) {
            FeedComment comment = new FeedComment(feedId, userId, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            return comment;
        }

        private void likesCounted(CommentLikeCount... counts) {
            given(feedCommentLikeRepository.countAllByFeedId(feedId)).willReturn(List.of(counts));
        }

        @Test
        @DisplayName("공개 피드의 댓글을 오래된 순으로 돌려준다")
        void returnsCommentsForVisibleFeed() {
            // given
            feedExists(FeedVisibility.PUBLIC);
            FeedComment first = commentBy(commenter);
            FeedComment second = commentBy(commenter);
            given(feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(feedId, List.of()))
                    .willReturn(List.of(first, second));
            given(userProfileRepository.findAllByUserIdIn(Set.of(commenter)))
                    .willReturn(List.of(UserProfileFixture.profile(commenter)));
            likesCounted();

            // when
            CommentListResponse response = commentService.getComments(viewer, feedId);

            // then
            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::id)
                    .containsExactly(first.getId(), second.getId());
        }

        @Test
        @DisplayName("댓글마다 작성자 프로필과 좋아요 수, 내가 좋아요했는지를 붙여 돌려준다")
        void returnsCommentsWithAuthorAndLikes() {
            // given
            feedExists(FeedVisibility.PUBLIC);
            FeedComment liked = commentBy(commenter);
            FeedComment plain = commentBy(commenter);
            given(feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(feedId, List.of()))
                    .willReturn(List.of(liked, plain));
            given(userProfileRepository.findAllByUserIdIn(Set.of(commenter)))
                    .willReturn(List.of(UserProfileFixture.profile(commenter)));
            likesCounted(new CommentLikeCount(liked.getId(), 2));
            given(feedCommentLikeRepository.findCommentIdsLikedBy(feedId, viewer))
                    .willReturn(List.of(liked.getId()));

            // when
            CommentListResponse response = commentService.getComments(viewer, feedId);

            // then
            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::likeCount)
                    .containsExactly(2L, 0L);
            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::likedByMe)
                    .containsExactly(true, false);
            assertThat(response.items().getFirst().author().nickname())
                    .isEqualTo(UserProfileFixture.nicknameOf(commenter));
        }

        @Test
        @DisplayName("나와 차단 관계인 사용자의 댓글은 빼고 조회한다")
        void excludesCommentsOfUnreachableUsers() {
            // given
            feedExists(FeedVisibility.PUBLIC);
            UUID blockedUser = UUID.randomUUID();
            given(blockRepository.findUnreachableUserIds(viewer)).willReturn(List.of(blockedUser));
            likesCounted();

            // when
            CommentListResponse response = commentService.getComments(viewer, feedId);

            // then
            assertThat(response.items()).isEmpty();
            verify(feedCommentRepository)
                    .findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(feedId, List.of(blockedUser));
        }

        @Test
        @DisplayName("피드 작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생하고 댓글을 읽지 않는다")
        void notFoundWhenBlocked() {
            Feed feed = feedExists(FeedVisibility.PUBLIC);
            given(blockRepository.existsBetween(viewer, feed.getUserId())).willReturn(true);

            assertThatThrownBy(() -> commentService.getComments(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedCommentRepository, never()).findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(any(), any());
        }

        @Test
        @DisplayName("남의 비공개 피드면 FEED_FORBIDDEN 예외가 발생하고 댓글을 읽지 않는다")
        void forbiddenWhenPrivate() {
            feedExists(FeedVisibility.PRIVATE);

            assertThatThrownBy(() -> commentService.getComments(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedCommentRepository, never()).findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(any(), any());
        }
    }

    @Nested
    @DisplayName("댓글을 달 때")
    class CreateComment {

        private final UUID writer = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

        private void feedVisible() {
            ReflectionTestUtils.setField(feed, "id", feedId);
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
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            given(userProfileRepository.existsByUserId(writer)).willReturn(false);

            assertThatThrownBy(() -> commentService.createComment(writer, feedId, FeedFixture.commentRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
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
        @DisplayName("댓글 작성자가 요청하면 댓글 좋아요 삭제·삭제 예고 이벤트·댓글 삭제·댓글 수 감소 순서로 지운다")
        void deletesCommentWhenCommenter() {
            ReflectionTestUtils.setField(comment, "id", commentId);
            feedExists();
            commentExists();

            commentService.deleteComment(commenter, feedId, commentId);

            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(eventPublisher).publishEvent(new CommentDeletingEvent(commentId));
            order.verify(feedCommentRepository).delete(comment);
            order.verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -1));
        }

        @Test
        @DisplayName("피드 주인이 요청하면 남의 댓글도 삭제한다")
        void deletesOthersCommentWhenFeedOwner() {
            ReflectionTestUtils.setField(comment, "id", commentId);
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
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
            given(blockRepository.existsBetween(liker, feed.getUserId())).willReturn(false);
        }

        private FeedComment commentExists() {
            feedVisible();
            FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", commentId);
            given(feedCommentRepository.findByIdAndFeedId(commentId, feedId)).willReturn(Optional.of(comment));

            return comment;
        }

        @Test
        @DisplayName("댓글 작성자와 차단 관계면 댓글을 찾을 수 없고 좋아요나 알림이 남지 않는다")
        void blockedCommentAuthor() {
            FeedComment comment = commentExists();
            given(blockRepository.existsBetween(liker, comment.getUserId())).willReturn(true);

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 좋아요하지 않는다")
        void profileNotFoundAndNotSaved() {
            given(userProfileRepository.existsByUserId(liker)).willReturn(false);

            assertThatThrownBy(() -> commentService.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentLikeRepository, never()).save(any());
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
            given(feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, liker))
                    .willReturn(false);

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
            given(feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, liker))
                    .willReturn(true);

            // when
            commentService.likeComment(liker, feedId, commentId);

            // then
            verify(feedCommentLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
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

    @Nested
    @DisplayName("신고가 해결돼 댓글을 지울 때")
    class DeleteReportedComment {

        private final UUID commentId = UUID.randomUUID();

        @Test
        @DisplayName("댓글이 있으면 댓글 좋아요를 지우고 삭제 예고 이벤트를 발행한 뒤 댓글을 지운다")
        void removesCommentWithLikes() {
            FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", commentId);
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.of(comment));

            commentService.deleteReportedComment(commentId);

            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(commentId);
            order.verify(eventPublisher).publishEvent(new CommentDeletingEvent(commentId));
            order.verify(feedCommentRepository).delete(comment);
            order.verify(eventPublisher).publishEvent(FeedReactionChangedEvent.commentsRemoved(feedId, 1));
        }

        @Test
        @DisplayName("댓글이 이미 없으면 아무것도 지우지 않는다")
        void skipsWhenCommentAlreadyGone() {
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.empty());

            commentService.deleteReportedComment(commentId);

            verify(feedCommentRepository, never()).delete(any());
        }
    }
}
