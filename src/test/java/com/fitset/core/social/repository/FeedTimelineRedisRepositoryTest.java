package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.TimelineEntry;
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
        feedTimelineRedisRepository.rebuild(owner, List.of(entries));
    }

    private long ttlSecondsOf(UUID userId) {
        return redisTemplate.getExpire(keyOf(userId), TimeUnit.SECONDS);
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
            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10))
                    .containsExactly(newer.feedId(), older.feedId());
        }

        @Test
        @DisplayName("같은 사용자를 두 번 다시 채워도 같은 피드는 한 번만 들어간다")
        void rebuildingTwiceKeepsEachFeedOnce() {
            TimelineEntry older = entryAt(1);
            TimelineEntry newer = entryAt(2);

            rebuild(older, newer);
            rebuild(older, newer);

            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10))
                    .containsExactly(newer.feedId(), older.feedId());
        }

        @Test
        @DisplayName("최신 100개만 남기고 7일 뒤 만료된다")
        void keepsNewestCapacityWithTtl() {
            List<TimelineEntry> entries = IntStream.rangeClosed(1, FeedTimelineRedisRepository.CAPACITY + 1)
                    .mapToObj(FeedTimelineRedisRepositoryTest.this::entryAt)
                    .toList();

            rebuild(entries.toArray(TimelineEntry[]::new));

            List<UUID> feedIds = feedTimelineRedisRepository.findFeedIds(owner, 0, 200);
            assertThat(feedIds)
                    .hasSize(FeedTimelineRedisRepository.CAPACITY)
                    .doesNotContain(entries.getFirst().feedId())
                    .startsWith(entries.getLast().feedId());
            assertThat(ttlSecondsOf(owner))
                    .isBetween(
                            Duration.ofDays(7).minusMinutes(1).toSeconds(),
                            Duration.ofDays(7).toSeconds());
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
        @DisplayName("준비된 타임라인에는 맨 앞에 넣고 만료 시간을 건드리지 않는다")
        void pushesToReadyTimelineKeepingTtl() {
            TimelineEntry old = entryAt(1);
            rebuild(old);
            TimelineEntry created = entryAt(2);

            feedTimelineRedisRepository.pushToAll(List.of(owner), created);

            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10))
                    .containsExactly(created.feedId(), old.feedId());
            assertThat(feedTimelineRedisRepository.isReady(owner)).isTrue();
            assertThat(ttlSecondsOf(owner))
                    .isBetween(
                            Duration.ofDays(7).minusMinutes(1).toSeconds(),
                            Duration.ofDays(7).toSeconds());
        }

        @Test
        @DisplayName("타임라인이 없는 사용자에게는 준비되지 않은 채 10초 뒤 사라지는 타임라인만 남긴다")
        void leavesShortLivedPartialTimelineForInactiveUser() {
            UUID inactive = UUID.randomUUID();

            feedTimelineRedisRepository.pushToAll(List.of(inactive), entryAt(1));
            feedTimelineRedisRepository.pushToAll(List.of(inactive), entryAt(2));

            assertThat(feedTimelineRedisRepository.isReady(inactive)).isFalse();
            assertThat(ttlSecondsOf(inactive)).isBetween(1L, 10L);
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
        @DisplayName("다시 채우기 전에 들어온 피드는 DB 에서 읽은 목록과 합쳐져 빠지지 않고, 타임라인은 준비 상태가 된다")
        void keepsFeedPushedBeforeRebuildFinishes() {
            TimelineEntry readFromDatabase = entryAt(1);
            TimelineEntry createdMeanwhile = entryAt(2);

            feedTimelineRedisRepository.pushToAll(List.of(owner), createdMeanwhile);
            rebuild(readFromDatabase);

            assertThat(feedTimelineRedisRepository.isReady(owner)).isTrue();
            assertThat(feedTimelineRedisRepository.findFeedIds(owner, 0, 10))
                    .containsExactly(createdMeanwhile.feedId(), readFromDatabase.feedId());
            assertThat(ttlSecondsOf(owner))
                    .isBetween(
                            Duration.ofDays(7).minusMinutes(1).toSeconds(),
                            Duration.ofDays(7).toSeconds());
        }
    }

    @Nested
    @DisplayName("지울 때")
    class Remove {

        @Test
        @DisplayName("타임라인을 지우면 준비 상태가 아니다")
        void deletesTimeline() {
            rebuild(entryAt(1));

            feedTimelineRedisRepository.deleteByUserId(owner);

            assertThat(feedTimelineRedisRepository.isReady(owner)).isFalse();
            assertThat(redisTemplate.hasKey(keyOf(owner))).isFalse();
        }
    }

    private static String keyOf(UUID userId) {
        return "timeline:{" + userId + "}";
    }
}
