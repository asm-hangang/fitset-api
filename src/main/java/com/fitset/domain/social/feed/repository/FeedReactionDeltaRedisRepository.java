package com.fitset.domain.social.feed.repository;

import static java.util.Objects.requireNonNull;

import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionCount;
import com.fitset.domain.social.feed.domain.FeedReactionFlushBatch;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class FeedReactionDeltaRedisRepository {

    private static final String PENDING_KEY = "feed-reaction:{delta}:pending";
    private static final String FLUSHING_KEY = "feed-reaction:{delta}:flushing";
    private static final String TOUCHED_KEY = "feed-reaction:{delta}:touched";
    private static final String LOCK_KEY = "feed-reaction:{delta}:lock";
    private static final String BATCH_FIELD = "batch";
    private static final Duration LOCK_TTL = Duration.ofSeconds(60);
    private static final RedisScript<Long> ADD = RedisScript.of("""
            redis.call('HINCRBY', KEYS[1], ARGV[1], ARGV[2])
            redis.call('SADD', KEYS[2], ARGV[3])
            return 0""", Long.class);
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> SUM = RedisScript.of("""
            local sums = {}
            for i, field in ipairs(ARGV) do
              sums[i] = (tonumber(redis.call('HGET', KEYS[1], field)) or 0) + (tonumber(redis.call('HGET', KEYS[2], field)) or 0)
            end
            return sums""", List.class);
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> START_FLUSH = RedisScript.of("""
            if redis.call('EXISTS', KEYS[2]) == 0 and redis.call('EXISTS', KEYS[1]) == 1 then
              redis.call('RENAME', KEYS[1], KEYS[2])
              redis.call('HSET', KEYS[2], ARGV[1], ARGV[2])
            end
            return redis.call('HGETALL', KEYS[2])""", List.class);
    private static final RedisScript<Long> UNLOCK = RedisScript.of("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              return redis.call('DEL', KEYS[1])
            end
            return 0""", Long.class);

    private final StringRedisTemplate redisTemplate;

    public void add(UUID feedId, FeedReaction reaction, long delta) {
        redisTemplate.execute(ADD, List.of(PENDING_KEY, TOUCHED_KEY),
                fieldOf(feedId, reaction), String.valueOf(delta), feedId.toString());
    }

    public List<FeedReactionCount> findAllByFeedIdIn(Collection<UUID> feedIds) {
        List<UUID> ids = List.copyOf(feedIds);
        List<String> fields = new ArrayList<>();
        ids.forEach(feedId -> {
            fields.add(fieldOf(feedId, FeedReaction.LIKE));
            fields.add(fieldOf(feedId, FeedReaction.COMMENT));
        });
        List<?> sums = requireNonNull(redisTemplate.execute(SUM, List.of(PENDING_KEY, FLUSHING_KEY), fields.toArray()));
        List<FeedReactionCount> deltas = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            deltas.add(new FeedReactionCount(ids.get(i), longOf(sums.get(2 * i)), longOf(sums.get(2 * i + 1))));
        }
        return deltas;
    }

    public Optional<String> lock() {
        String token = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(LOCK_KEY, token, LOCK_TTL);
        return Boolean.TRUE.equals(locked) ? Optional.of(token) : Optional.empty();
    }

    public void unlock(String token) {
        redisTemplate.execute(UNLOCK, List.of(LOCK_KEY), token);
    }

    public Optional<FeedReactionFlushBatch> startFlush(UUID newBatchId) {
        List<?> entries = requireNonNull(redisTemplate.execute(START_FLUSH, List.of(PENDING_KEY, FLUSHING_KEY),
                BATCH_FIELD, newBatchId.toString()));
        if (entries.isEmpty()) {
            return Optional.empty();
        }
        UUID batchId = newBatchId;
        Map<UUID, FeedReactionCount> deltaByFeedId = new HashMap<>();
        for (int i = 0; i < entries.size(); i += 2) {
            String field = String.valueOf(entries.get(i));
            String value = String.valueOf(entries.get(i + 1));
            if (field.equals(BATCH_FIELD)) {
                batchId = UUID.fromString(value);
                continue;
            }
            parseDelta(field, value).ifPresent(delta -> deltaByFeedId.merge(delta.feedId(), delta, FeedReactionCount::plus));
        }
        return Optional.of(new FeedReactionFlushBatch(batchId, List.copyOf(deltaByFeedId.values())));
    }

    public void finishFlush() {
        redisTemplate.delete(FLUSHING_KEY);
    }

    public List<UUID> popTouched(int count) {
        List<String> members = redisTemplate.opsForSet().pop(TOUCHED_KEY, count);
        if (members == null) {
            return List.of();
        }

        return members.stream().map(UUID::fromString).toList();
    }

    public void touchAll(Collection<UUID> feedIds) {
        if (feedIds.isEmpty()) {
            return;
        }
        redisTemplate.opsForSet().add(TOUCHED_KEY, feedIds.stream().map(UUID::toString).toArray(String[]::new));
    }

    private static Optional<FeedReactionCount> parseDelta(String field, String value) {
        try {
            String[] parts = field.split(":");
            UUID feedId = UUID.fromString(parts[0]);
            long delta = Long.parseLong(value);
            return Optional.of(FeedReaction.valueOf(parts[1]) == FeedReaction.LIKE
                    ? new FeedReactionCount(feedId, delta, 0)
                    : new FeedReactionCount(feedId, 0, delta));
        } catch (RuntimeException e) {
            log.warn("반영할 수 없는 반응 증감을 건너뛴다: {}={}", field, value);
            return Optional.empty();
        }
    }

    private static String fieldOf(UUID feedId, FeedReaction reaction) {
        return feedId + ":" + reaction.name();
    }

    private static long longOf(Object value) {
        return ((Number) value).longValue();
    }
}
