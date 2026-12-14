package com.fitset.core.social.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.global.config.RedisTestContainerConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({SimpleMeterRegistry.class, RedisTestContainerConfig.class, RedisFeedReactionCountStore.class})
@DisplayName("피드 반응 수 Redis 저장소")
@Tag("integration")
class RedisFeedReactionCountStoreTest {

    @Autowired
    RedisFeedReactionCountStore redisFeedReactionCountStore;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final UUID feed = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private List<FeedReactionCount> readPending() {
        try (var batch = redisFeedReactionCountStore.beginFlush().orElseThrow()) {
            return batch.items();
        }
    }

    @BeforeEach
    void clear() {
        redisTemplate.delete(List.of(
                "feed-reaction:{dirty}:pending",
                "feed-reaction:{dirty}:flushing",
                "feed-reaction:touched",
                "feed-reaction:reconciling",
                "feed-reaction:lock"));
    }

    @Nested
    @DisplayName("수를 쌓고 읽을 때")
    class AddAndFind {
        @Test
        @DisplayName("동시에 초기화해도 밑수는 한 번만 적용하고 두 종류의 증감을 모두 보존한다")
        void concurrentInitialization() throws Exception {
            var store = redisFeedReactionCountStore;
            var initial = new FeedReactionCount(feed, 10, 5);
            var barrier = new java.util.concurrent.CyclicBarrier(2);
            try (var pool = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
                var like = pool.submit(() -> {
                    barrier.await();
                    store.add(initial, FeedReaction.LIKE, 1);
                    return true;
                });
                var comment = pool.submit(() -> {
                    barrier.await();
                    store.add(initial, FeedReaction.COMMENT, -1);
                    return true;
                });
                like.get();
                comment.get();
            }
            assertThat(readPending()).containsExactly(new FeedReactionCount(feed, 11, 4));
            assertThat(store.claimTouched(store.lock().orElseThrow(), 10)).containsExactly(feed);
        }

        @Test
        @DisplayName("보정 목록 자료형이 잘못되면 수와 반영 목록을 변경하지 않는다")
        void validatesBeforeMutation() {
            String key = "feed-reaction:touched";
            redisTemplate.opsForValue().set(key, "invalid");
            try {
                org.assertj.core.api.Assertions.assertThatThrownBy(() -> redisFeedReactionCountStore.add(
                                new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1))
                        .isInstanceOf(org.springframework.dao.DataAccessException.class);
                assertThat(redisFeedReactionCountStore.findAllByFeedIdIn(List.of(feed)))
                        .isEmpty();
                assertThat(redisTemplate.hasKey("feed-reaction:{dirty}:pending"))
                        .isFalse();
            } finally {
                redisTemplate.delete(key);
            }
        }

        @Test
        @DisplayName("캐시가 없으면 변경하지 않고 있으면 증감과 반영 대상 등록을 함께 처리한다")
        void addsOnlyOnHit() {
            var store = redisFeedReactionCountStore;
            assertThat(store.addIfCached(feed, FeedReaction.LIKE, 1)).isFalse();
            assertThat(readPending()).isEmpty();
            store.saveAllIfAbsent(List.of(new FeedReactionCount(feed, 5, 3)));
            assertThat(store.addIfCached(feed, FeedReaction.COMMENT, -1)).isTrue();
            assertThat(readPending()).containsExactly(new FeedReactionCount(feed, 5, 2));
            assertThat(store.claimTouched(store.lock().orElseThrow(), 1)).containsExactly(feed);
        }

        @Test
        @DisplayName("캐시에 없으면 컬럼 값에서 시작해 증감을 더하고, 있으면 캐시 값에 더한다")
        void startsFromPersistedCountOnce() {
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 10, 3), FeedReaction.LIKE, 1);
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 10, 3), FeedReaction.LIKE, 1);
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 10, 3), FeedReaction.COMMENT, -1);

            assertThat(redisFeedReactionCountStore.findAllByFeedIdIn(List.of(feed)))
                    .containsExactly(new FeedReactionCount(feed, 12, 2));
        }

        @Test
        @DisplayName("캐시에 없는 피드는 돌려주지 않는다")
        void omitsMissingFeeds() {
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);

            assertThat(redisFeedReactionCountStore.findAllByFeedIdIn(List.of(other, feed)))
                    .containsExactly(new FeedReactionCount(feed, 1, 0));
        }

        @Test
        @DisplayName("컬럼에서 읽은 수는 캐시에 없을 때만 채우고, 하루 뒤 만료된다")
        void savesOnlyIfAbsent() {
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 5, 0), FeedReaction.LIKE, 1);

            redisFeedReactionCountStore.saveAllIfAbsent(
                    List.of(new FeedReactionCount(feed, 5, 0), new FeedReactionCount(other, 7, 2)));

            assertThat(redisFeedReactionCountStore.findAllByFeedIdIn(List.of(feed, other)))
                    .containsExactly(new FeedReactionCount(feed, 6, 0), new FeedReactionCount(other, 7, 2));
            assertThat(redisTemplate.getExpire("feed-reaction:count:" + other, TimeUnit.HOURS))
                    .isBetween(23L, 24L);
        }

        @Test
        @DisplayName("지운 피드는 캐시에서 사라진다")
        void deletes() {
            redisFeedReactionCountStore.saveAllIfAbsent(
                    List.of(new FeedReactionCount(feed, 5, 0), new FeedReactionCount(other, 7, 2)));

            redisFeedReactionCountStore.deleteAllByFeedIdIn(List.of(feed));

            assertThat(redisFeedReactionCountStore.findAllByFeedIdIn(List.of(feed, other)))
                    .containsExactly(new FeedReactionCount(other, 7, 2));
        }
    }

    @Nested
    @DisplayName("반영할 때")
    class Flush {

        @Test
        @DisplayName("수가 바뀐 피드의 현재 수를 돌려주고, 그 뒤에 바뀐 피드는 다음 반영으로 넘긴다")
        void returnsCountsOfDirtyFeeds() {
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 10, 0), FeedReaction.LIKE, 2);
            redisFeedReactionCountStore.saveAllIfAbsent(List.of(new FeedReactionCount(other, 7, 2)));

            List<FeedReactionCount> flushing = readPending();
            redisFeedReactionCountStore.add(new FeedReactionCount(other, 7, 2), FeedReaction.COMMENT, 1);
            try (var batch = redisFeedReactionCountStore.beginFlush().orElseThrow()) {
                batch.complete();
            }

            assertThat(flushing).containsExactly(new FeedReactionCount(feed, 12, 0));
            assertThat(readPending()).containsExactly(new FeedReactionCount(other, 7, 3));
        }

        @Test
        @DisplayName("지난 반영의 정리가 안 됐으면 새로 옮기지 않고 남은 피드를 지금 수로 다시 돌려준다")
        void retriesUnfinishedFlush() {
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 2);
            readPending();
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            redisFeedReactionCountStore.add(new FeedReactionCount(other, 0, 0), FeedReaction.LIKE, 1);

            List<FeedReactionCount> retried = readPending();
            try (var batch = redisFeedReactionCountStore.beginFlush().orElseThrow()) {
                batch.complete();
            }

            assertThat(retried).containsExactly(new FeedReactionCount(feed, 3, 0));
            assertThat(readPending())
                    .containsExactlyInAnyOrder(new FeedReactionCount(feed, 3, 0), new FeedReactionCount(other, 1, 0));
        }

        @Test
        @DisplayName("수가 바뀐 피드가 없으면 반영할 것이 없다")
        void emptyWhenNothingDirty() {
            assertThat(readPending()).isEmpty();
        }

        @Test
        @DisplayName("반영 전에 캐시에서 사라진 피드는 건너뛴다")
        void skipsFeedsMissingFromCache() {
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            redisFeedReactionCountStore.add(new FeedReactionCount(other, 0, 0), FeedReaction.LIKE, 1);
            redisFeedReactionCountStore.deleteAllByFeedIdIn(List.of(other));

            assertThat(readPending()).containsExactly(new FeedReactionCount(feed, 1, 0));
        }
    }

    @Nested
    @DisplayName("락과 보정 대상을 다룰 때")
    class LockAndTouched {
        @Test
        @DisplayName("반영 목록을 읽지 못해도 락이 남지 않는다")
        void releasesAfterReadFailure() {
            String key = "feed-reaction:{dirty}:flushing";
            redisTemplate.opsForValue().set(key, "invalid");
            try {
                org.assertj.core.api.Assertions.assertThatThrownBy(redisFeedReactionCountStore::beginFlush)
                        .isInstanceOf(org.springframework.dao.DataAccessException.class);
                assertThat(redisTemplate.hasKey("feed-reaction:lock")).isFalse();
            } finally {
                redisTemplate.delete(key);
            }
        }

        @Test
        @DisplayName("만료된 작업은 후속 작업의 락과 반영 목록을 지우지 못한다")
        void rejectsExpiredOwner() {
            var store = redisFeedReactionCountStore;
            store.add(new FeedReactionCount(feed, 1, 0), FeedReaction.LIKE, 1);
            String old = store.lock().orElseThrow();
            var pending = store.startFlush(old);
            redisTemplate.delete("feed-reaction:lock");
            String current = store.lock().orElseThrow();
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> store.finishFlush(old))
                    .isInstanceOf(IllegalStateException.class);
            store.unlock(old);
            store.verifyOwnership(current);
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> store.verifyOwnership(old))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(store.startFlush(current)).isEqualTo(pending).isNotEmpty();
        }

        @Test
        @DisplayName("중단된 보정은 재시도하고 보정 중 추가로 바뀐 수는 유지한다")
        void retryReconcile() {
            var store = redisFeedReactionCountStore;
            store.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            String old = store.lock().orElseThrow();
            var batch = store.claimTouched(old, 10);
            store.unlock(old);
            String current = store.lock().orElseThrow();
            assertThat(store.claimTouched(current, 10)).containsExactly(feed);
            store.addIfCached(feed, FeedReaction.LIKE, 1);
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> store.finishReconcile(old, batch))
                    .isInstanceOf(IllegalStateException.class);
            store.finishReconcile(current, batch);
            assertThat(store.findAllByFeedIdIn(batch)).containsExactly(new FeedReactionCount(feed, 2, 0));
            assertThat(store.claimTouched(current, 10)).containsExactly(feed);
        }

        @Test
        @DisplayName("락은 한 번에 하나만 잡히고, 다른 토큰으로는 풀리지 않는다")
        void lockIsExclusive() {
            String token = redisFeedReactionCountStore.lock().orElseThrow();

            assertThat(redisFeedReactionCountStore.lock()).isEmpty();
            redisFeedReactionCountStore.unlock("other-token");
            assertThat(redisFeedReactionCountStore.lock()).isEmpty();
            redisFeedReactionCountStore.unlock(token);
            assertThat(redisFeedReactionCountStore.lock()).isPresent();
        }

        @Test
        @DisplayName("반응이 생긴 피드는 보정 대상으로 모였다가 한 번씩 꺼내진다")
        void collectsTouchedFeeds() {
            String token = redisFeedReactionCountStore.lock().orElseThrow();
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 0, 0), FeedReaction.LIKE, 1);
            redisFeedReactionCountStore.add(new FeedReactionCount(feed, 0, 0), FeedReaction.COMMENT, 1);
            redisFeedReactionCountStore.touchAll(List.of(other));

            assertThat(redisFeedReactionCountStore.claimTouched(token, 10)).containsExactlyInAnyOrder(feed, other);
            redisFeedReactionCountStore.finishReconcile(token, List.of(feed, other));
            redisFeedReactionCountStore.unlock(token);
            assertThat(redisFeedReactionCountStore.claimTouched(
                            redisFeedReactionCountStore.lock().orElseThrow(), 10))
                    .isEmpty();
        }

        @Test
        @DisplayName("보정 대상으로 넣을 피드가 없으면 아무 일도 하지 않는다")
        void ignoresEmptyTouch() {
            redisFeedReactionCountStore.touchAll(List.of());

            assertThat(redisFeedReactionCountStore.claimTouched(
                            redisFeedReactionCountStore.lock().orElseThrow(), 10))
                    .isEmpty();
        }
    }
}
