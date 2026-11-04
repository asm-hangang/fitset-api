package com.fitset.domain.social.feed.reaction;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.global.config.RedisTestContainerConfig;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({RedisTestContainerConfig.class, FeedReactionDeltaRepository.class})
@DisplayName("피드 반응 증감 리포지토리")
class FeedReactionDeltaRepositoryTest {

    @Autowired
    FeedReactionDeltaRepository feedReactionDeltaRepository;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final UUID feed = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @BeforeEach
    void clear() {
        redisTemplate.delete(List.of("feed-reaction:{delta}:pending", "feed-reaction:{delta}:flushing",
                "feed-reaction:{delta}:touched", "feed-reaction:{delta}:lock"));
    }

    @Nested
    @DisplayName("증감을 쌓고 읽을 때")
    class AddAndFind {

        @Test
        @DisplayName("좋아요·댓글 증감을 피드별로 더해 읽고, 증감이 없는 피드는 0 이다")
        void sumsDeltasPerFeed() {
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 1);
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 1);
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, -1);
            feedReactionDeltaRepository.add(feed, FeedReaction.COMMENT, 2);

            assertThat(feedReactionDeltaRepository.findAllByFeedIdIn(List.of(feed, other))).containsExactly(
                    new FeedReactionCount(feed, 1, 2),
                    new FeedReactionCount(other, 0, 0));
        }

        @Test
        @DisplayName("반영 중인 증감과 그 뒤에 들어온 증감을 함께 더해 읽는다")
        void includesFlushingDeltas() {
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 3);
            feedReactionDeltaRepository.startFlush(UUID.randomUUID());

            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 1);

            assertThat(feedReactionDeltaRepository.findAllByFeedIdIn(List.of(feed)))
                    .containsExactly(new FeedReactionCount(feed, 4, 0));
        }
    }

    @Nested
    @DisplayName("반영할 때")
    class Flush {

        @Test
        @DisplayName("쌓인 증감을 묶음 id 와 함께 반영 중으로 옮기고, 그 뒤 증감은 다음 반영으로 넘긴다")
        void movesPendingToFlushingWithBatchId() {
            UUID batchId = UUID.randomUUID();
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 2);
            feedReactionDeltaRepository.add(feed, FeedReaction.COMMENT, -1);
            feedReactionDeltaRepository.add(other, FeedReaction.LIKE, 1);

            FeedReactionFlushBatch batch = feedReactionDeltaRepository.startFlush(batchId).orElseThrow();
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 5);
            feedReactionDeltaRepository.finishFlush();

            assertThat(batch.batchId()).isEqualTo(batchId);
            assertThat(batch.deltas()).containsExactlyInAnyOrder(
                    new FeedReactionCount(feed, 2, -1),
                    new FeedReactionCount(other, 1, 0));
            assertThat(feedReactionDeltaRepository.startFlush(UUID.randomUUID()).orElseThrow().deltas())
                    .containsExactly(new FeedReactionCount(feed, 5, 0));
        }

        @Test
        @DisplayName("지난 반영의 정리가 안 됐으면 새로 옮기지 않고 같은 묶음 id 로 다시 돌려준다")
        void retriesUnfinishedFlushWithSameBatchId() {
            UUID firstBatchId = UUID.randomUUID();
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 2);
            feedReactionDeltaRepository.startFlush(firstBatchId);
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 1);

            FeedReactionFlushBatch retried = feedReactionDeltaRepository.startFlush(UUID.randomUUID()).orElseThrow();

            assertThat(retried.batchId()).isEqualTo(firstBatchId);
            assertThat(retried.deltas()).containsExactly(new FeedReactionCount(feed, 2, 0));
        }

        @Test
        @DisplayName("쌓인 증감이 없으면 반영할 묶음이 없다")
        void emptyWhenNothingPending() {
            assertThat(feedReactionDeltaRepository.startFlush(UUID.randomUUID())).isEmpty();
        }

        @Test
        @DisplayName("읽을 수 없는 증감은 건너뛰고 나머지를 반영한다")
        void skipsUnreadableField() {
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 1);
            redisTemplate.opsForHash().put("feed-reaction:{delta}:pending", "broken", "x");

            assertThat(feedReactionDeltaRepository.startFlush(UUID.randomUUID()).orElseThrow().deltas())
                    .containsExactly(new FeedReactionCount(feed, 1, 0));
        }
    }

    @Nested
    @DisplayName("락과 보정 대상을 다룰 때")
    class LockAndTouched {

        @Test
        @DisplayName("락은 한 번에 하나만 잡히고, 다른 토큰으로는 풀리지 않는다")
        void lockIsExclusive() {
            String token = feedReactionDeltaRepository.lock().orElseThrow();

            assertThat(feedReactionDeltaRepository.lock()).isEmpty();
            feedReactionDeltaRepository.unlock("other-token");
            assertThat(feedReactionDeltaRepository.lock()).isEmpty();
            feedReactionDeltaRepository.unlock(token);
            assertThat(feedReactionDeltaRepository.lock()).isPresent();
        }

        @Test
        @DisplayName("반응이 생긴 피드는 보정 대상으로 모였다가 한 번씩 꺼내진다")
        void collectsTouchedFeeds() {
            feedReactionDeltaRepository.add(feed, FeedReaction.LIKE, 1);
            feedReactionDeltaRepository.add(feed, FeedReaction.COMMENT, 1);
            feedReactionDeltaRepository.touchAll(List.of(other));

            assertThat(feedReactionDeltaRepository.popTouched(10)).containsExactlyInAnyOrder(feed, other);
            assertThat(feedReactionDeltaRepository.popTouched(10)).isEmpty();
        }

        @Test
        @DisplayName("보정 대상으로 넣을 피드가 없으면 아무 일도 하지 않는다")
        void ignoresEmptyTouch() {
            feedReactionDeltaRepository.touchAll(List.of());

            assertThat(feedReactionDeltaRepository.popTouched(10)).isEmpty();
        }
    }
}
