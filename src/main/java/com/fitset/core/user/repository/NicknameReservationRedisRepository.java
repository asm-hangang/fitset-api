package com.fitset.core.user.repository;

import com.fitset.core.user.domain.Nickname;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NicknameReservationRedisRepository {

    private static final String NICKNAME_KEY_PREFIX = "nickname-reservation:nickname:";
    private static final String USER_KEY_PREFIX = "nickname-reservation:user:";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;

    public boolean existsByNicknameAndUserIdNot(Nickname nickname, UUID userId) {
        String holderId = redisTemplate.opsForValue().get(nicknameKeyOf(nickname));
        return holderId != null && !holderId.equals(userId.toString());
    }

    public void verifyNotReservedByOther(Nickname nickname, UUID userId) {
        if (existsByNicknameAndUserIdNot(nickname, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED);
        }
    }

    public void reserve(Nickname nickname, UUID userId) {
        releasePrevious(userId, nicknameKeyOf(nickname));
        redisTemplate.opsForValue().set(nicknameKeyOf(nickname), userId.toString(), TTL);
        redisTemplate.opsForValue().set(userKeyOf(userId), nicknameKeyOf(nickname), TTL);
    }

    public void release(Nickname nickname) {
        redisTemplate.delete(nicknameKeyOf(nickname));
    }

    private void releasePrevious(UUID userId, String nicknameKey) {
        String previousKey = redisTemplate.opsForValue().get(userKeyOf(userId));
        if (previousKey != null && !previousKey.equals(nicknameKey)) {
            redisTemplate.delete(previousKey);
        }
    }

    private static String nicknameKeyOf(Nickname nickname) {
        return NICKNAME_KEY_PREFIX + nickname.getValue().toLowerCase(Locale.ROOT);
    }

    private static String userKeyOf(UUID userId) {
        return USER_KEY_PREFIX + userId;
    }
}
