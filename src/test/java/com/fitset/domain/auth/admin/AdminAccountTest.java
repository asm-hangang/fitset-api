package com.fitset.domain.auth.admin;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AdminAccountTest {

    @Nested
    class 관리자는_비밀번호가_맞아야_로그인할_수_있다 {

        @Test
        void 비밀번호가_맞으면_통과한다() {
            // given
            AdminAccount admin = AdminAccountFixture.admin();

            // when & then
            assertThatCode(() -> admin.verifyPassword(
                    AdminAccountFixture.PASSWORD, AdminAccountFixture.PASSWORD_ENCODER))
                    .doesNotThrowAnyException();
        }

        @Test
        void 비밀번호가_틀리면_ADMIN_LOGIN_FAILED_예외() {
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
