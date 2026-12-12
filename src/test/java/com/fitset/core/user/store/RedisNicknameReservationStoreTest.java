package com.fitset.core.user.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.user.domain.Nickname;
import com.fitset.global.config.RedisTestContainerConfig;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({RedisTestContainerConfig.class, RedisNicknameReservationStore.class})
@DisplayName("닉네임 선점 저장소")
@Tag("integration")
class RedisNicknameReservationStoreTest {

    @Autowired
    RedisNicknameReservationStore redisNicknameReservationStore;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Nested
    @DisplayName("선점할 때")
    class Reserve {

        @Test
        @DisplayName("선점한 닉네임은 다른 사람에게는 쓰이는 중이고 본인에게는 아니다")
        void reservedForOthersButNotForSelf() {
            Nickname nickname = new Nickname("선점확인1");

            redisNicknameReservationStore.reserve(nickname, me);

            assertThat(redisNicknameReservationStore.findReservation(nickname).isAvailableTo(other))
                    .isFalse();
            assertThat(redisNicknameReservationStore.findReservation(nickname).isAvailableTo(me))
                    .isTrue();
        }

        @Test
        @DisplayName("선점은 10분 뒤 만료된다")
        void expiresInTenMinutes() {
            redisNicknameReservationStore.reserve(new Nickname("선점만료2"), me);

            assertThat(redisTemplate.getExpire("nickname-reservation:nickname:선점만료2", TimeUnit.SECONDS))
                    .isBetween(590L, 600L);
        }

        @Test
        @DisplayName("대소문자만 다른 닉네임은 같은 선점으로 본다")
        void ignoresCase() {
            redisNicknameReservationStore.reserve(new Nickname("Lifter03"), me);

            assertThat(redisNicknameReservationStore
                            .findReservation(new Nickname("lifter03"))
                            .isAvailableTo(other))
                    .isFalse();
        }

        @Test
        @DisplayName("같은 사람이 다른 닉네임을 선점하면 이전 선점은 풀린다")
        void releasesPreviousReservationOfSameUser() {
            Nickname first = new Nickname("첫선점4");
            Nickname second = new Nickname("둘째선점4");
            redisNicknameReservationStore.reserve(first, me);

            redisNicknameReservationStore.reserve(second, me);

            assertThat(redisNicknameReservationStore.findReservation(first).isAvailableTo(other))
                    .isTrue();
            assertThat(redisNicknameReservationStore.findReservation(second).isAvailableTo(other))
                    .isFalse();
        }

        @Test
        @DisplayName("같은 닉네임을 다시 선점하면 그대로 유지된다")
        void keepsReservationWhenReservedAgain() {
            Nickname nickname = new Nickname("재선점5");
            redisNicknameReservationStore.reserve(nickname, me);

            redisNicknameReservationStore.reserve(nickname, me);

            assertThat(redisNicknameReservationStore.findReservation(nickname).isAvailableTo(other))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("해제할 때")
    class Release {

        @Test
        @DisplayName("해제한 닉네임은 누구에게도 쓰이는 중이 아니다")
        void noLongerReservedAfterRelease() {
            Nickname nickname = new Nickname("해제확인6");
            redisNicknameReservationStore.reserve(nickname, me);

            redisNicknameReservationStore.release(nickname);

            assertThat(redisNicknameReservationStore.findReservation(nickname).isAvailableTo(other))
                    .isTrue();
        }
    }

    @Nested
    @DisplayName("다른 사람이 선점했는지 확인할 때")
    class VerifyNotReservedByOther {

        @Test
        @DisplayName("다른 사람이 선점했으면 사용할 수 없다")
        void duplicatedWhenReservedByOther() {
            Nickname nickname = new Nickname("남의선점7");
            redisNicknameReservationStore.reserve(nickname, other);

            assertThat(redisNicknameReservationStore.findReservation(nickname).isAvailableTo(me))
                    .isFalse();
        }

        @Test
        @DisplayName("본인이 선점했거나 아무도 선점하지 않았으면 사용할 수 있다")
        void passesWhenMineOrFree() {
            Nickname mine = new Nickname("내선점8");
            redisNicknameReservationStore.reserve(mine, me);

            assertThat(redisNicknameReservationStore.findReservation(mine).isAvailableTo(me))
                    .isTrue();
            assertThat(redisNicknameReservationStore
                            .findReservation(new Nickname("빈닉네임8"))
                            .isAvailableTo(me))
                    .isTrue();
        }
    }
}
