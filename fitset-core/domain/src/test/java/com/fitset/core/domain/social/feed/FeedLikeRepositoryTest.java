package com.fitset.core.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class FeedLikeRepositoryTest extends RepositoryTestSupport {

    @Autowired
    FeedLikeRepository feedLikeRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = ExercisePersister.persistBenchPress(em);
    }

    @Nested
    class 피드별_응원_수와_내가_응원한_피드를_고른_피드_안에서_센다 {

        @Test
        void 피드마다_따로_세고_고르지_않은_피드는_빠진다() {
            UUID feed = FeedPersister.persistBenchFeed(em, other, bench);
            UUID another = FeedPersister.persistBenchFeed(em, other, bench);
            FeedPersister.persistLike(em, feed, me);
            FeedPersister.persistLike(em, feed, other);
            FeedPersister.persistLike(em, another, me);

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
            UUID liked = FeedPersister.persistBenchFeed(em, other, bench);
            UUID likedByOther = FeedPersister.persistBenchFeed(em, other, bench);
            FeedPersister.persistLike(em, liked, me);
            FeedPersister.persistLike(em, likedByOther, other);

            assertThat(feedLikeRepository.findFeedIdsLikedBy(me, List.of(liked, likedByOther))).containsExactly(liked);
        }
    }

    @Nested
    class 탈퇴하면_내_응원과_내_피드가_받은_응원을_지운다 {

        @Test
        void 남의_피드에_남이_한_응원은_남긴다() {
            UUID myFeed = FeedPersister.persistBenchFeed(em, me, bench);
            UUID otherFeed = FeedPersister.persistBenchFeed(em, other, bench);
            FeedPersister.persistLike(em, myFeed, other);
            FeedPersister.persistLike(em, otherFeed, me);
            FeedPersister.persistLike(em, otherFeed, UUID.randomUUID());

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
