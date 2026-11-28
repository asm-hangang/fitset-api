package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("피드 댓글 리포지토리")
class FeedCommentRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    @DisplayName("피드 댓글을 조회할 때")
    class FindAllByFeedIdAndUserIdNotIn {

        @Test
        @DisplayName("고른 사람의 댓글과 다른 피드 댓글은 빠진다")
        void excludesSelectedUsersAndOtherFeeds() {
            UUID feed = saveBenchFeed(me, bench);
            UUID anotherFeed = saveBenchFeed(me, bench);
            UUID blocked = UUID.randomUUID();
            UUID first = feedCommentRepository
                    .save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            feedCommentRepository.save(new FeedComment(feed, blocked, FeedFixture.COMMENT_CONTENT));
            UUID second = feedCommentRepository
                    .save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT))
                    .getId();
            feedCommentRepository.save(new FeedComment(anotherFeed, other, FeedFixture.COMMENT_CONTENT));

            assertThat(feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                            feed, List.of(blocked)))
                    .extracting(FeedComment::getId)
                    .containsExactly(first, second);
        }
    }

    @Nested
    @DisplayName("최신 댓글 페이지를 조회할 때")
    class FindLatestPage {

        @Test
        @DisplayName("최신순으로 준다")
        void returnsLatestFirst() {
            UUID feed = saveBenchFeed(me, bench);
            UUID older = feedCommentRepository
                    .save(new FeedComment(feed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();
            UUID newer = feedCommentRepository
                    .save(new FeedComment(feed, me, FeedFixture.COMMENT_CONTENT))
                    .getId();

            assertThat(feedCommentRepository
                            .findLatestPage(PageRequest.of(0, 20))
                            .getContent())
                    .extracting(FeedComment::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    @DisplayName("피드별 댓글 수를 셀 때")
    class CountAllByFeedIdIn {

        @Test
        @DisplayName("피드마다 따로 세고 고르지 않은 피드는 빠진다")
        void countsPerFeedExcludingUnselected() {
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
    @DisplayName("사용자가 얽힌 댓글을 지울 때")
    class DeleteAllInvolvingUser {

        @Test
        @DisplayName("남의 피드에 남이 단 댓글은 남긴다")
        void keepsUnrelatedComments() {
            UUID myFeed = saveBenchFeed(me, bench);
            UUID otherFeed = saveBenchFeed(other, bench);
            feedCommentRepository.save(new FeedComment(myFeed, other, FeedFixture.COMMENT_CONTENT));
            feedCommentRepository.save(new FeedComment(otherFeed, me, FeedFixture.COMMENT_CONTENT));
            UUID kept = feedCommentRepository
                    .save(new FeedComment(otherFeed, other, FeedFixture.COMMENT_CONTENT))
                    .getId();

            feedCommentRepository.deleteAllInvolvingUser(me);

            assertThat(feedCommentRepository
                            .findLatestPage(PageRequest.of(0, 20))
                            .getContent())
                    .extracting(FeedComment::getId)
                    .containsExactly(kept);
        }
    }
}
