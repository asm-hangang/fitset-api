package com.fitset.core.domain.social.comment;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

class FeedCommentRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    class 피드_댓글은_차단한_사람을_빼고_오래된_순으로_준다 {

        @Test
        void 고른_사람의_댓글과_다른_피드_댓글은_빠진다() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            UUID blocked = UUID.randomUUID();
            UUID first = feedCommentRepository.save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentRepository.save(new FeedComment(feed, blocked, FeedFixture.COMMENT_CONTENT));
            UUID second = feedCommentRepository.save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentRepository.save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT));

            assertThat(feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(feed, List.of(blocked)))
                    .extracting(FeedComment::getId)
                    .containsExactly(first, second);
        }
    }

    @Nested
    class 관리자는_피드와_상관없이_최신_댓글을_본다 {

        @Test
        void 최신순으로_준다() {
            UUID feed = saveBenchFeed(me, bench);
            UUID older = feedCommentRepository.save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT)).getId();
            UUID newer = feedCommentRepository.save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT)).getId();

            assertThat(feedCommentRepository.findLatestPage(PageRequest.of(0, 20)).getContent())
                    .extracting(FeedComment::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    class 피드별_댓글_수는_고른_피드_안에서_센다 {

        @Test
        void 피드마다_따로_세고_고르지_않은_피드는_빠진다() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            feedCommentRepository.save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT));
            feedCommentRepository.save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT));
            feedCommentRepository.save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT));

            assertThat(feedCommentRepository.countAllByFeedIdIn(List.of(feed)))
                    .singleElement()
                    .satisfies(count -> {
                        assertThat(count.feedId()).isEqualTo(feed);
                        assertThat(count.count()).isEqualTo(2);
                    });
        }
    }

    @Nested
    class 탈퇴하면_내_댓글과_내_피드에_달린_댓글을_지운다 {

        @Test
        void 남의_피드에_남이_단_댓글은_남긴다() {
            UUID myFeed = saveBenchFeed(me, bench);
            UUID otherFeed = saveBenchFeed(other, bench);
            feedCommentRepository.save(new FeedComment(myFeed, other, FeedFixture.COMMENT_CONTENT));
            feedCommentRepository.save(new FeedComment(otherFeed, me, FeedFixture.COMMENT_CONTENT));
            UUID kept = feedCommentRepository.save(new FeedComment(otherFeed, other, FeedFixture.COMMENT_CONTENT)).getId();

            feedCommentRepository.deleteAllInvolvingUser(me);

            assertThat(feedCommentRepository.findLatestPage(PageRequest.of(0, 20)).getContent())
                    .extracting(FeedComment::getId)
                    .containsExactly(kept);
        }
    }
}
