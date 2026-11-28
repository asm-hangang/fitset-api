package com.fitset.admin.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("관리자 계정")
class AdminAccountTest {

    @Nested
    @DisplayName("로그인할 때")
    class Login {

        private final Instant now = Instant.parse("2026-11-12T03:00:00Z");

        private void login(AdminAccount admin, String password, Instant at) {
            admin.login(password, AdminAccountFixture.PASSWORD_ENCODER, at);
        }

        private void failFiveTimes(AdminAccount admin) {
            for (int i = 0; i < 5; i++) {
                assertThatThrownBy(() -> login(admin, "wrong-password", now))
                        .isInstanceOf(FitsetErrorResponseException.class);
            }
        }

        @Test
        @DisplayName("비밀번호가 맞으면 마지막 로그인 시각을 남긴다")
        void recordsLastLoginAtWhenMatches() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();

            // when
            login(admin, AdminAccountFixture.PASSWORD, now);

            // then
            assertThat(admin.getLastLoginAt()).isEqualTo(now);
        }

        @Test
        @DisplayName("비밀번호가 틀리면 ADMIN_LOGIN_FAILED 예외가 발생하고 실패 횟수가 는다")
        void loginFailedAndCountsWhenMismatch() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();

            // when & then
            assertThatThrownBy(() -> login(admin, "wrong-password", now))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
            assertThat(admin.getFailedLoginCount()).isEqualTo(1);
            assertThat(admin.getLastLoginAt()).isNull();
        }

        @Test
        @DisplayName("성공하면 실패 횟수를 0 으로 되돌린다")
        void resetsFailedCountWhenSucceeds() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();
            assertThatThrownBy(() -> login(admin, "wrong-password", now))
                    .isInstanceOf(FitsetErrorResponseException.class);

            // when
            login(admin, AdminAccountFixture.PASSWORD, now);

            // then
            assertThat(admin.getFailedLoginCount()).isZero();
        }

        @Test
        @DisplayName("5번 연속 틀리면 30분 동안 맞는 비밀번호여도 ADMIN_LOGIN_LOCKED 예외가 발생한다")
        void lockedForThirtyMinutesAfterFiveFailures() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();
            failFiveTimes(admin);

            // when & then
            assertThat(admin.getLockedUntil()).isEqualTo(now.plus(Duration.ofMinutes(30)));
            assertThatThrownBy(() -> login(admin, AdminAccountFixture.PASSWORD, now.plus(Duration.ofMinutes(29))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_LOCKED);
            assertThat(admin.getLastLoginAt()).isNull();
        }

        @Test
        @DisplayName("잠금 시간이 지나면 맞는 비밀번호로 로그인되고 잠금이 풀린다")
        void unlocksAfterLockDuration() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();
            failFiveTimes(admin);
            Instant afterLock = now.plus(Duration.ofMinutes(30));

            // when
            login(admin, AdminAccountFixture.PASSWORD, afterLock);

            // then
            assertThat(admin.getLockedUntil()).isNull();
            assertThat(admin.getFailedLoginCount()).isZero();
            assertThat(admin.getLastLoginAt()).isEqualTo(afterLock);
        }

        @Test
        @DisplayName("잠금 시간이 지난 뒤 다시 틀리면 실패 횟수를 1 부터 센다")
        void restartsCountWhenFailsAfterLockDuration() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();
            failFiveTimes(admin);

            // when
            assertThatThrownBy(() -> login(admin, "wrong-password", now.plus(Duration.ofMinutes(30))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);

            // then
            assertThat(admin.getFailedLoginCount()).isEqualTo(1);
            assertThat(admin.getLockedUntil()).isNull();
        }
    }
}
