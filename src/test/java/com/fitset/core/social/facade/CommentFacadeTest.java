package com.fitset.core.social.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.CommentLikeCount;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.dto.CommentListResponse;
import com.fitset.core.social.dto.CreateCommentRequest;
import com.fitset.core.social.dto.CreateCommentResponse;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("댓글 파사드")
class CommentFacadeTest {

    @Mock
    CommentService commentService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    CommentFacade commentFacade;

    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();

    @Nested
    @DisplayName("댓글 목록을 조회할 때")
    class GetComments {

        private final UUID viewer = UUID.randomUUID();
        private final UUID commenter = UUID.randomUUID();

        private FeedComment commentBy(UUID userId) {
            FeedComment comment = new FeedComment(feedId, userId, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            return comment;
        }

        @Test
        @DisplayName("댓글마다 작성자 프로필과 좋아요 수, 내가 좋아요했는지를 붙여 돌려준다")
        void returnsCommentsWithAuthorAndLikes() {
            FeedComment liked = commentBy(commenter);
            FeedComment plain = commentBy(commenter);
            given(commentService.getFeedComments(viewer, feedId)).willReturn(List.of(liked, plain));
            given(profileService.getProfilesByUserIds(Set.of(commenter)))
                    .willReturn(List.of(UserProfileFixture.profile(commenter)));
            given(commentService.getCommentLikeCounts(feedId))
                    .willReturn(new CommentLikeCounts(List.of(new CommentLikeCount(liked.getId(), 2))));
            given(commentService.getLikedCommentIds(feedId, viewer)).willReturn(List.of(liked.getId()));

            CommentListResponse response = commentFacade.getComments(viewer, feedId);

            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::id)
                    .containsExactly(liked.getId(), plain.getId());
            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::likeCount)
                    .containsExactly(2L, 0L);
            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::likedByMe)
                    .containsExactly(true, false);
            assertThat(response.items().getFirst().author().nickname())
                    .isEqualTo(UserProfileFixture.nicknameOf(commenter));
        }
    }

    @Nested
    @DisplayName("댓글을 달 때")
    class CreateComment {

        private final UUID writer = UUID.randomUUID();

        @Test
        @DisplayName("내 프로필을 확인하고 댓글 생성을 위임한다")
        void verifiesProfileAndDelegates() {
            CreateCommentRequest request = FeedFixture.commentRequest();
            given(commentService.createComment(writer, feedId, request))
                    .willReturn(new CreateCommentResponse(commentId));

            CreateCommentResponse response = commentFacade.createComment(writer, feedId, request);

            verify(profileService).verifyMyProfileExists(writer);
            assertThat(response.commentId()).isEqualTo(commentId);
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(profileService)
                    .verifyMyProfileExists(writer);

            assertThatThrownBy(() -> commentFacade.createComment(writer, feedId, FeedFixture.commentRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verifyNoInteractions(commentService);
        }
    }

    @Nested
    @DisplayName("댓글에 좋아요를 누를 때")
    class LikeComment {

        private final UUID liker = UUID.randomUUID();

        @Test
        @DisplayName("내 프로필을 확인하고 댓글 좋아요를 위임한다")
        void verifiesProfileAndDelegates() {
            commentFacade.likeComment(liker, feedId, commentId);

            verify(profileService).verifyMyProfileExists(liker);
            verify(commentService).likeComment(liker, feedId, commentId);
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 좋아요하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(profileService)
                    .verifyMyProfileExists(liker);

            assertThatThrownBy(() -> commentFacade.likeComment(liker, feedId, commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verifyNoInteractions(commentService);
        }
    }
}
