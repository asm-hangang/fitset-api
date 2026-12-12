package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.social.FeedFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 댓글 좋아요 리포지토리")
class FeedCommentLikeRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    @DisplayName("피드 안에서 댓글 좋아요를 셀 때")
    class CountAndFindInFeed {

        @Test
        @DisplayName("댓글마다 따로 세고 다른 피드 댓글은 빠진다")
        void countsPerCommentExcludingOtherFeeds() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            UUID comment = feedCommentRepository
                    .save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID another = feedCommentRepository
                    .save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID elsewhere = feedCommentRepository
                    .save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            feedCommentLikeRepository.save(
                    new FeedCommentLike(feedCommentRepository.findById(comment).orElseThrow(), me));
            feedCommentLikeRepository.save(
                    new FeedCommentLike(feedCommentRepository.findById(comment).orElseThrow(), other));
            feedCommentLikeRepository.save(
                    new FeedCommentLike(feedCommentRepository.findById(another).orElseThrow(), other));
            feedCommentLikeRepository.save(new FeedCommentLike(
                    feedCommentRepository.findById(elsewhere).orElseThrow(), me));

            CommentLikeCounts counts = new CommentLikeCounts(feedCommentLikeRepository.countAllByFeedId(feed));

            assertThat(counts.values()).hasSize(2);
            assertThat(counts.countOf(comment)).isEqualTo(2);
            assertThat(counts.countOf(another)).isEqualTo(1);
        }

        @Test
        @DisplayName("피드 안에서 내가 좋아요한 댓글만 고른다")
        void findsOnlyCommentsLikedByMeInFeed() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            UUID liked = feedCommentRepository
                    .save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID likedByOther = feedCommentRepository
                    .save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID elsewhere = feedCommentRepository
                    .save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            feedCommentLikeRepository.save(
                    new FeedCommentLike(feedCommentRepository.findById(liked).orElseThrow(), me));
            feedCommentLikeRepository.save(new FeedCommentLike(
                    feedCommentRepository.findById(likedByOther).orElseThrow(), other));
            feedCommentLikeRepository.save(new FeedCommentLike(
                    feedCommentRepository.findById(elsewhere).orElseThrow(), me));

            assertThat(feedCommentLikeRepository.findCommentIdsLikedBy(feed, me))
                    .containsExactly(liked);
        }
    }

    @Nested
    @DisplayName("사용자가 얽힌 좋아요를 지울 때")
    class DeleteAllInvolvingUser {

        @Test
        @DisplayName("남의 피드 남의 댓글에 남이 한 좋아요는 남긴다")
        void keepsUnrelatedLikes() {
            UUID myFeed = saveBenchFeed(me, bench);
            UUID otherFeed = saveBenchFeed(other, bench);
            UUID onMyFeed = feedCommentRepository
                    .save(new FeedComment(myFeed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID myComment = feedCommentRepository
                    .save(new FeedComment(otherFeed, me, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID otherComment = feedCommentRepository
                    .save(new FeedComment(otherFeed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID stranger = UUID.randomUUID();
            feedCommentLikeRepository.save(
                    new FeedCommentLike(feedCommentRepository.findById(onMyFeed).orElseThrow(), stranger));
            feedCommentLikeRepository.save(new FeedCommentLike(
                    feedCommentRepository.findById(myComment).orElseThrow(), stranger));
            feedCommentLikeRepository.save(new FeedCommentLike(
                    feedCommentRepository.findById(otherComment).orElseThrow(), me));
            feedCommentLikeRepository.save(new FeedCommentLike(
                    feedCommentRepository.findById(otherComment).orElseThrow(), stranger));

            feedCommentLikeRepository.deleteAllInvolvingUser(me);

            assertThat(feedCommentLikeRepository.countAllByFeedId(myFeed)).isEmpty();
            CommentLikeCounts left = new CommentLikeCounts(feedCommentLikeRepository.countAllByFeedId(otherFeed));
            assertThat(left.values()).hasSize(1);
            assertThat(left.countOf(otherComment)).isEqualTo(1);
        }
    }
}
