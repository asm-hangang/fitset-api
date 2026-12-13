package com.fitset.core.user.store;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.NicknameOccupancy;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RedisNicknameReservationStore {

    private static final String NICKNAME_KEY_PREFIX = "nickname-reservation:nickname:";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;

    public NicknameOccupancy findReservation(Nickname nickname) {
        String holderId = redisTemplate.opsForValue().get(nicknameKeyOf(nickname));
        return new NicknameOccupancy(holderId == null ? null : UUID.fromString(holderId));
    }

    public boolean tryReserve(Nickname nickname, UUID userId) {
        String key = nicknameKeyOf(nickname);
        if (Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, userId.toString(), TTL))) {
            return true;
        }
        return updateIfOwned(key, userId, ownedKey -> redisTemplate.expire(ownedKey, TTL));
    }

    public void release(Nickname nickname, UUID userId) {
        updateIfOwned(nicknameKeyOf(nickname), userId, redisTemplate::delete);
    }

    private boolean updateIfOwned(String key, UUID userId, Consumer<String> update) {
        return redisTemplate.execute(new SessionCallback<Boolean>() {
            @Override
            public <K, V> Boolean execute(RedisOperations<K, V> operations) {
                String owner = userId.toString();
                redisTemplate.watch(key);
                if (!owner.equals(redisTemplate.opsForValue().get(key))) {
                    operations.unwatch();
                    return false;
                }

                operations.multi();
                try {
                    update.accept(key);
                } catch (RuntimeException exception) {
                    operations.discard();
                    throw exception;
                }
                return !operations.exec().isEmpty()
                        || owner.equals(redisTemplate.opsForValue().get(key));
            }
        });
    }

    private static String nicknameKeyOf(Nickname nickname) {
        return NICKNAME_KEY_PREFIX + nickname.getValue().toLowerCase(Locale.ROOT);
    }
}
