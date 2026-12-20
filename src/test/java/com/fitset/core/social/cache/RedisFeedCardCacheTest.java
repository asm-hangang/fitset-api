package com.fitset.core.social.cache;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.FeedWorkoutCard;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.config.RedisTestContainerConfig;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

@DataRedisTest
@Import({RedisTestContainerConfig.class, RedisFeedCardCache.class})
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@DisplayName("피드 카드 캐시")
@Tag("integration")
class RedisFeedCardCacheTest {

    @Autowired
    RedisFeedCardCache redisFeedCardCache;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Autowired
    JsonMapper jsonMapper;

    private FeedCard cardOf(String content) {
        Workout workout = FeedFixture.benchWorkout(UUID.randomUUID());
        Feed feed = FeedFixture.feedOf(workout, FeedVisibility.PUBLIC, true);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(feed, "content", content);
        ReflectionTestUtils.setField(feed, "createdAt", Instant.parse("2026-11-01T10:15:30.123456Z"));
        return FeedCard.of(feed, workout, new ExerciseMuscles(List.of()), List.of());
    }

    @Nested
    @DisplayName("채우고 읽을 때")
    class SaveAndFind {

        @Test
        @DisplayName("요청한 피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyForNoIds() {
            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of())).isEmpty();
        }

        @Test
        @DisplayName("기존 JSON과 새 카드를 요청 순서대로 읽고 누락·무효화·손상된 값은 건너뛴다")
        void readsMixedEntriesInRequestOrder() {
            FeedCard existing = cardOf("오늘의 운동 💪");
            FeedCard saved = cardOf("두 번째 운동");
            UUID invalidated = UUID.randomUUID();
            UUID malformed = UUID.randomUUID();
            UUID jsonNull = UUID.randomUUID();
            redisTemplate
                    .opsForValue()
                    .set("feed-card:v1:" + existing.feedId(), jsonMapper.writeValueAsString(existing));
            redisTemplate.opsForValue().set("feed-card:v1:" + malformed, "{");
            redisTemplate.opsForValue().set("feed-card:v1:" + jsonNull, "null");
            redisFeedCardCache.invalidateAll(List.of(invalidated));
            redisFeedCardCache.saveAllIfAbsent(List.of(saved));

            List<FeedCard> cards = redisFeedCardCache.findAllByFeedIdIn(List.of(
                    saved.feedId(),
                    UUID.randomUUID(),
                    invalidated,
                    malformed,
                    jsonNull,
                    existing.feedId(),
                    saved.feedId()));

            assertThat(cards).containsExactly(saved, existing, saved);
        }

        @Test
        @DisplayName("저장한 카드를 그대로 읽고 없는 카드는 빠진다")
        void readsSavedCardsOnly() {
            FeedCard saved = cardOf("오운완");

            redisFeedCardCache.saveAllIfAbsent(List.of(saved));

            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of(saved.feedId(), UUID.randomUUID())))
                    .containsExactly(saved);
        }

        @Test
        @DisplayName("본문·최고 중량이 없고 근육이 있는 카드도 소수점 자리와 마이크로초까지 그대로 읽힌다")
        void roundTripsNullsMusclesAndPrecision() {
            FeedWorkoutCard workout = new FeedWorkoutCard(
                    UUID.randomUUID(),
                    "금요일 저녁 가슴 운동",
                    Instant.parse("2026-11-01T09:00:00.000001Z"),
                    3600,
                    2,
                    6,
                    new BigDecimal("1250.50"),
                    null,
                    List.of(new FeedWorkoutCard.Muscle(UUID.randomUUID(), "가슴", 100)),
                    List.of(new FeedWorkoutCard.Muscle(UUID.randomUUID(), "삼두", 40)));
            FeedCard card = new FeedCard(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    FeedVisibility.PRIVATE,
                    false,
                    true,
                    Instant.parse("2026-11-01T10:15:30.123456Z"),
                    workout);

            redisFeedCardCache.saveAllIfAbsent(List.of(card));

            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of(card.feedId())))
                    .containsExactly(card);
        }

        @Test
        @DisplayName("읽을 수 없는 값이 들어 있으면 없는 카드로 보고 넘어간다")
        void treatsUnreadableValueAsMissing() {
            UUID feedId = UUID.randomUUID();
            redisTemplate.opsForValue().set("feed-card:v1:" + feedId, "{\"feedId\":1}");

            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of(feedId))).isEmpty();
        }

        @Test
        @DisplayName("이미 있는 카드는 덮어쓰지 않고 하루 뒤 만료된다")
        void doesNotOverwriteAndExpiresInADay() {
            FeedCard first = cardOf("처음");
            FeedCard later = new FeedCard(
                    first.feedId(),
                    first.userId(),
                    "나중",
                    first.visibility(),
                    first.hideWeight(),
                    first.hideHeartRate(),
                    first.createdAt(),
                    first.workout());

            redisFeedCardCache.saveAllIfAbsent(List.of(first));
            redisFeedCardCache.saveAllIfAbsent(List.of(later));

            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of(first.feedId())))
                    .containsExactly(first);
            assertThat(redisTemplate.getExpire("feed-card:v1:" + first.feedId(), TimeUnit.SECONDS))
                    .isBetween(
                            Duration.ofDays(1).minusMinutes(1).toSeconds(),
                            Duration.ofDays(1).toSeconds());
        }
    }

    @Nested
    @DisplayName("무효화할 때")
    class Invalidate {

        @Test
        @DisplayName("무효화한 카드는 없는 것으로 읽힌다")
        void invalidatedCardIsMissing() {
            FeedCard card = cardOf("오운완");
            redisFeedCardCache.saveAllIfAbsent(List.of(card));

            redisFeedCardCache.invalidateAll(List.of(card.feedId()));

            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of(card.feedId())))
                    .isEmpty();
        }

        @Test
        @DisplayName("무효화 직후 30초 동안은 무효화 전에 DB 에서 읽은 옛 카드로 다시 채워지지 않는다")
        void staleFillIsBlockedRightAfterInvalidation() {
            FeedCard stale = cardOf("수정 전");

            redisFeedCardCache.invalidateAll(List.of(stale.feedId()));
            redisFeedCardCache.saveAllIfAbsent(List.of(stale));

            assertThat(redisFeedCardCache.findAllByFeedIdIn(List.of(stale.feedId())))
                    .isEmpty();
            assertThat(redisTemplate.getExpire("feed-card:v1:" + stale.feedId(), TimeUnit.SECONDS))
                    .isBetween(25L, 30L);
        }
    }
}
