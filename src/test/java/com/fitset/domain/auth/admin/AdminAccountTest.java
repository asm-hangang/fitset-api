package com.fitset.domain.auth.admin;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("관리자 계정")
class AdminAccountTest {

    @Nested
    @DisplayName("비밀번호를 확인할 때")
    class VerifyPassword {

        @Test
        @DisplayName("비밀번호가 맞으면 통과한다")
        void passesWhenMatches() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();

            // when & then
            assertThatCode(() -> admin.verifyPassword(
                    AdminAccountFixture.PASSWORD, AdminAccountFixture.PASSWORD_ENCODER))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("비밀번호가 틀리면 ADMIN_LOGIN_FAILED 예외가 발생한다")
        void loginFailedWhenMismatch() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();

            // when & then
            assertThatThrownBy(() -> admin.verifyPassword("wrong-password", AdminAccountFixture.PASSWORD_ENCODER))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
        }
    }
}
