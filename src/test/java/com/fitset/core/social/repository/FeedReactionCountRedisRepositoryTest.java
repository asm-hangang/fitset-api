package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.global.config.RedisTestContainerConfig;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({RedisTestContainerConfig.class, FeedReactionCountRedisRepository.class})
@DisplayName("피드 반응 수 Redis 리포지토리")
class FeedReactionCountRedisRepositoryTest {

    @Autowired
    FeedReactionCountRedisRepository feedReactionCountRedisRepository;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final UUID feed = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @BeforeEach
    void clear() {
        redisTemplate.delete(List.of(
                "feed-reaction:{dirty}:pending",
                "feed-reaction:{dirty}:flushing",
                "feed-reaction:touched",
                "feed-reaction:lock"));
    }

    @Nested
    @DisplayName("수를 쌓고 읽을 때")
    class AddAndFind {

        @Test
        @DisplayName("캐시에 없으면 컬럼 값에서 시작해 증감을 더하고, 있으면 캐시 값에 더한다")
        void startsFromPersistedCountOnce() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 10, 3), FeedReaction.LIKE, 1);
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 10, 3), FeedReaction.LIKE, 1);
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 10, 3), FeedReaction.COMMENT, -1);

            assertThat(feedReactionCountRedisRepository.findAllByFeedIdIn(List.of(feed)))
                    .containsExactly(new FeedReactionCount(feed, 12, 2));
        }

        @Test
        @DisplayName("캐시에 없는 피드는 돌려주지 않는다")
        void omitsMissingFeeds() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);

            assertThat(feedReactionCountRedisRepository.findAllByFeedIdIn(List.of(other, feed)))
                    .containsExactly(new FeedReactionCount(feed, 1, 0));
        }

        @Test
        @DisplayName("컬럼에서 읽은 수는 캐시에 없을 때만 채우고, 하루 뒤 만료된다")
        void savesOnlyIfAbsent() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 5, 0), FeedReaction.LIKE, 1);

            feedReactionCountRedisRepository.saveAllIfAbsent(
                    List.of(new FeedReactionCount(feed, 5, 0), new FeedReactionCount(other, 7, 2)));

            assertThat(feedReactionCountRedisRepository.findAllByFeedIdIn(List.of(feed, other)))
                    .containsExactly(new FeedReactionCount(feed, 6, 0), new FeedReactionCount(other, 7, 2));
            assertThat(redisTemplate.getExpire("feed-reaction:count:" + other, TimeUnit.HOURS))
                    .isBetween(23L, 24L);
        }

        @Test
        @DisplayName("지운 피드는 캐시에서 사라진다")
        void deletes() {
            feedReactionCountRedisRepository.saveAllIfAbsent(
                    List.of(new FeedReactionCount(feed, 5, 0), new FeedReactionCount(other, 7, 2)));

            feedReactionCountRedisRepository.deleteAllByFeedIdIn(List.of(feed));

            assertThat(feedReactionCountRedisRepository.findAllByFeedIdIn(List.of(feed, other)))
                    .containsExactly(new FeedReactionCount(other, 7, 2));
        }
    }

    @Nested
    @DisplayName("반영할 때")
    class Flush {

        @Test
        @DisplayName("수가 바뀐 피드의 현재 수를 돌려주고, 그 뒤에 바뀐 피드는 다음 반영으로 넘긴다")
        void returnsCountsOfDirtyFeeds() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 10, 0), FeedReaction.LIKE, 2);
            feedReactionCountRedisRepository.saveAllIfAbsent(List.of(new FeedReactionCount(other, 7, 2)));

            List<FeedReactionCount> flushing = feedReactionCountRedisRepository.startFlush();
            feedReactionCountRedisRepository.add(new FeedReactionCount(other, 7, 2), FeedReaction.COMMENT, 1);
            feedReactionCountRedisRepository.finishFlush();

            assertThat(flushing).containsExactly(new FeedReactionCount(feed, 12, 0));
            assertThat(feedReactionCountRedisRepository.startFlush())
                    .containsExactly(new FeedReactionCount(other, 7, 3));
        }

        @Test
        @DisplayName("지난 반영의 정리가 안 됐으면 새로 옮기지 않고 남은 피드를 지금 수로 다시 돌려준다")
        void retriesUnfinishedFlush() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 2);
            feedReactionCountRedisRepository.startFlush();
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            feedReactionCountRedisRepository.add(new FeedReactionCount(other, 0, 0), FeedReaction.LIKE, 1);

            List<FeedReactionCount> retried = feedReactionCountRedisRepository.startFlush();
            feedReactionCountRedisRepository.finishFlush();

            assertThat(retried).containsExactly(new FeedReactionCount(feed, 3, 0));
            assertThat(feedReactionCountRedisRepository.startFlush())
                    .containsExactlyInAnyOrder(new FeedReactionCount(feed, 3, 0), new FeedReactionCount(other, 1, 0));
        }

        @Test
        @DisplayName("수가 바뀐 피드가 없으면 반영할 것이 없다")
        void emptyWhenNothingDirty() {
            assertThat(feedReactionCountRedisRepository.startFlush()).isEmpty();
        }

        @Test
        @DisplayName("반영 전에 캐시에서 사라진 피드는 건너뛴다")
        void skipsFeedsMissingFromCache() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            feedReactionCountRedisRepository.add(new FeedReactionCount(other, 0, 0), FeedReaction.LIKE, 1);
            feedReactionCountRedisRepository.deleteAllByFeedIdIn(List.of(other));

            assertThat(feedReactionCountRedisRepository.startFlush())
                    .containsExactly(new FeedReactionCount(feed, 1, 0));
        }
    }

    @Nested
    @DisplayName("락과 보정 대상을 다룰 때")
    class LockAndTouched {

        @Test
        @DisplayName("락은 한 번에 하나만 잡히고, 다른 토큰으로는 풀리지 않는다")
        void lockIsExclusive() {
            String token = feedReactionCountRedisRepository.lock().orElseThrow();

            assertThat(feedReactionCountRedisRepository.lock()).isEmpty();
            feedReactionCountRedisRepository.unlock("other-token");
            assertThat(feedReactionCountRedisRepository.lock()).isEmpty();
            feedReactionCountRedisRepository.unlock(token);
            assertThat(feedReactionCountRedisRepository.lock()).isPresent();
        }

        @Test
        @DisplayName("반응이 생긴 피드는 보정 대상으로 모였다가 한 번씩 꺼내진다")
        void collectsTouchedFeeds() {
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            feedReactionCountRedisRepository.add(new FeedReactionCount(feed, 0, 0), FeedReaction.COMMENT, 1);
            feedReactionCountRedisRepository.touchAll(List.of(other));

            assertThat(feedReactionCountRedisRepository.popTouched(10)).containsExactlyInAnyOrder(feed, other);
            assertThat(feedReactionCountRedisRepository.popTouched(10)).isEmpty();
        }

        @Test
        @DisplayName("보정 대상으로 넣을 피드가 없으면 아무 일도 하지 않는다")
        void ignoresEmptyTouch() {
            feedReactionCountRedisRepository.touchAll(List.of());

            assertThat(feedReactionCountRedisRepository.popTouched(10)).isEmpty();
        }
    }
}
