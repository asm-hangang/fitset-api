package com.fitset.core.user.repository;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.NicknameOccupancy;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NicknameReservationRedisRepository {

    private static final String NICKNAME_KEY_PREFIX = "nickname-reservation:nickname:";
    private static final String USER_KEY_PREFIX = "nickname-reservation:user:";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;

    public NicknameOccupancy findReservation(Nickname nickname) {
        String holderId = redisTemplate.opsForValue().get(nicknameKeyOf(nickname));
        return new NicknameOccupancy(holderId == null ? null : UUID.fromString(holderId));
    }

    private static final DefaultRedisScript<Long> RESERVE = new DefaultRedisScript<>(
            """
            local owner = redis.call('get', KEYS[1])
            if owner and owner ~= ARGV[1] then return 0 end
            local old = redis.call('get', KEYS[2])
            if old and old ~= KEYS[1] and redis.call('get', old) == ARGV[1] then
                redis.call('del', old)
            end
            redis.call('set', KEYS[1], ARGV[1], 'EX', ARGV[2])
            redis.call('set', KEYS[2], KEYS[1], 'EX', ARGV[2])
            return 1
            """,
            Long.class);
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>(
            """
            if redis.call('get', KEYS[1]) == ARGV[1] then redis.call('del', KEYS[1]) end
            if redis.call('get', KEYS[2]) == KEYS[1] then redis.call('del', KEYS[2]) end
            return 1
            """,
            Long.class);

    public boolean tryReserve(Nickname nickname, UUID userId) {
        return Long.valueOf(1)
                .equals(redisTemplate.execute(
                        RESERVE,
                        List.of(nicknameKeyOf(nickname), userKeyOf(userId)),
                        userId.toString(),
                        Long.toString(TTL.toSeconds())));
    }

    public void release(Nickname nickname, UUID userId) {
        redisTemplate.execute(RELEASE, List.of(nicknameKeyOf(nickname), userKeyOf(userId)), userId.toString());
    }

    private static String nicknameKeyOf(Nickname nickname) {
        return NICKNAME_KEY_PREFIX + nickname.getValue().toLowerCase(Locale.ROOT);
    }

    private static String userKeyOf(UUID userId) {
        return USER_KEY_PREFIX + userId;
    }
}
