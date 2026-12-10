package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.support.RepositoryTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 좋아요 리포지토리")
class FeedLikeRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    @DisplayName("고른 피드 안에서 응원을 셀 때")
    class CountAndFindInFeeds {

        @Test
        @DisplayName("피드마다 따로 세고 고르지 않은 피드는 빠진다")
        void countsPerFeedExcludingUnselected() {
            UUID feed = saveBenchFeed(other, bench);
            UUID another = saveBenchFeed(other, bench);
            feedLikeRepository.save(new FeedLike(feed, me));
            feedLikeRepository.save(new FeedLike(feed, other));
            feedLikeRepository.save(new FeedLike(another, me));

            assertThat(feedLikeRepository.countAllByFeedIdIn(List.of(feed)))
                    .singleElement()
                    .satisfies(count -> {
                        assertThat(count.feedId()).isEqualTo(feed);
                        assertThat(count.count()).isEqualTo(2);
                    });
            assertThat(new FeedCounts(feedLikeRepository.countAllByFeedIdIn(List.of(feed, another))).countOf(another))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("내가 응원한 피드만 고른다")
        void findsOnlyFeedsLikedByMe() {
            UUID liked = saveBenchFeed(other, bench);
            UUID likedByOther = saveBenchFeed(other, bench);
            feedLikeRepository.save(new FeedLike(liked, me));
            feedLikeRepository.save(new FeedLike(likedByOther, other));

            assertThat(feedLikeRepository.findFeedIdsLikedBy(me, List.of(liked, likedByOther)))
                    .containsExactly(liked);
        }
    }

    @Nested
    @DisplayName("사용자가 얽힌 응원을 지울 때")
    class DeleteAllInvolvingUser {

        @Test
        @DisplayName("남의 피드에 남이 한 응원은 남긴다")
        void keepsUnrelatedLikes() {
            UUID myFeed = saveBenchFeed(me, bench);
            UUID otherFeed = saveBenchFeed(other, bench);
            feedLikeRepository.save(new FeedLike(myFeed, other));
            feedLikeRepository.save(new FeedLike(otherFeed, me));
            feedLikeRepository.save(new FeedLike(otherFeed, UUID.randomUUID()));

            feedLikeRepository.deleteAllInvolvingUser(me);

            assertThat(feedLikeRepository.countAllByFeedIdIn(List.of(myFeed, otherFeed)))
                    .singleElement()
                    .satisfies(count -> {
                        assertThat(count.feedId()).isEqualTo(otherFeed);
                        assertThat(count.count()).isEqualTo(1);
                    });
        }
    }
}
