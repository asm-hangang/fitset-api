package com.fitset.domain.social.feed.repository;

import com.fitset.domain.social.feed.domain.TimelineEntry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FeedTimelineRedisRepository {

    public static final int CAPACITY = 100;

    private static final Duration TTL = Duration.ofDays(7);
    private static final Duration REBUILD_WINDOW = Duration.ofSeconds(10);
    private static final int FAN_OUT_CHUNK_SIZE = 1000;
    private static final RedisScript<Long> PUSH = RedisScript.of("""
            local rebuilding = redis.call('PTTL', KEYS[2])
            if redis.call('EXISTS', KEYS[1]) == 0 and rebuilding <= 0 then
              return 0
            end
            redis.call('ZADD', KEYS[1], ARGV[1], ARGV[2])
            redis.call('ZREMRANGEBYRANK', KEYS[1], 0, -(tonumber(ARGV[3]) + 1))
            if redis.call('PTTL', KEYS[1]) < 0 then
              redis.call('PEXPIRE', KEYS[1], math.max(rebuilding, 1))
            end
            return 1""", Long.class);
    private static final RedisScript<Long> FINISH_REBUILD = RedisScript.of("""
            if redis.call('GET', KEYS[2]) ~= ARGV[1] then
              return 0
            end
            if #ARGV > 3 then
              redis.call('ZADD', KEYS[1], unpack(ARGV, 4))
              redis.call('ZREMRANGEBYRANK', KEYS[1], 0, -(tonumber(ARGV[3]) + 1))
            end
            if redis.call('EXISTS', KEYS[1]) == 1 then
              redis.call('EXPIRE', KEYS[1], ARGV[2])
            end
            redis.call('DEL', KEYS[2])
            return 1""", Long.class);

    private final StringRedisTemplate redisTemplate;

    public boolean isReady(UUID userId) {
        return redisTemplate.getExpire(keyOf(userId), TimeUnit.MILLISECONDS) > REBUILD_WINDOW.toMillis();
    }

    public String startRebuild(UUID userId) {
        String token = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(rebuildingKeyOf(userId), token, REBUILD_WINDOW);
        return token;
    }

    public boolean finishRebuild(UUID userId, String token, List<TimelineEntry> entries) {
        List<String> args = new ArrayList<>(List.of(token, String.valueOf(TTL.toSeconds()), String.valueOf(CAPACITY)));
        entries.forEach(entry -> {
            args.add(String.valueOf(scoreOf(entry.createdAt())));
            args.add(entry.feedId().toString());
        });
        Long finished = redisTemplate.execute(FINISH_REBUILD, List.of(keyOf(userId), rebuildingKeyOf(userId)), args.toArray());
        return Long.valueOf(1).equals(finished);
    }

    public List<UUID> findFeedIds(UUID userId, long offset, int count) {
        Set<String> members = redisTemplate.opsForZSet().reverseRange(keyOf(userId), offset, offset + count - 1);
        if (members == null) {
            return List.of();
        }

        return members.stream().map(UUID::fromString).toList();
    }

    public void pushToAll(Collection<UUID> userIds, TimelineEntry entry) {
        redisTemplate.execute((RedisCallback<@Nullable Object>) connection ->
                connection.scriptingCommands().scriptLoad(bytesOf(PUSH.getScriptAsString())));
        byte[] score = bytesOf(String.valueOf(scoreOf(entry.createdAt())));
        byte[] member = bytesOf(entry.feedId().toString());
        chunksOf(List.copyOf(userIds)).forEach(chunk -> pushToChunk(chunk, score, member));
    }

    public void deleteByUserId(UUID userId) {
        redisTemplate.delete(List.of(keyOf(userId), rebuildingKeyOf(userId)));
    }

    @SuppressWarnings("NullAway")
    private void pushToChunk(List<UUID> userIds, byte[] score, byte[] member) {
        byte[] sha = bytesOf(PUSH.getSha1());
        byte[] capacity = bytesOf(String.valueOf(CAPACITY));
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            userIds.forEach(userId -> connection.scriptingCommands().evalSha(sha, ReturnType.INTEGER, 2,
                    bytesOf(keyOf(userId)), bytesOf(rebuildingKeyOf(userId)), score, member, capacity));
            return null;
        });
    }

    private static List<List<UUID>> chunksOf(List<UUID> userIds) {
        return Stream.iterate(0, from -> from < userIds.size(), from -> from + FAN_OUT_CHUNK_SIZE)
                .map(from -> userIds.subList(from, Math.min(from + FAN_OUT_CHUNK_SIZE, userIds.size())))
                .toList();
    }

    private static String keyOf(UUID userId) {
        return "timeline:{" + userId + "}";
    }

    private static String rebuildingKeyOf(UUID userId) {
        return "timeline:{" + userId + "}:rebuilding";
    }

    private static long scoreOf(Instant createdAt) {
        return ChronoUnit.MICROS.between(Instant.EPOCH, createdAt);
    }

    private static byte[] bytesOf(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
