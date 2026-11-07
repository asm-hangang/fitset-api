package com.fitset.domain.social.feed.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.social.feed.domain.TimelineEntry;
import com.fitset.global.config.RedisTestContainerConfig;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({RedisTestContainerConfig.class, FeedTimelineRedisRepository.class})
@DisplayName("피드 타임라인 리포지토리")
class FeedTimelineRedisRepositoryTest {

    @Autowired
    FeedTimelineRedisRepository feedTimelineRedisRepository;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final UUID owner = UUID.randomUUID();
    private final Instant base = Instant.parse("2026-11-01T00:00:00Z");

    private TimelineEntry entryAt(long secondsAfterBase) {
        return new TimelineEntry(UUID.randomUUID(), base.plusSeconds(secondsAfterBase));
    }

    private void rebuild(TimelineEntry... entries) {
        String token = feedTimelineRedisRepository.startRebuild(owner);
        feedTimelineRedisRepository.finishRebuild(owner, token, List.of(entries));
    }

    @Nested
    @DisplayName("다시 채울 때")
    class Rebuild {

        @Test
        @DisplayName("다시 채운 타임라인은 준비 상태가 되고 최신순으로 읽힌다")
        void readsNewestFirstAfterRebuild() {
            TimelineEntry older = entryAt(1);
            TimelineEntry newer = entryAt(2);

            rebuild(older, newer);

            assertThat(feedTimelineRedisRepository.isReady(owner)).isTrue();
            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10)).containsExactly(newer.feedId(), older.feedId());
        }

        @Test
        @DisplayName("다시 채우는 중에는 준비 상태가 아니다")
        void notReadyWhileRebuilding() {
            feedTimelineRedisRepository.startRebuild(owner);

            assertThat(feedTimelineRedisRepository.isReady(owner)).isFalse();
        }

        @Test
        @DisplayName("더 늦게 시작한 재구축이 있으면 먼저 시작한 쪽은 쓰지 않고 실패를 알린다")
        void earlierRebuildIsSuperseded() {
            String earlier = feedTimelineRedisRepository.startRebuild(owner);
            String later = feedTimelineRedisRepository.startRebuild(owner);
            TimelineEntry stale = entryAt(1);
            TimelineEntry fresh = entryAt(2);

            boolean earlierFinished = feedTimelineRedisRepository.finishRebuild(owner, earlier, List.of(stale));
            boolean laterFinished = feedTimelineRedisRepository.finishRebuild(owner, later, List.of(fresh));

            assertThat(earlierFinished).isFalse();
            assertThat(laterFinished).isTrue();
            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10)).containsExactly(fresh.feedId());
        }

        @Test
        @DisplayName("다시 채우는 사이 타임라인이 지워지면(팔로우 변경) 옛 팔로잉으로 읽은 목록을 쓰지 않는다")
        void rebuildAfterResetIsDiscarded() {
            String token = feedTimelineRedisRepository.startRebuild(owner);
            feedTimelineRedisRepository.deleteByUserId(owner);

            boolean finished = feedTimelineRedisRepository.finishRebuild(owner, token, List.of(entryAt(1)));

            assertThat(finished).isFalse();
            assertThat(feedTimelineRedisRepository.isReady(owner)).isFalse();
            assertThat(redisTemplate.hasKey(keyOf(owner))).isFalse();
        }

        @Test
        @DisplayName("최신 100개만 남기고 7일 뒤 만료된다")
        void keepsNewestCapacityWithTtl() {
            List<TimelineEntry> entries = IntStream.rangeClosed(1, FeedTimelineRedisRepository.CAPACITY + 1)
                    .mapToObj(FeedTimelineRedisRepositoryTest.this::entryAt)
                    .toList();

            rebuild(entries.toArray(TimelineEntry[]::new));

            List<UUID> feedIds = feedTimelineRedisRepository.findFeedIds(owner, 0, 200);
            assertThat(feedIds).hasSize(FeedTimelineRedisRepository.CAPACITY)
                    .doesNotContain(entries.getFirst().feedId())
                    .startsWith(entries.getLast().feedId());
            assertThat(redisTemplate.getExpire(keyOf(owner), TimeUnit.SECONDS)).isBetween(Duration.ofDays(7).minusMinutes(1).toSeconds(), Duration.ofDays(7).toSeconds());
        }

        @Test
        @DisplayName("채울 피드가 없으면 키를 만들지 않아 다음 조회도 다시 채운다")
        void leavesNoKeyWhenEmpty() {
            rebuild();

            assertThat(feedTimelineRedisRepository.isReady(owner)).isFalse();
            assertThat(redisTemplate.hasKey(keyOf(owner))).isFalse();
        }
    }

    @Nested
    @DisplayName("새 피드를 넣을 때")
    class PushToAll {

        @Test
        @DisplayName("타임라인이 있는 사용자에게만 넣고 없는 사용자는 건너뛴다")
        void pushesOnlyToExistingTimelines() {
            UUID inactive = UUID.randomUUID();
            TimelineEntry old = entryAt(1);
            rebuild(old);
            TimelineEntry created = entryAt(2);

            feedTimelineRedisRepository.pushToAll(List.of(owner, inactive), created);

            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10)).containsExactly(created.feedId(), old.feedId());
            assertThat(redisTemplate.hasKey(keyOf(inactive))).isFalse();
        }

        @Test
        @DisplayName("넣은 뒤에도 최신 100개만 남긴다")
        void trimsToCapacity() {
            List<TimelineEntry> entries = IntStream.rangeClosed(1, FeedTimelineRedisRepository.CAPACITY)
                    .mapToObj(FeedTimelineRedisRepositoryTest.this::entryAt)
                    .toList();
            rebuild(entries.toArray(TimelineEntry[]::new));

            feedTimelineRedisRepository.pushToAll(List.of(owner), entryAt(1000));

            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 200))
                    .hasSize(FeedTimelineRedisRepository.CAPACITY)
                    .doesNotContain(entries.getFirst().feedId());
        }

        @Test
        @DisplayName("다시 채우는 중에 들어온 피드는 DB 에서 읽은 목록과 합쳐져 빠지지 않는다")
        void keepsFeedPushedDuringRebuild() {
            TimelineEntry readFromDatabase = entryAt(1);
            TimelineEntry createdMeanwhile = entryAt(2);
            String token = feedTimelineRedisRepository.startRebuild(owner);

            feedTimelineRedisRepository.pushToAll(List.of(owner), createdMeanwhile);
            feedTimelineRedisRepository.finishRebuild(owner, token, List.of(readFromDatabase));

            assertThat(feedTimelineRedisRepository.isReady(owner)).isTrue();
            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10))
                    .containsExactly(createdMeanwhile.feedId(), readFromDatabase.feedId());
            assertThat(redisTemplate.getExpire(keyOf(owner), TimeUnit.SECONDS)).isBetween(Duration.ofDays(7).minusMinutes(1).toSeconds(), Duration.ofDays(7).toSeconds());
        }

        @Test
        @DisplayName("다시 채우기가 끝나지 못하면 그동안 넣은 피드만 든 타임라인은 재구축 표시와 함께 곧 만료된다")
        void unfinishedRebuildExpiresSoon() {
            feedTimelineRedisRepository.startRebuild(owner);

            feedTimelineRedisRepository.pushToAll(List.of(owner), entryAt(1));

            assertThat(feedTimelineRedisRepository.isReady(owner)).isFalse();
            assertThat(redisTemplate.getExpire(keyOf(owner), TimeUnit.SECONDS)).isBetween(1L, 10L);
        }
    }

    @Nested
    @DisplayName("지울 때")
    class Remove {

        @Test
        @DisplayName("타임라인을 지우면 재구축 표시까지 지워 준비 상태가 아니다")
        void deletesTimelineAndRebuildMarker() {
            rebuild(entryAt(1));
            feedTimelineRedisRepository.startRebuild(owner);

            feedTimelineRedisRepository.deleteByUserId(owner);

            assertThat(feedTimelineRedisRepository.isReady(owner)).isFalse();
            assertThat(redisTemplate.hasKey(keyOf(owner) + ":rebuilding")).isFalse();
        }
    }

    private static String keyOf(UUID userId) {
        return "timeline:{" + userId + "}";
    }
}
