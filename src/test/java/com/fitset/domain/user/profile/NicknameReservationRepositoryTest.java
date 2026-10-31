package com.fitset.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.config.RedisTestContainerConfig;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({RedisTestContainerConfig.class, NicknameReservationRepository.class})
@DisplayName("닉네임 선점 리포지토리")
class NicknameReservationRepositoryTest {

    @Autowired
    NicknameReservationRepository nicknameReservationRepository;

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

            nicknameReservationRepository.reserve(nickname, me);

            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(nickname, other)).isTrue();
            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(nickname, me)).isFalse();
        }

        @Test
        @DisplayName("선점은 10분 뒤 만료된다")
        void expiresInTenMinutes() {
            nicknameReservationRepository.reserve(new Nickname("선점만료2"), me);

            assertThat(redisTemplate.getExpire("nickname-reservation:nickname:선점만료2", TimeUnit.SECONDS))
                    .isBetween(590L, 600L);
        }

        @Test
        @DisplayName("대소문자만 다른 닉네임은 같은 선점으로 본다")
        void ignoresCase() {
            nicknameReservationRepository.reserve(new Nickname("Lifter03"), me);

            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(new Nickname("lifter03"), other)).isTrue();
        }

        @Test
        @DisplayName("같은 사람이 다른 닉네임을 선점하면 이전 선점은 풀린다")
        void releasesPreviousReservationOfSameUser() {
            Nickname first = new Nickname("첫선점4");
            Nickname second = new Nickname("둘째선점4");
            nicknameReservationRepository.reserve(first, me);

            nicknameReservationRepository.reserve(second, me);

            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(first, other)).isFalse();
            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(second, other)).isTrue();
        }

        @Test
        @DisplayName("같은 닉네임을 다시 선점하면 그대로 유지된다")
        void keepsReservationWhenReservedAgain() {
            Nickname nickname = new Nickname("재선점5");
            nicknameReservationRepository.reserve(nickname, me);

            nicknameReservationRepository.reserve(nickname, me);

            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(nickname, other)).isTrue();
        }
    }

    @Nested
    @DisplayName("해제할 때")
    class Release {

        @Test
        @DisplayName("해제한 닉네임은 누구에게도 쓰이는 중이 아니다")
        void noLongerReservedAfterRelease() {
            Nickname nickname = new Nickname("해제확인6");
            nicknameReservationRepository.reserve(nickname, me);

            nicknameReservationRepository.release(nickname);

            assertThat(nicknameReservationRepository.existsByNicknameAndUserIdNot(nickname, other)).isFalse();
        }
    }

    @Nested
    @DisplayName("다른 사람이 선점했는지 확인할 때")
    class VerifyNotReservedByOther {

        @Test
        @DisplayName("다른 사람이 선점했으면 NICKNAME_DUPLICATED 예외가 발생한다")
        void duplicatedWhenReservedByOther() {
            Nickname nickname = new Nickname("남의선점7");
            nicknameReservationRepository.reserve(nickname, other);

            assertThatThrownBy(() -> nicknameReservationRepository.verifyNotReservedByOther(nickname, me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
        }

        @Test
        @DisplayName("본인이 선점했거나 아무도 선점하지 않았으면 예외 없이 지나간다")
        void passesWhenMineOrFree() {
            Nickname mine = new Nickname("내선점8");
            nicknameReservationRepository.reserve(mine, me);

            assertThatCode(() -> nicknameReservationRepository.verifyNotReservedByOther(mine, me)).doesNotThrowAnyException();
            assertThatCode(() -> nicknameReservationRepository.verifyNotReservedByOther(new Nickname("빈닉네임8"), me))
                    .doesNotThrowAnyException();
        }
    }
}
