package com.fitset.core.social.repository;

import com.fitset.core.social.domain.FeedAuthor;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisStringCommands.SetOption;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Repository
@RequiredArgsConstructor
public class FeedAuthorRedisRepository {

    private static final String KEY_PREFIX = "feed-author:v1:";
    private static final Duration TTL = Duration.ofDays(1);
    private static final Duration INVALIDATION_WINDOW = Duration.ofSeconds(30);

    private final StringRedisTemplate redisTemplate;
    private final JsonMapper jsonMapper;

    public List<FeedAuthor> findAllByUserIdIn(Collection<UUID> userIds) {
        return valuesOf(userIds).stream()
                .filter(value -> value != null && !value.isEmpty())
                .flatMap(this::parse)
                .toList();
    }

    public void saveAllIfAbsent(Collection<FeedAuthor> authors) {
        try {
            setAllIfAbsent(authors);
        } catch (DataAccessException e) {
            log.warn("FeedAuthor 캐시를 채우지 못했다: {}", e.getMessage());
        }
    }

    public void invalidate(UUID userId) {
        redisTemplate.opsForValue().set(keyOf(userId), "", INVALIDATION_WINDOW);
    }

    private List<String> valuesOf(Collection<UUID> ids) {
        try {
            List<String> values = redisTemplate
                    .opsForValue()
                    .multiGet(ids.stream().map(FeedAuthorRedisRepository::keyOf).toList());
            return values == null ? List.of() : values;
        } catch (DataAccessException e) {
            log.warn("FeedAuthor 캐시를 읽지 못해 DB 로 채운다: {}", e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("NullAway")
    private void setAllIfAbsent(Collection<FeedAuthor> authors) {
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            authors.forEach(author -> connection
                    .stringCommands()
                    .set(
                            bytesOf(keyOf(author.userId())),
                            jsonMapper.writeValueAsBytes(author),
                            Expiration.from(TTL),
                            SetOption.ifAbsent()));
            return null;
        });
    }

    private Stream<FeedAuthor> parse(String value) {
        try {
            return Stream.of(jsonMapper.readValue(value, FeedAuthor.class));
        } catch (JacksonException e) {
            log.warn("FeedAuthor 캐시 값을 읽지 못해 DB 로 채운다: {}", e.getMessage());
            return Stream.empty();
        }
    }

    private static String keyOf(UUID userId) {
        return KEY_PREFIX + userId;
    }

    private static byte[] bytesOf(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
