package com.fitset.core.social.cache;

import com.fitset.core.social.domain.FeedCard;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisStringCommands.SetOption;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Repository
public class RedisFeedCardCache {

    private static final String KEY_PREFIX = "feed-card:v1:";
    private static final Duration TTL = Duration.ofDays(1);
    private static final Duration INVALIDATION_WINDOW = Duration.ofSeconds(30);
    private static final byte[] INVALIDATED = new byte[0];

    private final StringRedisTemplate redisTemplate;
    private final JsonMapper jsonMapper;
    private final ObjectReader cardReader;

    public RedisFeedCardCache(StringRedisTemplate redisTemplate, JsonMapper jsonMapper) {
        this.redisTemplate = redisTemplate;
        this.jsonMapper = jsonMapper;
        this.cardReader = jsonMapper.readerFor(FeedCard.class);
    }

    public List<FeedCard> findAllByFeedIdIn(Collection<UUID> feedIds) {
        if (feedIds.isEmpty()) {
            return List.of();
        }

        List<FeedCard> cards = new ArrayList<>(feedIds.size());
        for (byte[] value : valuesOf(feedIds)) {
            if (value == null || value.length == 0) {
                continue;
            }
            FeedCard card = parse(value);
            if (card != null) {
                cards.add(card);
            }
        }
        return List.copyOf(cards);
    }

    public void saveAllIfAbsent(Collection<FeedCard> cards) {
        try {
            setAllIfAbsent(cards);
        } catch (DataAccessException e) {
            log.warn("FeedCard 캐시를 채우지 못했다: {}", e.getMessage());
        }
    }

    @SuppressWarnings("NullAway")
    public void invalidateAll(Collection<UUID> feedIds) {
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            feedIds.forEach(feedId -> connection
                    .stringCommands()
                    .set(
                            bytesOf(keyOf(feedId)),
                            INVALIDATED,
                            Expiration.from(INVALIDATION_WINDOW),
                            SetOption.upsert()));
            return null;
        });
    }

    private List<byte[]> valuesOf(Collection<UUID> ids) {
        byte[][] keys = ids.stream().map(id -> bytesOf(keyOf(id))).toArray(byte[][]::new);
        try {
            List<byte[]> values = redisTemplate.execute((RedisCallback<List<byte[]>>)
                    connection -> connection.stringCommands().mGet(keys));
            return values == null ? List.of() : values;
        } catch (DataAccessException e) {
            log.warn("FeedCard 캐시를 읽지 못해 DB 로 채운다: {}", e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("NullAway")
    private void setAllIfAbsent(Collection<FeedCard> cards) {
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            cards.forEach(card -> connection
                    .stringCommands()
                    .set(
                            bytesOf(keyOf(card.feedId())),
                            jsonMapper.writeValueAsBytes(card),
                            Expiration.from(TTL),
                            SetOption.ifAbsent()));
            return null;
        });
    }

    private @Nullable FeedCard parse(byte[] value) {
        try {
            return cardReader.readValue(value);
        } catch (JacksonException e) {
            log.warn("FeedCard 캐시 값을 읽지 못해 DB 로 채운다: {}", e.getMessage());
            return null;
        }
    }

    private static String keyOf(UUID feedId) {
        return KEY_PREFIX + feedId;
    }

    private static byte[] bytesOf(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
