package com.fitset.core.ranking.repository;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.global.common.PageQuery;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class RankingBoardRedisRepository {

    private static final Duration TTL_AFTER_WINDOW = Duration.ofDays(1);

    private final StringRedisTemplate redisTemplate;

    public Optional<Slice<RankingEntry>> findPage(
            RankingBoard board,
            RankingWindow window,
            RankingAudience audience,
            PageQuery pageQuery
    ) {
        try {
            return readIfExists(board.keyOf(window), key -> toPage(entriesOf(key, audience, pageQuery), pageQuery));
        } catch (DataAccessException e) {
            log.warn("랭킹 보드를 읽지 못해 DB 로 집계한다: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public Optional<RankingStanding> findStanding(
            RankingBoard board,
            RankingWindow window,
            RankingAudience audience,
            UUID userId
    ) {
        try {
            return readIfExists(board.keyOf(window), key -> standingOf(key, audience, userId));
        } catch (DataAccessException e) {
            log.warn("랭킹 보드를 읽지 못해 DB 로 집계한다: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void save(RankingBoard board, RankingWindow window, UUID userId, @Nullable Long score) {
        String key = board.keyOf(window);
        if (score == null) {
            redisTemplate.opsForZSet().remove(key, userId.toString());
            return;
        }
        redisTemplate.opsForZSet().add(key, userId.toString(), -score);
        redisTemplate.expireAt(key, window.endExclusive().plus(TTL_AFTER_WINDOW));
    }

    public void replaceAll(RankingBoard board, RankingWindow window, List<RankingEntry> entries) {
        String key = board.keyOf(window);
        if (entries.isEmpty()) {
            redisTemplate.delete(key);
            return;
        }
        String nextKey = key + ":next:" + UUID.randomUUID();
        redisTemplate.opsForZSet().add(nextKey, tuplesOf(entries));
        redisTemplate.expireAt(nextKey, window.endExclusive().plus(TTL_AFTER_WINDOW));
        redisTemplate.rename(nextKey, key);
    }

    private <T> Optional<T> readIfExists(String key, Function<String, T> reader) {
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            return Optional.empty();
        }
        return Optional.of(reader.apply(key));
    }

    private List<RankingEntry> entriesOf(String key, RankingAudience audience, PageQuery pageQuery) {
        if (!audience.restricted()) {
            return rangeOf(key, pageQuery.offset(), pageQuery.limit() + 1);
        }
        return rankedEntriesOf(key, audience.userIds()).stream()
                .skip(pageQuery.offset())
                .limit(pageQuery.limit() + 1L)
                .toList();
    }

    private RankingStanding standingOf(String key, RankingAudience audience, UUID userId) {
        if (audience.restricted()) {
            return RankingStanding.of(rankedEntriesOf(key, audience.userIds()), userId);
        }
        Double score = redisTemplate.opsForZSet().score(key, userId.toString());
        Long rank = redisTemplate.opsForZSet().rank(key, userId.toString());
        int participantCount = Math.toIntExact(Objects.requireNonNullElse(redisTemplate.opsForZSet().zCard(key), 0L));
        if (score == null || rank == null) {
            return RankingStanding.unranked(participantCount);
        }
        return RankingStanding.ranked(scoreOf(score), Math.toIntExact(rank) + 1, participantCount);
    }

    private List<RankingEntry> rangeOf(String key, long offset, int count) {
        Set<TypedTuple<String>> tuples = redisTemplate.opsForZSet().rangeWithScores(key, offset, offset + count - 1);
        if (tuples == null) {
            return List.of();
        }
        return tuples.stream().map(RankingBoardRedisRepository::toEntry).toList();
    }

    private List<RankingEntry> rankedEntriesOf(String key, Collection<UUID> userIds) {
        List<UUID> orderedUserIds = List.copyOf(userIds);
        List<Double> scores = redisTemplate.opsForZSet().score(key, orderedUserIds.stream().map(UUID::toString).toArray());
        if (scores == null) {
            return List.of();
        }
        return IntStream.range(0, orderedUserIds.size())
                .filter(index -> scores.get(index) != null)
                .mapToObj(index -> new RankingEntry(orderedUserIds.get(index), scoreOf(scores.get(index))))
                .sorted(RankingEntry.RANK_ORDER)
                .toList();
    }

    private static Slice<RankingEntry> toPage(List<RankingEntry> entries, PageQuery pageQuery) {
        return new SliceImpl<>(
                entries.stream().limit(pageQuery.limit()).toList(),
                pageQuery.toPageRequest(),
                entries.size() > pageQuery.limit());
    }

    private static Set<TypedTuple<String>> tuplesOf(List<RankingEntry> entries) {
        return entries.stream()
                .map(entry -> TypedTuple.of(entry.userId().toString(), (double) -entry.score()))
                .collect(Collectors.toSet());
    }

    private static RankingEntry toEntry(TypedTuple<String> tuple) {
        return new RankingEntry(
                UUID.fromString(Objects.requireNonNull(tuple.getValue())),
                scoreOf(Objects.requireNonNull(tuple.getScore())));
    }

    private static long scoreOf(double redisScore) {
        return (long) -redisScore;
    }
}
