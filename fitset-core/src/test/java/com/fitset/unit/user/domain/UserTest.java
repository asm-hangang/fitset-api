package com.fitset.unit.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.domain.User;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserTest {

    @Nested
    class 소셜_사용자를_생성할_수_있다 {

        @Test
        void 유효한_식별자로_생성하면_필드가_채워진다() {
            // when
            User user = User.create("kakao", "kakao-123", "user@example.com");

            // then
            assertThat(user.getProvider()).isEqualTo("kakao");
            assertThat(user.getProviderUserId()).isEqualTo("kakao-123");
            assertThat(user.getEmail()).isEqualTo("user@example.com");
        }

        @Test
        void 이메일이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> User.create("google", "google-456", null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void provider가_비어있으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> User.create(" ", "kakao-123", "user@example.com"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void providerUserId가_비어있으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> User.create("kakao", null, "user@example.com"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
