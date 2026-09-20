package com.fitset.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.social.PostFixture;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PostTest {

    @Nested
    class 사용자는_본인_게시글만_삭제할_수_있다 {

        @Test
        void 소유자가_아니면_POST_FORBIDDEN_예외() {
            Post post = PostFixture.post(UUID.randomUUID());

            assertThatThrownBy(() -> post.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.POST_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Post post = PostFixture.post(ownerId);

            assertThatCode(() -> post.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 사용자는_게시글에_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 좋아요를_누르면_누른_사람으로_기록된다() {
            // given
            UUID userId = UUID.randomUUID();
            Post post = PostFixture.post(UUID.randomUUID());

            // when
            post.like(userId);

            // then
            assertThat(post.isLikedBy(userId)).isTrue();
            assertThat(post.likeCount()).isEqualTo(1);
        }

        @Test
        void 같은_사람이_두_번_눌러도_하나만_남는다() {
            // given
            UUID userId = UUID.randomUUID();
            Post post = PostFixture.post(UUID.randomUUID());

            // when
            post.like(userId);
            post.like(userId);

            // then
            assertThat(post.likeCount()).isEqualTo(1);
        }

        @Test
        void 취소하면_그_사람의_좋아요만_사라진다() {
            // given
            UUID userId = UUID.randomUUID();
            UUID otherId = UUID.randomUUID();
            Post post = PostFixture.post(UUID.randomUUID());
            post.like(userId);
            post.like(otherId);

            // when
            post.unlike(userId);

            // then
            assertThat(post.isLikedBy(userId)).isFalse();
            assertThat(post.isLikedBy(otherId)).isTrue();
            assertThat(post.likeCount()).isEqualTo(1);
        }

        @Test
        void 누른_적_없는_사람이_취소해도_아무_일도_없다() {
            Post post = PostFixture.post(UUID.randomUUID());

            assertThatCode(() -> post.unlike(UUID.randomUUID())).doesNotThrowAnyException();
            assertThat(post.likeCount()).isZero();
        }
    }

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        @Test
        void 댓글_작성자는_삭제할_수_있다() {
            UUID commenterId = UUID.randomUUID();
            PostComment comment = PostFixture.post(UUID.randomUUID()).addComment(commenterId, "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(commenterId)).doesNotThrowAnyException();
        }

        @Test
        void 게시글_작성자도_삭제할_수_있다() {
            UUID ownerId = UUID.randomUUID();
            PostComment comment = PostFixture.post(ownerId).addComment(UUID.randomUUID(), "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(ownerId)).doesNotThrowAnyException();
        }

        @Test
        void 제3자면_COMMENT_FORBIDDEN_예외() {
            PostComment comment = PostFixture.post(UUID.randomUUID()).addComment(UUID.randomUUID(), "좋아요");

            assertThatThrownBy(() -> comment.verifyRemovableBy(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
        }

        @Test
        void 게시글에_없는_댓글이면_COMMENT_NOT_FOUND_예외() {
            UUID ownerId = UUID.randomUUID();
            Post post = PostFixture.post(ownerId);
            post.addComment(UUID.randomUUID(), "좋아요");

            assertThatThrownBy(() -> post.removeComment(UUID.randomUUID(), ownerId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }
    }

    @Nested
    class 게시글은_참여자를_안다 {

        @Test
        void 참여자는_작성자와_댓글_작성자들이다() {
            // given
            UUID ownerId = UUID.randomUUID();
            UUID commenterId = UUID.randomUUID();
            Post post = PostFixture.post(ownerId);
            post.addComment(commenterId, "1");
            post.addComment(commenterId, "2");
            post.addComment(ownerId, "3");

            // when & then
            assertThat(post.participantUserIds()).containsExactlyInAnyOrder(ownerId, commenterId);
            assertThat(post.commentCount()).isEqualTo(3);
        }
    }
}
