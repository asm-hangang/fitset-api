package com.fitset.core.domain.social.comment;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class FeedCommentLikeRepositoryTest extends RepositoryTestSupport {

    @Autowired
    FeedCommentLikeRepository feedCommentLikeRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = ExercisePersister.persistBenchPress(em);
    }

    @Nested
    class 댓글_좋아요는_피드_안에서_댓글별로_센다 {

        @Test
        void 댓글마다_따로_세고_다른_피드_댓글은_빠진다() {
            UUID feed = FeedPersister.persistBenchFeed(em, me, bench);
            UUID anotherFeed = FeedPersister.persistBenchFeed(em, me, bench);
            UUID comment = FeedPersister.persistComment(em, feed, other);
            UUID another = FeedPersister.persistComment(em, feed, me);
            UUID elsewhere = FeedPersister.persistComment(em, anotherFeed, other);
            FeedPersister.persistCommentLike(em, comment, me);
            FeedPersister.persistCommentLike(em, comment, other);
            FeedPersister.persistCommentLike(em, another, other);
            FeedPersister.persistCommentLike(em, elsewhere, me);

            CommentLikeCounts counts = feedCommentLikeRepository.countAllByFeedId(feed);

            assertThat(counts).hasSize(2);
            assertThat(counts.countOf(comment)).isEqualTo(2);
            assertThat(counts.countOf(another)).isEqualTo(1);
        }

        @Test
        void 피드_안에서_내가_좋아요한_댓글만_고른다() {
            UUID feed = FeedPersister.persistBenchFeed(em, me, bench);
            UUID anotherFeed = FeedPersister.persistBenchFeed(em, me, bench);
            UUID liked = FeedPersister.persistComment(em, feed, other);
            UUID likedByOther = FeedPersister.persistComment(em, feed, other);
            UUID elsewhere = FeedPersister.persistComment(em, anotherFeed, other);
            FeedPersister.persistCommentLike(em, liked, me);
            FeedPersister.persistCommentLike(em, likedByOther, other);
            FeedPersister.persistCommentLike(em, elsewhere, me);

            assertThat(feedCommentLikeRepository.findCommentIdsLikedBy(feed, me)).containsExactly(liked);
        }
    }

    @Nested
    class 탈퇴하면_내_좋아요와_내_피드_내_댓글이_받은_좋아요를_지운다 {

        @Test
        void 남의_피드_남의_댓글에_남이_한_좋아요는_남긴다() {
            UUID myFeed = FeedPersister.persistBenchFeed(em, me, bench);
            UUID otherFeed = FeedPersister.persistBenchFeed(em, other, bench);
            UUID onMyFeed = FeedPersister.persistComment(em, myFeed, other);
            UUID myComment = FeedPersister.persistComment(em, otherFeed, me);
            UUID otherComment = FeedPersister.persistComment(em, otherFeed, other);
            UUID stranger = UUID.randomUUID();
            FeedPersister.persistCommentLike(em, onMyFeed, stranger);
            FeedPersister.persistCommentLike(em, myComment, stranger);
            FeedPersister.persistCommentLike(em, otherComment, me);
            FeedPersister.persistCommentLike(em, otherComment, stranger);

            feedCommentLikeRepository.deleteAllInvolvingUser(me);

            assertThat(feedCommentLikeRepository.countAllByFeedId(myFeed)).isEmpty();
            CommentLikeCounts left = feedCommentLikeRepository.countAllByFeedId(otherFeed);
            assertThat(left).hasSize(1);
            assertThat(left.countOf(otherComment)).isEqualTo(1);
        }
    }
}
