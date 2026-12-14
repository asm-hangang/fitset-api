package com.fitset.core.social.store;

import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RedisFeedReactionCountStore implements FeedReactionCountStore {
    private static final int RECONCILE_CHUNK_SIZE = 500;
    private static final int LOCK_ATTEMPTS = 100;
    private static final Duration LOCK_RETRY_INTERVAL = Duration.ofMillis(100);

    private static final String COUNT_KEY_PREFIX = "feed-reaction:count:";
    private static final String DIRTY_KEY = "feed-reaction:{dirty}:pending";
    private static final String FLUSHING_KEY = "feed-reaction:{dirty}:flushing";
    private static final String TOUCHED_KEY = "feed-reaction:touched";
    private static final String RECONCILING_KEY = "feed-reaction:reconciling";
    private static final String LOCK_KEY = "feed-reaction:lock";
    private static final Duration COUNT_TTL = Duration.ofDays(1);
    private static final Duration LOCK_TTL = Duration.ofSeconds(60);
    private static final RedisScript<Long> UNLOCK = RedisScript.of(
            """
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              return redis.call('DEL', KEYS[1])
            end
            return 0""",
            Long.class);

    private static final RedisScript<Long> ADD = RedisScript.of(
            """
            if #ARGV == 4 and (redis.call('HEXISTS', KEYS[1], 'LIKE') == 0 or redis.call('HEXISTS', KEYS[1], 'COMMENT') == 0) then
                return 0
            end
            for i = 2, 3 do
                local kind = redis.call('TYPE', KEYS[i]).ok
                if kind ~= 'none' and kind ~= 'set' then
                    return redis.error_reply('invalid reaction tracking set')
                end
            end
            if #ARGV == 6 then
                redis.call('HSETNX', KEYS[1], 'LIKE', ARGV[5])
                redis.call('HSETNX', KEYS[1], 'COMMENT', ARGV[6])
            end
            redis.call('HINCRBY', KEYS[1], ARGV[1], ARGV[2])
            redis.call('EXPIRE', KEYS[1], ARGV[3])
            redis.call('SADD', KEYS[2], ARGV[4])
            redis.call('SADD', KEYS[3], ARGV[4])
            return 1
            """,
            Long.class);

    private final MeterRegistry meterRegistry;
    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean addIfCached(UUID feedId, FeedReaction reaction, long delta) {
        return Long.valueOf(1)
                .equals(redisTemplate.execute(
                        ADD,
                        trackingKeys(feedId),
                        reaction.name(),
                        Long.toString(delta),
                        Long.toString(COUNT_TTL.toSeconds()),
                        feedId.toString()));
    }

    @Override
    public void add(FeedReactionCount persisted, FeedReaction reaction, long delta) {
        UUID feedId = persisted.feedId();
        redisTemplate.execute(
                ADD,
                trackingKeys(feedId),
                reaction.name(),
                Long.toString(delta),
                Long.toString(COUNT_TTL.toSeconds()),
                feedId.toString(),
                Long.toString(persisted.likeCount()),
                Long.toString(persisted.commentCount()));
    }

    private static List<String> trackingKeys(UUID feedId) {
        return List.of(keyOf(feedId), DIRTY_KEY, TOUCHED_KEY);
    }

    @SuppressWarnings("NullAway")
    @Override
    public void saveAllIfAbsent(Collection<FeedReactionCount> counts) {
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            counts.forEach(count -> {
                byte[] key = bytesOf(keyOf(count.feedId()));
                connection.hashCommands().hSetNX(key, bytesOf(FeedReaction.LIKE.name()), bytesOf(count.likeCount()));
                connection
                        .hashCommands()
                        .hSetNX(key, bytesOf(FeedReaction.COMMENT.name()), bytesOf(count.commentCount()));
                connection.keyCommands().expire(key, COUNT_TTL.toSeconds());
            });
            return null;
        });
    }

    @SuppressWarnings("NullAway")
    @Override
    public List<FeedReactionCount> findAllByFeedIdIn(Collection<UUID> feedIds) {
        List<UUID> ids = List.copyOf(feedIds);
        List<Object> values = redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            ids.forEach(feedId -> connection
                    .hashCommands()
                    .hMGet(
                            bytesOf(keyOf(feedId)),
                            bytesOf(FeedReaction.LIKE.name()),
                            bytesOf(FeedReaction.COMMENT.name())));
            return null;
        });
        return IntStream.range(0, ids.size())
                .filter(index -> !((List<?>) values.get(index)).contains(null))
                .mapToObj(index -> toCount(ids.get(index), (List<?>) values.get(index)))
                .toList();
    }

    void deleteAllByFeedIdIn(Collection<UUID> feedIds) {
        redisTemplate.delete(
                feedIds.stream().map(RedisFeedReactionCountStore::keyOf).toList());
    }

    Optional<String> lock() {
        String token = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(LOCK_KEY, token, LOCK_TTL);
        return Boolean.TRUE.equals(locked) ? Optional.of(token) : Optional.empty();
    }

    void unlock(String token) {
        redisTemplate.execute(UNLOCK, List.of(LOCK_KEY), token);
    }

    private static final RedisScript<Long> START_FLUSH = RedisScript.of(
            """
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            if redis.call('EXISTS', KEYS[2]) == 1 then
                redis.call('RENAMENX', KEYS[2], KEYS[3])
            end
            return 1
            """,
            Long.class);

    List<FeedReactionCount> startFlush(String token) {
        requireOwner(Long.valueOf(1)
                .equals(redisTemplate.execute(START_FLUSH, List.of(LOCK_KEY, DIRTY_KEY, FLUSHING_KEY), token)));
        Set<String> feedIds = redisTemplate.opsForSet().members(FLUSHING_KEY);
        meterRegistry.summary("fitset.reaction.flush.batch").record(feedIds == null ? 0 : feedIds.size());
        if (feedIds == null) {
            return List.of();
        }
        return findAllByFeedIdIn(feedIds.stream().map(UUID::fromString).toList());
    }

    private static final RedisScript<Long> FINISH_FLUSH = RedisScript.of(
            """
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            redis.call('DEL', KEYS[2])
            return 1
            """,
            Long.class);

    private static final RedisScript<Long> CLAIM = RedisScript.of(
            """
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            if redis.call('EXISTS', KEYS[3]) == 0 then
                local ids = redis.call('SRANDMEMBER', KEYS[2], tonumber(ARGV[2]))
                for _, id in ipairs(ids) do
                    redis.call('SMOVE', KEYS[2], KEYS[3], id)
                end
            end
            return 1
            """,
            Long.class);

    private static final RedisScript<Long> FINISH_RECONCILE = RedisScript.of(
            """
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            for i = 4, #KEYS do
                if redis.call('SISMEMBER', KEYS[3], ARGV[i-2]) == 0 then
                    redis.call('DEL', KEYS[i])
                end
            end
            redis.call('DEL', KEYS[2])
            return 1
            """,
            Long.class);

    void verifyOwnership(String token) {
        requireOwner(token.equals(redisTemplate.opsForValue().get(LOCK_KEY)));
    }

    private static void requireOwner(boolean owned) {
        if (!owned) {
            throw new IllegalStateException("반응 수 동기화 락 소유권을 잃었습니다");
        }
    }

    void finishFlush(String token) {
        requireOwner(
                Long.valueOf(1).equals(redisTemplate.execute(FINISH_FLUSH, List.of(LOCK_KEY, FLUSHING_KEY), token)));
    }

    List<UUID> claimTouched(String token, int count) {
        requireOwner(Long.valueOf(1)
                .equals(redisTemplate.execute(
                        CLAIM, List.of(LOCK_KEY, TOUCHED_KEY, RECONCILING_KEY), token, Integer.toString(count))));
        Set<String> members = redisTemplate.opsForSet().members(RECONCILING_KEY);
        if (members == null) {
            return List.of();
        }
        return members.stream().map(UUID::fromString).toList();
    }

    void finishReconcile(String token, List<UUID> feedIds) {
        List<String> keys = new ArrayList<>(List.of(LOCK_KEY, RECONCILING_KEY, TOUCHED_KEY));
        List<String> args = new ArrayList<>(List.of(token));
        for (UUID id : feedIds) {
            keys.add(keyOf(id));
            args.add(id.toString());
        }
        requireOwner(Long.valueOf(1).equals(redisTemplate.execute(FINISH_RECONCILE, keys, args.toArray())));
    }

    @Override
    public void touchAll(Collection<UUID> feedIds) {
        if (feedIds.isEmpty()) {
            return;
        }
        redisTemplate
                .opsForSet()
                .add(TOUCHED_KEY, feedIds.stream().map(UUID::toString).toArray(String[]::new));
    }

    @Override
    public Optional<Batch<FeedReactionCount>> beginFlush() {
        return lock().map(token -> openBatch(token, () -> startFlush(token), items -> finishFlush(token)));
    }

    @Override
    public Batch<UUID> beginReconcile() {
        String token = waitForLock();
        return openBatch(token, () -> claimTouched(token, RECONCILE_CHUNK_SIZE), ids -> finishReconcile(token, ids));
    }

    private <T> Batch<T> openBatch(String token, Supplier<List<T>> load, Consumer<List<T>> finish) {
        try {
            return new RedisBatch<>(token, load.get(), finish);
        } catch (RuntimeException e) {
            unlock(token);
            throw e;
        }
    }

    @RequiredArgsConstructor
    private final class RedisBatch<T> implements Batch<T> {
        private final String token;
        private final List<T> items;
        private final Consumer<List<T>> finish;

        @Override
        public List<T> items() {
            return items;
        }

        @Override
        public void verifyOwnership() {
            RedisFeedReactionCountStore.this.verifyOwnership(token);
        }

        @Override
        public void complete() {
            finish.accept(items);
        }

        @Override
        public void close() {
            unlock(token);
        }
    }

    private String waitForLock() {
        for (int attempt = 0; attempt < LOCK_ATTEMPTS; attempt++) {
            String lockToken = lock().orElse(null);
            if (lockToken != null) {
                return lockToken;
            }
            sleep(LOCK_RETRY_INTERVAL);
        }
        throw new IllegalStateException("반응 수 보정 락 획득 실패");
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("반응 수 보정 락 획득 실패");
        }
    }

    private static FeedReactionCount toCount(UUID feedId, List<?> values) {
        return new FeedReactionCount(
                feedId, Long.parseLong(String.valueOf(values.get(0))), Long.parseLong(String.valueOf(values.get(1))));
    }

    private static String keyOf(UUID feedId) {
        return COUNT_KEY_PREFIX + feedId;
    }

    private static byte[] bytesOf(long value) {
        return bytesOf(String.valueOf(value));
    }

    private static byte[] bytesOf(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
