package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("피드 댓글")
class FeedCommentTest {

    @Nested
    @DisplayName("삭제할 수 있는지 확인할 때")
    class VerifyRemovableBy {

        @Test
        @DisplayName("댓글 작성자는 삭제할 수 있다")
        void passesWhenCommenter() {
            UUID commenterId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), commenterId, "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(commenterId, feed)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("피드 작성자도 삭제할 수 있다")
        void passesWhenFeedOwner() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId);
            FeedComment comment = new FeedComment(feed.getId(), UUID.randomUUID(), "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(ownerId, feed)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("제3자면 COMMENT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenThirdParty() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), UUID.randomUUID(), "좋아요");

            assertThatThrownBy(() -> comment.verifyRemovableBy(UUID.randomUUID(), feed))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
        }
    }

    @Nested
    @DisplayName("본문 길이를 검사할 때")
    class ContentLength {

        @Test
        @DisplayName("오백 자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverFiveHundredChars() {
            assertThatThrownBy(() -> new FeedComment(UUID.randomUUID(), UUID.randomUUID(), "가".repeat(501)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("좋아요를 받을 때")
    class LikeBy {

        @Test
        @DisplayName("이 댓글과 그 피드, 누른 사람의 좋아요를 만든다")
        void createsLikeOfCommentAndUser() {
            UUID feedId = UUID.randomUUID();
            UUID commentId = UUID.randomUUID();
            UUID liker = UUID.randomUUID();
            FeedComment comment = new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", commentId);

            FeedCommentLike like = comment.likeBy(liker);

            assertThat(like.getFeedId()).isEqualTo(feedId);
            assertThat(like.getCommentId()).isEqualTo(commentId);
            assertThat(like.getUserId()).isEqualTo(liker);
        }
    }
}
