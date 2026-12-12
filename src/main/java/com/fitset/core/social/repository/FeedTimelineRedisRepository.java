package com.fitset.core.social.repository;

import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.global.common.PageQuery;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.redis.connection.ExpirationOptions;
import org.springframework.data.redis.connection.zset.Tuple;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@lombok.extern.slf4j.Slf4j
@Repository
@RequiredArgsConstructor
public class FeedTimelineRedisRepository {

    public static final int CAPACITY = 100;

    private static final Duration TTL = Duration.ofDays(7);
    private static final Duration PARTIAL_TTL = Duration.ofSeconds(10);
    private static final int FAN_OUT_CHUNK_SIZE = 1000;

    private final StringRedisTemplate redisTemplate;

    public Optional<Slice<UUID>> findPage(UUID userId, PageQuery page, IntFunction<List<TimelineEntry>> loadEntries) {
        if (page.offset() + page.limit() >= CAPACITY) return Optional.empty();
        boolean ready;
        try {
            ready = isReady(userId);
        } catch (DataAccessException e) {
            log.warn("홈 타임라인 준비 상태 조회 실패", e);
            return Optional.empty();
        }
        List<TimelineEntry> entries = ready ? List.of() : loadEntries.apply(CAPACITY);
        try {
            if (!ready) rebuild(userId, entries);
            List<UUID> ids = findFeedIds(userId, page.offset(), page.limit() + 1);
            return Optional.of(new SliceImpl<>(
                    ids.stream().limit(page.limit()).toList(), page.toPageRequest(), ids.size() > page.limit()));
        } catch (DataAccessException e) {
            log.warn("홈 타임라인 캐시 갱신 또는 조회 실패", e);
            return Optional.empty();
        }
    }

    public boolean isReady(UUID userId) {
        return redisTemplate.getExpire(keyOf(userId), TimeUnit.MILLISECONDS) > PARTIAL_TTL.toMillis();
    }

    @SuppressWarnings("NullAway")
    public void rebuild(UUID userId, List<TimelineEntry> entries) {
        byte[] key = bytesOf(keyOf(userId));
        Set<Tuple> tuples = entries.stream()
                .map(entry -> Tuple.of(bytesOf(entry.feedId().toString()), (double) scoreOf(entry.createdAt())))
                .collect(Collectors.toSet());
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            if (!tuples.isEmpty()) {
                connection.zSetCommands().zAdd(key, tuples);
                connection.zSetCommands().zRemRange(key, 0, -(CAPACITY + 1));
            }
            connection.keyCommands().expire(key, TTL.toSeconds());
            return null;
        });
    }

    public List<UUID> findFeedIds(UUID userId, long offset, int count) {
        Set<String> members = redisTemplate.opsForZSet().reverseRange(keyOf(userId), offset, offset + count - 1);
        if (members == null) {
            return List.of();
        }

        return members.stream().map(UUID::fromString).toList();
    }

    public void pushToAll(Collection<UUID> userIds, TimelineEntry entry) {
        double score = scoreOf(entry.createdAt());
        byte[] member = bytesOf(entry.feedId().toString());
        chunksOf(List.copyOf(userIds)).forEach(chunk -> pushToChunk(chunk, score, member));
    }

    public void deleteByUserId(UUID userId) {
        redisTemplate.delete(keyOf(userId));
    }

    @SuppressWarnings("NullAway")
    private void pushToChunk(List<UUID> userIds, double score, byte[] member) {
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            userIds.forEach(userId -> {
                byte[] key = bytesOf(keyOf(userId));
                connection.zSetCommands().zAdd(key, score, member);
                connection.zSetCommands().zRemRange(key, 0, -(CAPACITY + 1));
                connection.keyCommands().expire(key, PARTIAL_TTL.toSeconds(), ExpirationOptions.Condition.NX);
            });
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

    private static long scoreOf(Instant createdAt) {
        return ChronoUnit.MICROS.between(Instant.EPOCH, createdAt);
    }

    private static byte[] bytesOf(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
