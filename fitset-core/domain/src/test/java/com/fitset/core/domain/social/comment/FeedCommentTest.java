package com.fitset.core.domain.social.comment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.social.feed.Feed;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedCommentTest {

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        @Test
        void 댓글_작성자는_삭제할_수_있다() {
            UUID commenterId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), commenterId, "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(commenterId, feed)).doesNotThrowAnyException();
        }

        @Test
        void 피드_작성자도_삭제할_수_있다() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId);
            FeedComment comment = new FeedComment(feed.getId(), UUID.randomUUID(), "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(ownerId, feed)).doesNotThrowAnyException();
        }

        @Test
        void 제3자면_COMMENT_FORBIDDEN_예외() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), UUID.randomUUID(), "좋아요");

            assertThatThrownBy(() -> comment.verifyRemovableBy(UUID.randomUUID(), feed))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
        }
    }

    @Nested
    class 댓글_본문은_500자_이하다 {

        @Test
        void 오백자를_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new FeedComment(UUID.randomUUID(), UUID.randomUUID(), "가".repeat(501)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
