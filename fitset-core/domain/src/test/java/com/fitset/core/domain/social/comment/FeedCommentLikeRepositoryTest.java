package com.fitset.core.domain.social.comment;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedCommentLikeRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    class 댓글_좋아요는_피드_안에서_댓글별로_센다 {

        @Test
        void 댓글마다_따로_세고_다른_피드_댓글은_빠진다() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            UUID comment = feedCommentRepository.save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT)).getId();
            UUID another = feedCommentRepository.save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT)).getId();
            UUID elsewhere = feedCommentRepository.save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(comment), me));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(comment), other));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(another), other));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(elsewhere), me));

            CommentLikeCounts counts = feedCommentLikeRepository.countAllByFeedId(feed);

            assertThat(counts).hasSize(2);
            assertThat(counts.countOf(comment)).isEqualTo(2);
            assertThat(counts.countOf(another)).isEqualTo(1);
        }

        @Test
        void 피드_안에서_내가_좋아요한_댓글만_고른다() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            UUID liked = feedCommentRepository.save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT)).getId();
            UUID likedByOther = feedCommentRepository.save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT)).getId();
            UUID elsewhere = feedCommentRepository.save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(liked), me));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(likedByOther), other));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(elsewhere), me));

            assertThat(feedCommentLikeRepository.findCommentIdsLikedBy(feed, me)).containsExactly(liked);
        }
    }

    @Nested
    class 탈퇴하면_내_좋아요와_내_피드_내_댓글이_받은_좋아요를_지운다 {

        @Test
        void 남의_피드_남의_댓글에_남이_한_좋아요는_남긴다() {
            UUID myFeed = saveBenchFeed(me, bench);
            UUID otherFeed = saveBenchFeed(other, bench);
            UUID onMyFeed = feedCommentRepository.save(new FeedComment(myFeed, other, FeedFixture.COMMENT_CONTENT)).getId();
            UUID myComment = feedCommentRepository.save(new FeedComment(otherFeed, me, FeedFixture.COMMENT_CONTENT)).getId();
            UUID otherComment = feedCommentRepository.save(new FeedComment(otherFeed, other, FeedFixture.COMMENT_CONTENT)).getId();
            UUID stranger = UUID.randomUUID();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(onMyFeed), stranger));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(myComment), stranger));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(otherComment), me));
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(otherComment), stranger));

            feedCommentLikeRepository.deleteAllInvolvingUser(me);

            assertThat(feedCommentLikeRepository.countAllByFeedId(myFeed)).isEmpty();
            CommentLikeCounts left = feedCommentLikeRepository.countAllByFeedId(otherFeed);
            assertThat(left).hasSize(1);
            assertThat(left.countOf(otherComment)).isEqualTo(1);
        }
    }
}
