package com.fitset.core.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.social.feed.FeedLike;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedLikeRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    class 피드별_응원_수와_내가_응원한_피드를_고른_피드_안에서_센다 {

        @Test
        void 피드마다_따로_세고_고르지_않은_피드는_빠진다() {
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
            assertThat(feedLikeRepository.countAllByFeedIdIn(List.of(feed, another)).countOf(another)).isEqualTo(1);
        }

        @Test
        void 내가_응원한_피드만_고른다() {
            UUID liked = saveBenchFeed(other, bench);
            UUID likedByOther = saveBenchFeed(other, bench);
            feedLikeRepository.save(new FeedLike(liked, me));
            feedLikeRepository.save(new FeedLike(likedByOther, other));

            assertThat(feedLikeRepository.findFeedIdsLikedBy(me, List.of(liked, likedByOther))).containsExactly(liked);
        }
    }

    @Nested
    class 탈퇴하면_내_응원과_내_피드가_받은_응원을_지운다 {

        @Test
        void 남의_피드에_남이_한_응원은_남긴다() {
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
